package com.coffee.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class CartAddDTO {

    @NotNull(message = "缺少商品")
    private Long productId;

    @NotBlank(message = "请选择规格")
    private String specOptionIds;

    @NotNull(message = "请输入数量")
    @Positive(message = "数量必须大于 0")
    private Integer quantity;
}
