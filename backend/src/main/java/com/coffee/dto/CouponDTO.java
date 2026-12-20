package com.coffee.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class CouponDTO {

    private Long id;

    @NotBlank(message = "请输入优惠券名称")
    @Size(max = 50, message = "优惠券名称最多 50 个字符")
    private String name;

    @NotBlank(message = "请选择优惠券类型")
    private String type;

    @NotNull(message = "请输入使用门槛")
    @DecimalMin(value = "0.00", message = "使用门槛不能小于 0 元")
    @Digits(integer = 8, fraction = 2, message = "使用门槛格式不正确")
    private BigDecimal threshold;

    @NotNull(message = "请输入优惠数值")
    @DecimalMin(value = "0.00", inclusive = false, message = "优惠值必须大于 0")
    @Digits(integer = 2, fraction = 4, message = "优惠值格式不正确")
    private BigDecimal discountValue;

    @NotNull(message = "请输入发行总量")
    @Min(value = 0, message = "发行总量不能小于 0")
    private Integer totalCount;

    @NotNull(message = "请选择生效时间")
    private LocalDateTime startTime;

    @NotNull(message = "请选择失效时间")
    private LocalDateTime endTime;

    @NotNull(message = "请选择状态")
    @Min(value = 0, message = "优惠券状态不合法")
    @Max(value = 1, message = "优惠券状态不合法")
    private Integer status;
}
