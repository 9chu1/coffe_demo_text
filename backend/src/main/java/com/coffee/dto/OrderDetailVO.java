package com.coffee.dto;

import com.coffee.entity.Order;
import com.coffee.entity.OrderItem;
import lombok.Data;

import java.util.List;

/**
 * 订单详情视图对象
 */
@Data
public class OrderDetailVO {

    /** 订单主体 */
    private Order order;

    /** 订单明细 */
    private List<OrderItem> items;

    /** 顾客账号 */
    private String username;

    /** 顾客姓名 */
    private String customerName;

    /** 顾客手机号 */
    private String customerPhone;

    /** 优惠券名称 */
    private String couponName;
}
