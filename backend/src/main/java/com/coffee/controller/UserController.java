package com.coffee.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.coffee.common.PageResult;
import com.coffee.common.Result;
import com.coffee.common.BusinessException;
import com.coffee.dto.ProfileUpdateDTO;
import com.coffee.dto.UserSaveDTO;
import com.coffee.entity.User;
import com.coffee.security.RequiresRole;
import com.coffee.security.UserContext;
import com.coffee.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    /**
     * 管理端分页查询账号
     */
    @RequiresRole("ADMIN")
    @GetMapping("/page")
    public Result<PageResult<User>> page(@RequestParam(defaultValue = "1") Long pageNum,
                                         @RequestParam(defaultValue = "10") Long pageSize,
                                         @RequestParam(required = false) String role,
                                         @RequestParam(required = false) String keyword) {
        IPage<User> page = userService.pageAccounts(pageNum, pageSize, role, keyword);
        return Result.success(PageResult.of(page));
    }

    /**
     * 管理端新增/编辑账号
     */
    @RequiresRole("ADMIN")
    @PostMapping("/save")
    public Result<Void> save(@Valid @RequestBody UserSaveDTO dto) {
        userService.saveAccount(dto);
        return Result.success();
    }

    /**
     * 管理端启用/禁用账号
     */
    @RequiresRole("ADMIN")
    @PutMapping("/{id}/status/{status}")
    public Result<Void> changeStatus(@PathVariable Long id, @PathVariable Integer status) {
        userService.changeStatus(id, status);
        return Result.success();
    }

    /**
     * 管理端删除账号
     */
    @RequiresRole("ADMIN")
    @org.springframework.web.bind.annotation.DeleteMapping("/{id}")
    public Result<Void> remove(@PathVariable Long id) {
        userService.removeById(id);
        return Result.success();
    }

    /**
     * 顾客修改个人资料
     */
    @RequiresRole({"CUSTOMER", "STAFF", "ADMIN"})
    @PutMapping("/profile")
    public Result<Void> updateProfile(@Valid @RequestBody ProfileUpdateDTO dto) {
        userService.updateProfile(UserContext.getUserId(), dto);
        return Result.success();
    }

    /**
     * 查询当前登录人信息
     */
    @GetMapping("/current")
    public Result<User> current() {
        User user = userService.getById(UserContext.getUserId());
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        user.setPassword(null);
        return Result.success(user);
    }
}
