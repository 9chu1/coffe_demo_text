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
public class ProductDTO {

    private Long id;

    @NotNull(message = "请选择分类")
    private Long categoryId;

    @NotBlank(message = "请输入商品名称")
    @Size(max = 50, message = "商品名称最多 50 个字符")
    private String name;

    @Size(max = 500, message = "商品简介最多 500 个字符")
    private String description;

    @NotNull(message = "请输入基础价格")
    @DecimalMin(value = "0.01", message = "基础价必须大于 0 元")
    @Digits(integer = 8, fraction = 2, message = "基础价格式不正确，最多 8 位整数、2 位小数")
    private BigDecimal basePrice;

    private String imageUrl;

    @NotNull(message = "请选择上下架状态")
    @Min(value = 0, message = "商品状态不合法")
    @Max(value = 1, message = "商品状态不合法")
    private Integer status;

    @NotNull(message = "请输入每日库存")
    @Min(value = 0, message = "每日库存不能小于 0")
    private Integer dailyStock;
}
