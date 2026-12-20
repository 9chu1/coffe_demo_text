package com.coffee.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.coffee.common.BusinessException;
import com.coffee.common.Constants;
import com.coffee.dto.CouponDTO;
import com.coffee.entity.Coupon;
import com.coffee.entity.UserCoupon;
import com.coffee.mapper.CouponMapper;
import com.coffee.mapper.UserCouponMapper;
import com.coffee.service.CouponService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class CouponServiceImpl extends ServiceImpl<CouponMapper, Coupon> implements CouponService {

    private final UserCouponMapper userCouponMapper;

    public CouponServiceImpl(UserCouponMapper userCouponMapper) {
        this.userCouponMapper = userCouponMapper;
    }

    @Override
    public IPage<Coupon> adminPage(Long pageNum, Long pageSize) {
        return this.page(new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<Coupon>().orderByDesc(Coupon::getCreatedAt));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveCoupon(CouponDTO dto) {
        String type = dto.getType();
        if (!Constants.COUPON_FULL_REDUCE.equals(type) && !Constants.COUPON_DISCOUNT.equals(type)) {
            throw new BusinessException("优惠券类型不合法");
        }
        if (!StringUtils.hasText(dto.getName())) {
            throw new BusinessException("请填写优惠券名称");
        }
        BigDecimal threshold = dto.getThreshold();
        BigDecimal discountValue = dto.getDiscountValue();
        if (threshold == null || threshold.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException("使用门槛不能小于 0 元");
        }
        if (discountValue == null) {
            throw new BusinessException("请填写优惠值");
        }
        if (Constants.COUPON_FULL_REDUCE.equals(type)) {
            if (discountValue.compareTo(BigDecimal.ZERO) <= 0) {
                throw new BusinessException("满减券的优惠金额必须大于 0 元");
            }
            if (discountValue.compareTo(threshold) > 0) {
                throw new BusinessException("满减券的优惠金额不能大于使用门槛");
            }
        } else if (discountValue.compareTo(BigDecimal.ZERO) <= 0
                || discountValue.compareTo(BigDecimal.ONE) >= 0) {
            throw new BusinessException("折扣券优惠值需在 0-1 之间，如 0.8 表示八折");
        }
        if (dto.getTotalCount() == null || dto.getTotalCount() < 0) {
            throw new BusinessException("发行总量不能小于 0");
        }
        if (dto.getStartTime() == null || dto.getEndTime() == null
                || !dto.getStartTime().isBefore(dto.getEndTime())) {
            throw new BusinessException("优惠券生效时间必须早于失效时间");
        }
        if (dto.getStatus() == null || (dto.getStatus() != 0 && dto.getStatus() != 1)) {
            throw new BusinessException("优惠券状态不合法");
        }

        Coupon coupon;
        if (dto.getId() == null) {
            coupon = new Coupon();
            coupon.setReceivedCount(0);
        } else {
            coupon = this.getById(dto.getId());
            if (coupon == null) {
                throw new BusinessException("优惠券不存在");
            }
            int received = coupon.getReceivedCount() == null ? 0 : coupon.getReceivedCount();
            if (dto.getTotalCount() > 0 && dto.getTotalCount() < received) {
                throw new BusinessException("发行总量不能小于已领取数量 " + received + " 张");
            }
        }
        coupon.setName(dto.getName().trim());
        coupon.setType(type);
        coupon.setThreshold(threshold);
        coupon.setDiscountValue(discountValue);
        coupon.setTotalCount(dto.getTotalCount());
        coupon.setStartTime(dto.getStartTime());
        coupon.setEndTime(dto.getEndTime());
        coupon.setStatus(dto.getStatus());
        this.saveOrUpdate(coupon);
    }

    @Override
    public void changeStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException("优惠券状态不合法");
        }
        Coupon coupon = this.getById(id);
        if (coupon == null) {
            throw new BusinessException("优惠券不存在");
        }
        coupon.setStatus(status);
        this.updateById(coupon);
    }

    @Override
    public List<Coupon> availableForReceive(Long userId) {
        LocalDateTime now = LocalDateTime.now();
        List<Coupon> coupons = this.list(new LambdaQueryWrapper<Coupon>()
                .eq(Coupon::getStatus, 1)
                .le(Coupon::getStartTime, now)
                .ge(Coupon::getEndTime, now)
                .orderByDesc(Coupon::getCreatedAt));
        // 过滤已领取、已领完
        return coupons.stream().filter(coupon -> {
            int total = coupon.getTotalCount() == null ? 0 : coupon.getTotalCount();
            int receivedCount = coupon.getReceivedCount() == null ? 0 : coupon.getReceivedCount();
            if (total > 0 && receivedCount >= total) {
                return false;
            }
            Long received = userCouponMapper.selectCount(new LambdaQueryWrapper<UserCoupon>()
                    .eq(UserCoupon::getUserId, userId)
                    .eq(UserCoupon::getCouponId, coupon.getId()));
            return received == 0;
        }).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void receive(Long userId, Long couponId) {
        Coupon coupon = this.getById(couponId);
        LocalDateTime now = LocalDateTime.now();
        if (coupon == null || !Integer.valueOf(1).equals(coupon.getStatus())
                || now.isBefore(coupon.getStartTime()) || now.isAfter(coupon.getEndTime())) {
            throw new BusinessException("优惠券当前不可领取");
        }
        // 单条带条件的 UPDATE 原子占用一张额度；并发领取也不会超发
        int rows = this.baseMapper.update(null, new LambdaUpdateWrapper<Coupon>()
                .eq(Coupon::getId, couponId)
                .eq(Coupon::getStatus, 1)
                .le(Coupon::getStartTime, now)
                .ge(Coupon::getEndTime, now)
                .and(w -> w.eq(Coupon::getTotalCount, 0).or().apply("received_count < total_count"))
                .setSql("received_count = received_count + 1"));
        if (rows == 0) {
            throw new BusinessException("优惠券已被领完或当前不可领取");
        }
        UserCoupon userCoupon = new UserCoupon();
        userCoupon.setUserId(userId);
        userCoupon.setCouponId(couponId);
        userCoupon.setStatus(Constants.USER_COUPON_UNUSED);
        try {
            userCouponMapper.insert(userCoupon);
        } catch (DuplicateKeyException e) {
            // 事务回滚，上面占用的领取额度一并回退
            throw new BusinessException("您已领取过该优惠券");
        }
    }

    @Override
    public List<Map<String, Object>> myCoupons(Long userId, String status) {
        LambdaQueryWrapper<UserCoupon> wrapper = new LambdaQueryWrapper<UserCoupon>()
                .eq(UserCoupon::getUserId, userId)
                .orderByDesc(UserCoupon::getReceivedAt);
        if (status != null && !status.isBlank()) {
            wrapper.eq(UserCoupon::getStatus, status);
        }
        List<UserCoupon> userCoupons = userCouponMapper.selectList(wrapper);
        return userCoupons.stream().map(uc -> {
            Coupon coupon = this.getById(uc.getCouponId());
            Map<String, Object> map = new HashMap<>();
            map.put("userCouponId", uc.getId());
            map.put("status", uc.getStatus());
            map.put("receivedAt", uc.getReceivedAt());
            map.put("usedAt", uc.getUsedAt());
            map.put("coupon", coupon);
            return map;
        }).toList();
    }
}
