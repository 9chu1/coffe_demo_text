package com.coffee.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.coffee.dto.OrderCreateDTO;
import com.coffee.dto.OrderDetailVO;
import com.coffee.entity.Order;

public interface OrderService {

    /**
     * 顾客提交订单（从购物车），返回创建的订单
     */
    Order createOrder(Long userId, OrderCreateDTO dto);

    /**
     * 顾客订单分页（按状态筛选）
     */
    IPage<Order> customerPage(Long userId, Long pageNum, Long pageSize, String status);

    /**
     * 顾客取消：待支付直接取消；已支付未接单提交取消申请
     */
    void customerCancel(Long userId, Long orderId, String reason);

    /**
     * 订单详情
     */
    OrderDetailVO detail(Long orderId);

    /**
     * 店员订单分页（待处理队列）
     */
    IPage<Order> staffPage(Long pageNum, Long pageSize, String status);

    /**
     * 店员接单：已支付 -> 制作中
     */
    void accept(Long orderId);

    /**
     * 店员完成：制作中 -> 已完成
     */
    void complete(Long orderId);

    /**
     * 店员处理顾客取消申请
     */
    void handleCancelRequest(Long orderId, boolean agree, String reason);

    /**
     * 一键叫号
     */
    void call(Long orderId);

    /**
     * 顾客确认已收到叫号提示，复位叫号标记，以便店员再次叫号时可再次提醒
     */
    void acknowledgeCall(Long userId, Long orderId);

    /**
     * 管理端订单分页：状态、日期区间、顾客关键字
     */
    IPage<Order> adminPage(Long pageNum, Long pageSize, String status,
                           String startDate, String endDate, String customerKeyword);

    /**
     * 定时关闭超时未支付订单
     */
    void autoCloseExpired();
}
