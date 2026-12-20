package com.coffee.controller;

import com.coffee.common.Result;
import com.coffee.dto.CategoryDTO;
import com.coffee.entity.Category;
import com.coffee.security.RequiresRole;
import com.coffee.service.CategoryService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/categories")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public Result<List<Category>> list(@RequestParam(required = false) Boolean onlyEnabled) {
        return Result.success(categoryService.listAll(onlyEnabled));
    }

    @RequiresRole("ADMIN")
    @PostMapping("/save")
    public Result<Void> save(@Valid @RequestBody CategoryDTO dto) {
        categoryService.saveCategory(dto);
        return Result.success();
    }

    @RequiresRole("ADMIN")
    @DeleteMapping("/{id}")
    public Result<Void> remove(@PathVariable Long id) {
        categoryService.removeById(id);
        return Result.success();
    }
}
