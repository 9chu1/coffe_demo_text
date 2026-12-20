package com.coffee.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class OrderCreateDTO {

    /** 订单备注 */
    @Size(max = 200, message = "备注最多 200 个字符")
    private String remark;

    /** 使用的用户优惠券 id（t_user_coupon 主键），为空则不使用 */
    private Long userCouponId;
}
