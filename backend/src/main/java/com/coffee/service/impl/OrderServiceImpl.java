package com.coffee.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.coffee.common.BusinessException;
import com.coffee.common.Constants;
import com.coffee.dto.CartVO;
import com.coffee.dto.OrderCreateDTO;
import com.coffee.dto.OrderDetailVO;
import com.coffee.entity.Coupon;
import com.coffee.entity.Order;
import com.coffee.entity.OrderItem;
import com.coffee.entity.User;
import com.coffee.entity.UserCoupon;
import com.coffee.mapper.CouponMapper;
import com.coffee.mapper.OrderItemMapper;
import com.coffee.mapper.OrderMapper;
import com.coffee.mapper.UserCouponMapper;
import com.coffee.mapper.UserMapper;
import com.coffee.service.CartService;
import com.coffee.service.OrderService;
import com.coffee.service.ProductService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Slf4j
@Service
public class OrderServiceImpl implements OrderService {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    /** 顾客已提交、尚未处理的取消申请（沿用 cancel_reason 字段，不新增表字段） */
    private static final String CANCEL_REQUEST_PREFIX = "【申请取消】";
    private static final String CANCEL_REJECTED_PREFIX = "【驳回取消】";

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final UserMapper userMapper;
    private final CouponMapper couponMapper;
    private final UserCouponMapper userCouponMapper;
    private final CartService cartService;
    private final ProductService productService;
    private final TransactionTemplate transactionTemplate;

    @Value("${coffee.order.pay-timeout-minutes}")
    private Integer payTimeoutMinutes;

