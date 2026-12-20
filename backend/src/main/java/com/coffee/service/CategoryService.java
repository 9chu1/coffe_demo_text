package com.coffee.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.coffee.dto.CategoryDTO;
import com.coffee.entity.Category;

import java.util.List;

public interface CategoryService extends IService<Category> {

    /**
     * 查询全部分类（可只看启用状态），按排序值返回
     */
    List<Category> listAll(Boolean onlyEnabled);

    /**
     * 新增或编辑分类
     */
    void saveCategory(CategoryDTO dto);
}
