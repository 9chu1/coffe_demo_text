package com.coffee.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.coffee.common.BusinessException;
import com.coffee.dto.ProductDTO;
import com.coffee.entity.Category;
import com.coffee.entity.Product;
import com.coffee.mapper.CategoryMapper;
import com.coffee.mapper.ProductMapper;
import com.coffee.service.ProductService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.List;

@Service
public class ProductServiceImpl extends ServiceImpl<ProductMapper, Product> implements ProductService {

    private final CategoryMapper categoryMapper;

    public ProductServiceImpl(CategoryMapper categoryMapper) {
        this.categoryMapper = categoryMapper;
    }

    @Override
    public IPage<Product> adminPage(Long pageNum, Long pageSize, Long categoryId, String keyword) {
        LambdaQueryWrapper<Product> wrapper = buildWrapper(categoryId, keyword);
        wrapper.orderByDesc(Product::getCreatedAt);
        return this.page(new Page<>(pageNum, pageSize), wrapper);
    }

    @Override
    public IPage<Product> customerPage(Long pageNum, Long pageSize, Long categoryId, String keyword) {
        // 顾客端不展示已停用分类下的商品
        List<Long> enabledCategoryIds = categoryMapper.selectList(new LambdaQueryWrapper<Category>()
                        .eq(Category::getStatus, 1))
                .stream().map(Category::getId).toList();
        if (enabledCategoryIds.isEmpty()
                || (categoryId != null && !enabledCategoryIds.contains(categoryId))) {
            return new Page<>(pageNum, pageSize);
        }
        LambdaQueryWrapper<Product> wrapper = buildWrapper(categoryId, keyword);
        wrapper.eq(Product::getStatus, 1)
                .in(Product::getCategoryId, enabledCategoryIds)
                .orderByAsc(Product::getCategoryId)
                .orderByDesc(Product::getSales);
        return this.page(new Page<>(pageNum, pageSize), wrapper);
    }

    private LambdaQueryWrapper<Product> buildWrapper(Long categoryId, String keyword) {
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
        if (categoryId != null) {
            wrapper.eq(Product::getCategoryId, categoryId);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.like(Product::getName, keyword.trim());
        }
        return wrapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveProduct(ProductDTO dto) {
        if (categoryMapper.selectById(dto.getCategoryId()) == null) {
            throw new BusinessException("所选分类不存在");
        }
        if (!StringUtils.hasText(dto.getName())) {
            throw new BusinessException("请填写商品名称");
        }
        BigDecimal basePrice = dto.getBasePrice();
        if (basePrice == null || basePrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("基础价必须大于 0 元");
        }
        if (dto.getDailyStock() == null || dto.getDailyStock() < 0) {
            throw new BusinessException("每日库存不能小于 0");
        }
        if (dto.getStatus() == null || (dto.getStatus() != 0 && dto.getStatus() != 1)) {
            throw new BusinessException("商品状态不合法");
        }
        Product product;
        if (dto.getId() == null) {
            product = new Product();
            product.setSales(0);
        } else {
            product = this.getById(dto.getId());
            if (product == null) {
                throw new BusinessException("商品不存在");
            }
        }
        product.setCategoryId(dto.getCategoryId());
        product.setName(dto.getName().trim());
        product.setDescription(dto.getDescription());
        product.setBasePrice(basePrice);
        product.setImageUrl(dto.getImageUrl());
        product.setStatus(dto.getStatus());
        product.setDailyStock(dto.getDailyStock());
        this.saveOrUpdate(product);
    }

    @Override
    public void changeStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException("商品状态不合法");
        }
        Product product = this.getById(id);
        if (product == null) {
            throw new BusinessException("商品不存在");
        }
        product.setStatus(status);
        this.updateById(product);
    }

    @Override
    public boolean deductStock(Long productId, Integer quantity) {
        if (quantity == null || quantity <= 0) {
            return false;
        }
        LambdaUpdateWrapper<Product> wrapper = new LambdaUpdateWrapper<Product>()
                .eq(Product::getId, productId)
                .eq(Product::getStatus, 1)
                .ge(Product::getDailyStock, quantity)
                .setSql("daily_stock = daily_stock - " + quantity);
        int rows = this.baseMapper.update(null, wrapper);
        return rows > 0;
    }

    @Override
    public void restoreStock(Long productId, Integer quantity) {
        if (quantity == null || quantity <= 0) {
            return;
        }
        LambdaUpdateWrapper<Product> wrapper = new LambdaUpdateWrapper<Product>()
                .eq(Product::getId, productId)
                .setSql("daily_stock = daily_stock + " + quantity);
        this.baseMapper.update(null, wrapper);
    }

    @Override
    public void increaseSales(Long productId, Integer quantity) {
        if (quantity == null || quantity <= 0) {
            return;
        }
        LambdaUpdateWrapper<Product> wrapper = new LambdaUpdateWrapper<Product>()
                .eq(Product::getId, productId)
                .setSql("sales = sales + " + quantity);
        this.baseMapper.update(null, wrapper);
    }
}