    public OrderServiceImpl(OrderMapper orderMapper, OrderItemMapper orderItemMapper,
                            UserMapper userMapper, CouponMapper couponMapper,
                            UserCouponMapper userCouponMapper, CartService cartService,
                            ProductService productService, PlatformTransactionManager transactionManager) {
        this.orderMapper = orderMapper;
        this.orderItemMapper = orderItemMapper;
        this.userMapper = userMapper;
        this.couponMapper = couponMapper;
        this.userCouponMapper = userCouponMapper;
        this.cartService = cartService;
        this.productService = productService;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Order createOrder(Long userId, OrderCreateDTO dto) {
        List<CartVO> carts = cartService.list(userId);
        if (carts.isEmpty()) {
            throw new BusinessException("购物车为空，无法下单");
        }
        // 已下架 / 分类停用 / 规格失效 / 库存不足的商品不允许进入结算
        for (CartVO cart : carts) {
            if (!Boolean.TRUE.equals(cart.getAvailable())) {
                throw new BusinessException(cart.getUnavailableReason() != null
                        ? cart.getUnavailableReason() : "购物车中存在已失效商品，请移除后重新选购");
            }
        }

        BigDecimal totalAmount = carts.stream()
                .map(CartVO::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal discountAmount = BigDecimal.ZERO;
        Long couponId = null;
        UserCoupon userCoupon = null;

        if (dto.getUserCouponId() != null) {
            userCoupon = userCouponMapper.selectById(dto.getUserCouponId());
            if (userCoupon == null || !userCoupon.getUserId().equals(userId)
                    || !Constants.USER_COUPON_UNUSED.equals(userCoupon.getStatus())) {
                throw new BusinessException("优惠券不可用");
            }
            Coupon coupon = couponMapper.selectById(userCoupon.getCouponId());
            LocalDateTime now = LocalDateTime.now();
            if (coupon == null || coupon.getStatus() == null || coupon.getStatus() == 0
                    || now.isBefore(coupon.getStartTime()) || now.isAfter(coupon.getEndTime())) {
                throw new BusinessException("优惠券不在有效期内");
            }
            if (totalAmount.compareTo(coupon.getThreshold()) < 0) {
                throw new BusinessException("订单金额未达到该优惠券使用门槛 " + coupon.getThreshold() + " 元");
            }
            if (Constants.COUPON_FULL_REDUCE.equals(coupon.getType())) {
                discountAmount = coupon.getDiscountValue();
            } else if (Constants.COUPON_DISCOUNT.equals(coupon.getType())) {
                // 折扣券：优惠 = 总额 × (1 - 折扣率)
                discountAmount = totalAmount.multiply(BigDecimal.ONE.subtract(coupon.getDiscountValue()))
                        .setScale(2, RoundingMode.HALF_UP);
            } else {
                throw new BusinessException("优惠券类型异常，无法使用");
            }
            discountAmount = discountAmount.min(totalAmount);
            couponId = coupon.getId();
        }

        // 扣减库存，条件更新保证不超卖；任一商品失败整体回滚
        for (CartVO cart : carts) {
            boolean ok = productService.deductStock(cart.getProductId(), cart.getQuantity());
            if (!ok) {
                throw new BusinessException("【" + cart.getProductName() + "】库存不足或已下架，请调整后再下单");
            }
        }

        Order order = new Order();
        order.setOrderNo(generateOrderNo());
        order.setUserId(userId);
        order.setTotalAmount(totalAmount);
        order.setDiscountAmount(discountAmount);
        order.setPayAmount(totalAmount.subtract(discountAmount));
        order.setStatus(Constants.ORDER_PENDING_PAYMENT);
        order.setRemark(dto.getRemark());
        order.setCouponId(couponId);
        order.setCalled(0);
        order.setExpireTime(LocalDateTime.now().plusMinutes(payTimeoutMinutes));
        orderMapper.insert(order);

        for (CartVO cart : carts) {
            OrderItem item = new OrderItem();
            item.setOrderId(order.getId());
            item.setProductId(cart.getProductId());
            item.setProductName(cart.getProductName());
            item.setImageUrl(cart.getImageUrl());
            item.setSpecOptionIds(cart.getSpecOptionIds());
            item.setSpecText(cart.getSpecText());
            item.setUnitPrice(cart.getUnitPrice());
            item.setQuantity(cart.getQuantity());
            item.setSubtotal(cart.getSubtotal());
            orderItemMapper.insert(item);
        }

        // 清空购物车
        cartService.clear(userId);

        // 核销优惠券：带状态条件的更新，防止同一张券被并发用于两笔订单
        if (userCoupon != null) {
            int couponRows = userCouponMapper.update(null, new LambdaUpdateWrapper<UserCoupon>()
                    .eq(UserCoupon::getId, userCoupon.getId())
                    .eq(UserCoupon::getUserId, userId)
                    .eq(UserCoupon::getStatus, Constants.USER_COUPON_UNUSED)
                    .set(UserCoupon::getStatus, Constants.USER_COUPON_USED)
                    .set(UserCoupon::getOrderId, order.getId())
                    .set(UserCoupon::getUsedAt, LocalDateTime.now()));
            if (couponRows == 0) {
                throw new BusinessException("优惠券已被使用或不可用，请重新选择");
            }
        }
        return order;
    }

    @Override
    public IPage<Order> customerPage(Long userId, Long pageNum, Long pageSize, String status) {
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<Order>()
                .eq(Order::getUserId, userId);
        if (StringUtils.hasText(status)) {
            wrapper.eq(Order::getStatus, status);
        }
        wrapper.orderByDesc(Order::getCreatedAt);
        return orderMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void customerCancel(Long userId, Long orderId, String reason) {
        Order order = getOwnedOrder(userId, orderId);
        if (Constants.ORDER_PENDING_PAYMENT.equals(order.getStatus())) {
            String cancelReason = StringUtils.hasText(reason) ? reason.trim() : "顾客主动取消";
            LocalDateTime now = LocalDateTime.now();
            int rows = orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                    .eq(Order::getId, orderId)
                    .eq(Order::getStatus, Constants.ORDER_PENDING_PAYMENT)
                    .set(Order::getStatus, Constants.ORDER_CANCELLED)
                    .set(Order::getCancelReason, cancelReason)
                    .set(Order::getCancelTime, now));
            if (rows == 0) {
                throw new BusinessException("订单状态已发生变化，请刷新后重试");
            }
            // 只有真正把状态从待支付改为已取消的请求，才允许回滚库存与归还优惠券
            restoreStockAndCoupon(orderId);
            return;
        }
        if (Constants.ORDER_PAID.equals(order.getStatus())) {
            // 已支付未接单：提交取消申请，状态不变，等待店员确认
            if (isCancelRequested(order)) {
                throw new BusinessException("取消申请已提交，请等待店员处理");
            }
            if (isCancelRejected(order)) {
                throw new BusinessException("店员已驳回取消申请，如有疑问请联系店员");
            }
            String cancelReason = CANCEL_REQUEST_PREFIX
                    + (StringUtils.hasText(reason) ? reason.trim() : "顾客申请取消");
            int rows = orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                    .eq(Order::getId, orderId)
                    .eq(Order::getStatus, Constants.ORDER_PAID)
                    .and(w -> w.isNull(Order::getCancelReason)
                            .or().notLike(Order::getCancelReason, "【"))
                    .set(Order::getCancelReason, cancelReason));
            if (rows == 0) {
                throw new BusinessException("订单状态已发生变化或取消申请已提交，请刷新后重试");
            }
            return;
        }
        throw new BusinessException("当前订单状态不可取消");
    }

    @Override
    public OrderDetailVO detail(Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        OrderDetailVO vo = new OrderDetailVO();
        vo.setOrder(order);
        vo.setItems(orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, orderId)));
        User customer = userMapper.selectById(order.getUserId());
        if (customer != null) {
            vo.setUsername(customer.getUsername());
            vo.setCustomerName(customer.getRealName());
            vo.setCustomerPhone(customer.getPhone());
        }
        if (order.getCouponId() != null) {
            Coupon coupon = couponMapper.selectById(order.getCouponId());
            if (coupon != null) {
                vo.setCouponName(coupon.getName());
            }
        }
        return vo;
    }

    @Override
    public IPage<Order> staffPage(Long pageNum, Long pageSize, String status) {
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(status)) {
            wrapper.eq(Order::getStatus, status);
        } else {
            wrapper.in(Order::getStatus, Constants.ORDER_PAID, Constants.ORDER_MAKING);
        }
        // 待处理按支付时间排序
        wrapper.orderByAsc(Order::getPayTime).orderByAsc(Order::getCreatedAt);
        return orderMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void accept(Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        if (!Constants.ORDER_PAID.equals(order.getStatus())) {
            throw new BusinessException("仅已支付订单可接单，禁止跨状态操作");
        }
        if (isCancelRequested(order)) {
            throw new BusinessException("顾客已申请取消，请先处理取消申请再决定是否接单");
        }
        // 带状态条件的更新：与顾客取消申请、其他店员操作并发时只有一个能成功
        int rows = orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                .eq(Order::getId, orderId)
                .eq(Order::getStatus, Constants.ORDER_PAID)
                .and(w -> w.isNull(Order::getCancelReason)
                        .or().notLikeRight(Order::getCancelReason, CANCEL_REQUEST_PREFIX))
                .set(Order::getStatus, Constants.ORDER_MAKING)
                .set(Order::getAcceptTime, LocalDateTime.now()));
        if (rows == 0) {
            throw new BusinessException("订单状态已发生变化或顾客已申请取消，请刷新后重试");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void complete(Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        if (!Constants.ORDER_MAKING.equals(order.getStatus())) {
            throw new BusinessException("仅制作中订单可完成，禁止跨状态操作");
        }
        int rows = orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                .eq(Order::getId, orderId)
                .eq(Order::getStatus, Constants.ORDER_MAKING)
                .set(Order::getStatus, Constants.ORDER_COMPLETED)
                .set(Order::getCompleteTime, LocalDateTime.now())
                .set(Order::getCalled, 1));
        if (rows == 0) {
            throw new BusinessException("订单状态已发生变化，请刷新后重试");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handleCancelRequest(Long orderId, boolean agree, String reason) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        if (!Constants.ORDER_PAID.equals(order.getStatus())) {
            throw new BusinessException("该订单已不在可取消环节");
        }
        if (!isCancelRequested(order)) {
            throw new BusinessException("该订单没有待处理的取消申请");
        }
        String trimmedReason = StringUtils.hasText(reason) ? reason.trim() : "";
        if (agree) {
            String cancelReason = "店员同意取消：".concat(
                    StringUtils.hasText(trimmedReason) ? trimmedReason : "顾客申请取消");
            LocalDateTime now = LocalDateTime.now();
            int rows = orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                    .eq(Order::getId, orderId)
                    .eq(Order::getStatus, Constants.ORDER_PAID)
                    .likeRight(Order::getCancelReason, CANCEL_REQUEST_PREFIX)
                    .set(Order::getStatus, Constants.ORDER_CANCELLED)
                    .set(Order::getCancelReason, cancelReason)
                    .set(Order::getCancelTime, now));
            if (rows == 0) {
                throw new BusinessException("订单状态已发生变化，请刷新后重试");
            }
            restoreStockAndCoupon(orderId);
        } else {
            String rejectReason = CANCEL_REJECTED_PREFIX
                    + (StringUtils.hasText(trimmedReason) ? trimmedReason : "取消申请未通过");
            int rows = orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                    .eq(Order::getId, orderId)
                    .eq(Order::getStatus, Constants.ORDER_PAID)
                    .likeRight(Order::getCancelReason, CANCEL_REQUEST_PREFIX)
                    .set(Order::getCancelReason, rejectReason));
            if (rows == 0) {
                throw new BusinessException("订单状态已发生变化，请刷新后重试");
            }
        }
    }

    @Override
    public void call(Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        if (!Constants.ORDER_MAKING.equals(order.getStatus())
                && !Constants.ORDER_COMPLETED.equals(order.getStatus())) {
            throw new BusinessException("仅制作中或已完成订单可叫号");
        }
        int rows = orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                .eq(Order::getId, orderId)
                .in(Order::getStatus, Constants.ORDER_MAKING, Constants.ORDER_COMPLETED)
                .set(Order::getCalled, 1));
        if (rows == 0) {
            throw new BusinessException("订单状态已发生变化，叫号失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void acknowledgeCall(Long userId, Long orderId) {
        Order order = getOwnedOrder(userId, orderId);
        if (!Constants.ORDER_MAKING.equals(order.getStatus())
                && !Constants.ORDER_COMPLETED.equals(order.getStatus())) {
            throw new BusinessException("当前订单状态无需确认取餐");
        }
        // 将叫号标记复位，店员再次叫号时顾客端可以再次收到提示；重复确认保持幂等
        orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                .eq(Order::getId, orderId)
                .eq(Order::getUserId, userId)
                .in(Order::getStatus, Constants.ORDER_MAKING, Constants.ORDER_COMPLETED)
                .set(Order::getCalled, 0));
    }

    @Override
    public IPage<Order> adminPage(Long pageNum, Long pageSize, String status,
                                  String startDate, String endDate, String customerKeyword) {
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(status)) {
            wrapper.eq(Order::getStatus, status);
        }
        if (StringUtils.hasText(startDate)) {
            wrapper.ge(Order::getCreatedAt, LocalDate.parse(startDate).atStartOfDay());
        }
        if (StringUtils.hasText(endDate)) {
            wrapper.lt(Order::getCreatedAt, LocalDate.parse(endDate).atTime(LocalTime.MAX));
        }
        if (StringUtils.hasText(customerKeyword)) {
            List<Long> userIds = userMapper.selectList(new LambdaQueryWrapper<User>()
                            .like(User::getUsername, customerKeyword)
                            .or().like(User::getRealName, customerKeyword)
                            .or().like(User::getPhone, customerKeyword))
                    .stream().map(User::getId).toList();
            if (userIds.isEmpty()) {
                wrapper.eq(Order::getUserId, -1L);
            } else {
                wrapper.in(Order::getUserId, userIds);
            }
        }
        wrapper.orderByDesc(Order::getCreatedAt);
        return orderMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
    }

    @Override
    public void autoCloseExpired() {
        List<Order> expired = orderMapper.selectList(new LambdaQueryWrapper<Order>()
                .eq(Order::getStatus, Constants.ORDER_PENDING_PAYMENT)
                .lt(Order::getExpireTime, LocalDateTime.now()));
        for (Order order : expired) {
            try {
                // 每个订单独立事务：单个订单失败不会影响其他订单，也不会提交半成品
                Boolean closed = transactionTemplate.execute(status -> closeExpiredOrder(order));
                if (Boolean.TRUE.equals(closed)) {
                    log.info("超时订单已自动关闭：{}", order.getOrderNo());
                }
            } catch (Exception e) {
                log.error("超时订单关闭失败：{}，原因：{}", order.getOrderNo(), e.getMessage());
            }
        }
    }

    private boolean closeExpiredOrder(Order order) {
        String cancelReason = "下单 " + payTimeoutMinutes + " 分钟未支付，系统自动取消";
        LocalDateTime now = LocalDateTime.now();
        int rows = orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                .eq(Order::getId, order.getId())
                .eq(Order::getStatus, Constants.ORDER_PENDING_PAYMENT)
                .lt(Order::getExpireTime, now)
                .set(Order::getStatus, Constants.ORDER_CANCELLED)
                .set(Order::getCancelReason, cancelReason)
                .set(Order::getCancelTime, now));
        if (rows == 0) {
            return false; // 已被支付或已被其他请求取消
        }
        restoreStockAndCoupon(order.getId());
        return true;
    }

    /**
     * 只有订单状态已经成功变为已取消后才能调用：回滚库存并归还优惠券
     */
    private void restoreStockAndCoupon(Long orderId) {
        List<OrderItem> items = orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, orderId));
        for (OrderItem item : items) {
            productService.restoreStock(item.getProductId(), item.getQuantity());
        }
        returnCoupon(orderId);
    }

    /**
     * 归还优惠券为未使用。
     * 注意：实体 updateById 默认忽略 null 字段，因此 orderId / usedAt 必须用 UpdateWrapper 显式置空。
     */
    private void returnCoupon(Long orderId) {
        userCouponMapper.update(null, new LambdaUpdateWrapper<UserCoupon>()
                .eq(UserCoupon::getOrderId, orderId)
                .eq(UserCoupon::getStatus, Constants.USER_COUPON_USED)
                .set(UserCoupon::getStatus, Constants.USER_COUPON_UNUSED)
                .set(UserCoupon::getOrderId, null)
                .set(UserCoupon::getUsedAt, null));
    }

    private boolean isCancelRequested(Order order) {
        return order.getCancelReason() != null
                && order.getCancelReason().startsWith(CANCEL_REQUEST_PREFIX);
    }

    private boolean isCancelRejected(Order order) {
        return order.getCancelReason() != null
                && order.getCancelReason().startsWith(CANCEL_REJECTED_PREFIX);
    }

    private Order getOwnedOrder(Long userId, Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null || !order.getUserId().equals(userId)) {
            throw new BusinessException("订单不存在");
        }
        return order;
    }

    private String generateOrderNo() {
        return "COF" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + String.format("%04d", (int) (Math.random() * 10000));
    }
}
