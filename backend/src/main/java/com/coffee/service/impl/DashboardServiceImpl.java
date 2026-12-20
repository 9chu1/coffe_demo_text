package com.coffee.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.coffee.common.BusinessException;
import com.coffee.common.Constants;
import com.coffee.entity.Order;
import com.coffee.entity.Product;
import com.coffee.mapper.OrderItemMapper;
import com.coffee.mapper.OrderMapper;
import com.coffee.service.DashboardService;
import com.coffee.service.ProductService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class DashboardServiceImpl implements DashboardService {

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final ProductService productService;

    public DashboardServiceImpl(OrderMapper orderMapper, OrderItemMapper orderItemMapper,
                                ProductService productService) {
        this.orderMapper = orderMapper;
        this.orderItemMapper = orderItemMapper;
        this.productService = productService;
    }

    @Override
    public Map<String, Object> dashboard(String date) {
        LocalDate target;
        if (date == null || date.isBlank()) {
            target = LocalDate.now();
        } else {
            try {
                target = LocalDate.parse(date.trim());
            } catch (DateTimeParseException e) {
                throw new BusinessException("日期格式应为 yyyy-MM-dd");
            }
        }
        LocalDateTime start = target.atStartOfDay();
        LocalDateTime end = target.plusDays(1).atStartOfDay();

        Map<String, Object> result = new HashMap<>();
        result.put("date", target.toString());

        // 当日订单数与销售额
        Map<String, Object> summary = orderMapper.summary(start, end);
        result.put("orderCount", summary.get("orderCount"));
        result.put("salesAmount", summary.get("salesAmount"));

        // 待处理订单数（已支付 + 制作中）
        Long pending = orderMapper.selectCount(new LambdaQueryWrapper<Order>()
                .in(Order::getStatus, Constants.ORDER_PAID, Constants.ORDER_MAKING));
        result.put("pendingCount", pending);

        // 在售商品数
        Long onSale = productService.count(new LambdaQueryWrapper<Product>()
                .eq(Product::getStatus, 1));
        result.put("onSaleCount", onSale);

        // 热销前五
        List<Map<String, Object>> topProducts = orderItemMapper.topProducts(start, end);
        result.put("topProducts", topProducts);

        // 时段分布
        List<Map<String, Object>> hourly = orderMapper.hourlyDistribution(start, end);
        result.put("hourlyDistribution", hourly);
        return result;
    }
}
