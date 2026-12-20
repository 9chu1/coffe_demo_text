package com.coffee.task;

import com.coffee.service.OrderService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 订单超时定时任务
 */
@Component
public class OrderTimeoutTask {

    private final OrderService orderService;

    public OrderTimeoutTask(OrderService orderService) {
        this.orderService = orderService;
    }

    /**
     * 每分钟扫描一次，关闭超时未支付订单
     */
    @Scheduled(fixedDelay = 60_000)
    public void closeExpiredOrders() {
        orderService.autoCloseExpired();
    }
}
