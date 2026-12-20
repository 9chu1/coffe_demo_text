package com.coffee.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.coffee.common.PageResult;
import com.coffee.common.Result;
import com.coffee.dto.CouponDTO;
import com.coffee.entity.Coupon;
import com.coffee.security.RequiresRole;
import com.coffee.security.UserContext;
import com.coffee.service.CouponService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/coupons")
public class CouponController {

    private final CouponService couponService;

    public CouponController(CouponService couponService) {
        this.couponService = couponService;
    }

    // ---------------- 管理端 ----------------

    @RequiresRole("ADMIN")
    @GetMapping("/page")
    public Result<PageResult<Coupon>> page(@RequestParam(defaultValue = "1") Long pageNum,
                                           @RequestParam(defaultValue = "10") Long pageSize) {
        IPage<Coupon> page = couponService.adminPage(pageNum, pageSize);
        return Result.success(PageResult.of(page));
    }

    @RequiresRole("ADMIN")
    @PostMapping("/save")
    public Result<Void> save(@Valid @RequestBody CouponDTO dto) {
        couponService.saveCoupon(dto);
        return Result.success();
    }

    @RequiresRole("ADMIN")
    @PutMapping("/{id}/status/{status}")
    public Result<Void> changeStatus(@PathVariable Long id, @PathVariable Integer status) {
        couponService.changeStatus(id, status);
        return Result.success();
    }

    // ---------------- 顾客端 ----------------

    @RequiresRole("CUSTOMER")
    @GetMapping("/available")
    public Result<List<Coupon>> available() {
        return Result.success(couponService.availableForReceive(UserContext.getUserId()));
    }

    @RequiresRole("CUSTOMER")
    @PostMapping("/receive/{id}")
    public Result<Void> receive(@PathVariable Long id) {
        couponService.receive(UserContext.getUserId(), id);
        return Result.success();
    }

    @RequiresRole("CUSTOMER")
    @GetMapping("/my")
    public Result<List<Map<String, Object>>> my(
            @RequestParam(required = false) String status) {
        return Result.success(couponService.myCoupons(UserContext.getUserId(), status));
    }
}
