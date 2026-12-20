package com.coffee.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 购物车视图对象（含商品冗余信息，前端无需二次查询）
 */
@Data
public class CartVO {

    private Long id;
    private Long userId;
    private Long productId;
    private String productName;
    private String imageUrl;
    private String specOptionIds;
    private String specText;
    private BigDecimal unitPrice;
    private Integer quantity;
    private BigDecimal subtotal;
    private LocalDateTime updatedAt;
    /** 当前是否可以购买（商品下架、分类停用、规格失效、库存不足时为 false） */
    private Boolean available;
    /** 不可购买的原因，供前端提示并在下单时返回 */
    private String unavailableReason;
}
