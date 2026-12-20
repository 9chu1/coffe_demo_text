package com.coffee.common;

/**
 * 系统常量
 */
public final class Constants {

    private Constants() {
    }

    /** 角色：顾客 */
    public static final String ROLE_CUSTOMER = "CUSTOMER";
    /** 角色：店员 */
    public static final String ROLE_STAFF = "STAFF";
    /** 角色：管理员 */
    public static final String ROLE_ADMIN = "ADMIN";

    /** 订单状态：待支付 */
    public static final String ORDER_PENDING_PAYMENT = "PENDING_PAYMENT";
    /** 订单状态：已支付 */
    public static final String ORDER_PAID = "PAID";
    /** 订单状态：制作中 */
    public static final String ORDER_MAKING = "MAKING";
    /** 订单状态：已完成 */
    public static final String ORDER_COMPLETED = "COMPLETED";
    /** 订单状态：已取消 */
    public static final String ORDER_CANCELLED = "CANCELLED";

    /** 优惠券：满减 */
    public static final String COUPON_FULL_REDUCE = "FULL_REDUCE";
    /** 优惠券：折扣 */
    public static final String COUPON_DISCOUNT = "DISCOUNT";

    /** 用户优惠券状态 */
    public static final String USER_COUPON_UNUSED = "UNUSED";
    public static final String USER_COUPON_USED = "USED";

    /** 请求头中的 token 字段 */
    public static final String AUTH_HEADER = "Authorization";
    /** token 前缀 */
    public static final String TOKEN_PREFIX = "Bearer ";
}
