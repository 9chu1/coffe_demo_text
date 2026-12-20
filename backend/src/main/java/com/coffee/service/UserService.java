package com.coffee.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.coffee.dto.ProfileUpdateDTO;
import com.coffee.dto.UserSaveDTO;
import com.coffee.entity.User;

public interface UserService extends IService<User> {

    /**
     * 分页查询员工/账号，可按角色、账号关键字筛选
     */
    IPage<User> pageAccounts(Long pageNum, Long pageSize, String role, String keyword);

    /**
     * 管理员新增或编辑账号
     */
    void saveAccount(UserSaveDTO dto);

    /**
     * 管理员启用/禁用账号
     */
    void changeStatus(Long id, Integer status);

    /**
     * 顾客修改个人资料
     */
    void updateProfile(Long userId, ProfileUpdateDTO dto);
}
