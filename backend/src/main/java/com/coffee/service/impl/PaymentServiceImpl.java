package com.coffee.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.coffee.common.BusinessException;
import com.coffee.common.Constants;
import com.coffee.dto.PayDTO;
import com.coffee.entity.Order;
import com.coffee.entity.OrderItem;
import com.coffee.entity.Payment;
import com.coffee.mapper.OrderItemMapper;
import com.coffee.mapper.OrderMapper;
import com.coffee.mapper.PaymentMapper;
import com.coffee.service.PaymentService;
import com.coffee.service.ProductService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
public class PaymentServiceImpl implements PaymentService {

    /** 模拟支付必须限定为系统支持的三种方式 */
    private static final Set<String> SUPPORTED_PAY_METHODS = Set.of("ALIPAY", "WECHAT", "BALANCE");
    /** 支付串行锁：事务必须在锁内提交，下一个请求才能看到已支付状态与最新取餐号 */
    private static final Object PAY_LOCK = new Object();

    private final PaymentMapper paymentMapper;
    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final ProductService productService;
    private final TransactionTemplate transactionTemplate;

    public PaymentServiceImpl(PaymentMapper paymentMapper, OrderMapper orderMapper,
                              OrderItemMapper orderItemMapper, ProductService productService,
                              PlatformTransactionManager transactionManager) {
        this.paymentMapper = paymentMapper;
        this.orderMapper = orderMapper;
        this.orderItemMapper = orderItemMapper;
        this.productService = productService;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    /**
     * 模拟支付。
     * 原先 @Transactional + synchronized 方法锁会在事务提交前释放，导致并发重复支付和取餐号重复；
     * 这里改为在锁内部开启并提交事务（TransactionTemplate），锁释放时支付状态已经落库。
     */
    @Override
    public void pay(Long userId, PayDTO dto) {
        String payMethod = StringUtils.hasText(dto.getPayMethod())
                ? dto.getPayMethod().trim().toUpperCase() : "ALIPAY";
        if (!SUPPORTED_PAY_METHODS.contains(payMethod)) {
            throw new BusinessException("不支持的支付方式");
        }
        synchronized (PAY_LOCK) {
            transactionTemplate.executeWithoutResult(status -> doPay(userId, dto, payMethod));
        }
    }

    private void doPay(Long userId, PayDTO dto, String payMethod) {
        Order order = orderMapper.selectOne(new LambdaQueryWrapper<Order>()
                .eq(Order::getOrderNo, dto.getOrderNo()));
        if (order == null || !order.getUserId().equals(userId)) {
            throw new BusinessException("订单不存在");
        }
        if (!Constants.ORDER_PENDING_PAYMENT.equals(order.getStatus())) {
            // 已支付订单再次发起支付会在这里被拦截，不会产生第二条记录
            throw new BusinessException("该订单已支付或已关闭，无法重复支付");
        }
        LocalDateTime now = LocalDateTime.now();
        if (order.getExpireTime() != null && order.getExpireTime().isBefore(now)) {
            throw new BusinessException("订单已超时，请重新下单");
        }

        String paymentNo = "PAY" + now.format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + String.format("%04d", (int) (Math.random() * 10000));

        // 生成当日取餐号（支付串行执行，统计与写入之间不会被其他支付插入）
        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        long seq = paymentMapper.selectCount(new LambdaQueryWrapper<Payment>()
                .ge(Payment::getPayTime, startOfDay)) + 1;
        String pickupNo = "A" + String.format("%03d", seq);

        // 带状态条件的更新：只有仍处于待支付且未超时的订单才能被标记为已支付
        int orderRows = orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                .eq(Order::getId, order.getId())
                .eq(Order::getStatus, Constants.ORDER_PENDING_PAYMENT)
                .gt(Order::getExpireTime, now)
                .set(Order::getStatus, Constants.ORDER_PAID)
                .set(Order::getPayTime, now)
                .set(Order::getPickupNo, pickupNo));
        if (orderRows == 0) {
            throw new BusinessException("订单状态已发生变化，无法支付");
        }

        Payment payment = new Payment();
        payment.setPaymentNo(paymentNo);
        payment.setOrderId(order.getId());
        payment.setOrderNo(order.getOrderNo());
        payment.setAmount(order.getPayAmount());
        payment.setPayMethod(payMethod);
        payment.setStatus("SUCCESS");
        payment.setPayTime(now);
        paymentMapper.insert(payment);

        // 增加商品销量
        List<OrderItem> items = orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, order.getId()));
        items.forEach(item -> productService.increaseSales(item.getProductId(), item.getQuantity()));

        log.info("订单 {} 支付成功，取餐号 {}", order.getOrderNo(), pickupNo);
    }

    @Override
    public IPage<Payment> pagePayments(Long pageNum, Long pageSize, String startDate, String endDate) {
        LambdaQueryWrapper<Payment> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(startDate)) {
            wrapper.ge(Payment::getPayTime, LocalDate.parse(startDate).atStartOfDay());
        }
        if (StringUtils.hasText(endDate)) {
            wrapper.lt(Payment::getPayTime, LocalDate.parse(endDate).atTime(LocalTime.MAX));
        }
        wrapper.orderByDesc(Payment::getPayTime);
        return paymentMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
    }
}
