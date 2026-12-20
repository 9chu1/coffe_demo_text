package com.coffee.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.coffee.common.BusinessException;
import com.coffee.dto.CategoryDTO;
import com.coffee.entity.Category;
import com.coffee.entity.Product;
import com.coffee.mapper.CategoryMapper;
import com.coffee.mapper.ProductMapper;
import com.coffee.service.CategoryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CategoryServiceImpl extends ServiceImpl<CategoryMapper, Category> implements CategoryService {

    private final ProductMapper productMapper;

    public CategoryServiceImpl(ProductMapper productMapper) {
        this.productMapper = productMapper;
    }

    @Override
    public List<Category> listAll(Boolean onlyEnabled) {
        LambdaQueryWrapper<Category> wrapper = new LambdaQueryWrapper<>();
        if (Boolean.TRUE.equals(onlyEnabled)) {
            wrapper.eq(Category::getStatus, 1);
        }
        wrapper.orderByAsc(Category::getSort);
        return this.list(wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveCategory(CategoryDTO dto) {
        Category category;
        if (dto.getId() == null) {
            category = new Category();
        } else {
            category = this.getById(dto.getId());
            if (category == null) {
                throw new BusinessException("分类不存在");
            }
        }
        category.setName(dto.getName());
        category.setSort(dto.getSort());
        category.setStatus(dto.getStatus());
        this.saveOrUpdate(category);
    }

    /**
     * 删除分类前校验是否仍有商品引用
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean removeById(java.io.Serializable id) {
        Long categoryId = Long.valueOf(id.toString());
        Long productCount = productMapper.selectCount(
                new LambdaQueryWrapper<Product>().eq(Product::getCategoryId, categoryId));
        if (productCount > 0) {
            throw new BusinessException("该分类下仍有商品，无法删除");
        }
        return super.removeById(id);
    }
}
