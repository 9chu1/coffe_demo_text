package com.coffee.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.coffee.common.PageResult;
import com.coffee.common.Result;
import com.coffee.dto.ProductDTO;
import com.coffee.entity.Product;
import com.coffee.security.RequiresRole;
import com.coffee.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    /**
     * 管理端分页
     */
    @RequiresRole("ADMIN")
    @GetMapping("/page")
    public Result<PageResult<Product>> adminPage(@RequestParam(defaultValue = "1") Long pageNum,
                                                 @RequestParam(defaultValue = "10") Long pageSize,
                                                 @RequestParam(required = false) Long categoryId,
                                                 @RequestParam(required = false) String keyword) {
        IPage<Product> page = productService.adminPage(pageNum, pageSize, categoryId, keyword);
        return Result.success(PageResult.of(page));
    }

    /**
     * 顾客端分页（登录后可访问，未登录浏览由前端放行；这里要求登录以便后续加购）
     */
    @GetMapping("/customer/page")
    public Result<PageResult<Product>> customerPage(@RequestParam(defaultValue = "1") Long pageNum,
                                                    @RequestParam(defaultValue = "10") Long pageSize,
                                                    @RequestParam(required = false) Long categoryId,
                                                    @RequestParam(required = false) String keyword) {
        IPage<Product> page = productService.customerPage(pageNum, pageSize, categoryId, keyword);
        return Result.success(PageResult.of(page));
    }

    @GetMapping("/{id}")
    public Result<Product> detail(@PathVariable Long id) {
        return Result.success(productService.getById(id));
    }

    @RequiresRole("ADMIN")
    @PostMapping("/save")
    public Result<Void> save(@Valid @RequestBody ProductDTO dto) {
        productService.saveProduct(dto);
        return Result.success();
    }

    @RequiresRole("ADMIN")
    @PutMapping("/{id}/status/{status}")
    public Result<Void> changeStatus(@PathVariable Long id, @PathVariable Integer status) {
        productService.changeStatus(id, status);
        return Result.success();
    }

    @RequiresRole("ADMIN")
    @DeleteMapping("/{id}")
    public Result<Void> remove(@PathVariable Long id) {
        productService.removeById(id);
        return Result.success();
    }
}
