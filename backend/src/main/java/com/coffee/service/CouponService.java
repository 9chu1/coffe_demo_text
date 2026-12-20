package com.coffee.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.coffee.dto.CouponDTO;
import com.coffee.entity.Coupon;
import com.coffee.entity.UserCoupon;

import java.util.List;
import java.util.Map;

public interface CouponService extends IService<Coupon> {

    /**
     * 管理端分页
     */
    IPage<Coupon> adminPage(Long pageNum, Long pageSize);

    /**
     * 新增或编辑优惠券
     */
    void saveCoupon(CouponDTO dto);

    /**
     * 上下架
     */
    void changeStatus(Long id, Integer status);

    /**
     * 顾客可领取的优惠券
     */
    List<Coupon> availableForReceive(Long userId);

    /**
     * 顾客领取
     */
    void receive(Long userId, Long couponId);

    /**
     * 我的优惠券（按状态），返回用户券与优惠券信息
     */
    List<Map<String, Object>> myCoupons(Long userId, String status);
}
