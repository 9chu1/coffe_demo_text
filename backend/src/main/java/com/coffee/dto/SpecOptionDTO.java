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

@Data
public class SpecOptionDTO {

    private Long id;

    @NotNull(message = "缺少规格组")
    private Long groupId;

    @NotBlank(message = "请输入选项名称")
    @Size(max = 20, message = "选项名称最多 20 个字符")
    private String name;

    @NotNull(message = "请输入加价金额")
    @DecimalMin(value = "0.00", message = "加价金额不能小于 0 元")
    @Digits(integer = 6, fraction = 2, message = "加价金额格式不正确")
    private BigDecimal extraPrice;

    @NotNull(message = "请输入排序值")
    private Integer sort;

    @NotNull(message = "请选择状态")
    @Min(value = 0, message = "规格选项状态不合法")
    @Max(value = 1, message = "规格选项状态不合法")
    private Integer status;
}
