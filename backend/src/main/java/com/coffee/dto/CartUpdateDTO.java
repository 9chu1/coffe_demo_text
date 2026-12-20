package com.coffee.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class CartUpdateDTO {

    @NotNull(message = "请输入数量")
    @Positive(message = "数量必须大于 0")
    private Integer quantity;
}
