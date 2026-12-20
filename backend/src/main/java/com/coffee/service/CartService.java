package com.coffee.service;

import com.coffee.dto.CartAddDTO;
import com.coffee.dto.CartUpdateDTO;
import com.coffee.dto.CartVO;

import java.math.BigDecimal;
import java.util.List;

public interface CartService {

    /**
     * 加入购物车，相同商品与规格自动合并
     */
    void add(Long userId, CartAddDTO dto);

    /**
     * 查看购物车
     */
    List<CartVO> list(Long userId);

    /**
     * 修改数量
     */
    void updateQuantity(Long userId, Long cartId, CartUpdateDTO dto);

    /**
     * 删除单项
     */
    void remove(Long userId, Long cartId);

    /**
     * 清空购物车
     */
    void clear(Long userId);

    /**
     * 购物车合计
     */
    BigDecimal totalAmount(List<CartVO> carts);
}
