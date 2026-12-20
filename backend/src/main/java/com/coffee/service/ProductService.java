package com.coffee.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.coffee.dto.ProductDTO;
import com.coffee.entity.Product;

public interface ProductService extends IService<Product> {

    /**
     * 管理端分页：分类筛选、名称搜索
     */
    IPage<Product> adminPage(Long pageNum, Long pageSize, Long categoryId, String keyword);

    /**
     * 顾客端分页：仅上架商品，分类筛选、名称搜索
     */
    IPage<Product> customerPage(Long pageNum, Long pageSize, Long categoryId, String keyword);

    /**
     * 新增或编辑商品
     */
    void saveProduct(ProductDTO dto);

    /**
     * 上下架
     */
    void changeStatus(Long id, Integer status);

    /**
     * 扣减库存（条件更新，不超卖），成功返回 true
     */
    boolean deductStock(Long productId, Integer quantity);

    /**
     * 回滚库存（取消订单时调用）
     */
    void restoreStock(Long productId, Integer quantity);

    /**
     * 增加销量
     */
    void increaseSales(Long productId, Integer quantity);
}
