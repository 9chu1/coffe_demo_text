package com.coffee.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.coffee.common.BusinessException;
import com.coffee.common.Constants;
import com.coffee.dto.ProfileUpdateDTO;
import com.coffee.dto.UserSaveDTO;
import com.coffee.entity.User;
import com.coffee.mapper.UserMapper;
import com.coffee.security.UserContext;
import com.coffee.service.UserService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.io.Serializable;
import java.util.Set;

@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    private static final Set<String> ROLES = Set.of(
            Constants.ROLE_CUSTOMER, Constants.ROLE_STAFF, Constants.ROLE_ADMIN);
    private static final Set<Integer> STATUSES = Set.of(0, 1);

    private final PasswordEncoder passwordEncoder;

    public UserServiceImpl(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public IPage<User> pageAccounts(Long pageNum, Long pageSize, String role, String keyword) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(role)) {
            wrapper.eq(User::getRole, role);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(User::getUsername, keyword)
                    .or().like(User::getRealName, keyword)
                    .or().like(User::getPhone, keyword));
        }
        wrapper.orderByDesc(User::getCreatedAt);
        IPage<User> page = this.page(new Page<>(pageNum, pageSize), wrapper);
        page.getRecords().forEach(u -> u.setPassword(null));
        return page;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveAccount(UserSaveDTO dto) {
        if (!ROLES.contains(dto.getRole())) {
            throw new BusinessException("账号角色不合法");
        }
        if (!STATUSES.contains(dto.getStatus())) {
            throw new BusinessException("账号状态不合法");
        }
        String username = dto.getUsername() == null ? "" : dto.getUsername().trim();
        if (username.length() < 3 || username.length() > 20) {
            throw new BusinessException("账号长度需为 3-20 位");
        }
        if (StringUtils.hasText(dto.getPassword())) {
            String password = dto.getPassword();
            if (password.length() < 6 || password.length() > 20) {
                throw new BusinessException("密码长度需为 6-20 位");
            }
        }

        User user;
        if (dto.getId() == null) {
            // 新增
            if (!StringUtils.hasText(dto.getPassword())) {
                throw new BusinessException("新建账号请填写初始密码");
            }
            Long count = this.count(new LambdaQueryWrapper<User>()
                    .eq(User::getUsername, username));
            if (count > 0) {
                throw new BusinessException("账号已存在");
            }
            user = new User();
            user.setUsername(username);
            user.setPassword(passwordEncoder.encode(dto.getPassword()));
        } else {
            // 编辑
            user = this.getById(dto.getId());
            if (user == null) {
                throw new BusinessException("账号不存在");
            }
            boolean demoteSelf = isCurrentUser(user) && !Constants.ROLE_ADMIN.equals(dto.getRole());
            if (demoteSelf) {
                throw new BusinessException("不能修改当前登录账号的管理员角色");
            }
            if (isCurrentUser(user) && Integer.valueOf(0).equals(dto.getStatus())) {
                throw new BusinessException("不能禁用当前登录账号");
            }
            // 停用/降级最后一个启用中的管理员会导致系统无法管理，必须拦截
            boolean wasEnabledAdmin = Constants.ROLE_ADMIN.equals(user.getRole())
                    && Integer.valueOf(1).equals(user.getStatus());
            boolean willBeEnabledAdmin = Constants.ROLE_ADMIN.equals(dto.getRole())
                    && Integer.valueOf(1).equals(dto.getStatus());
            if (wasEnabledAdmin && !willBeEnabledAdmin && countEnabledAdmins() <= 1) {
                throw new BusinessException("系统至少需要保留一个启用的管理员账号");
            }
            if (StringUtils.hasText(dto.getPassword())) {
                user.setPassword(passwordEncoder.encode(dto.getPassword()));
            }
            user.setUsername(username);
        }
        user.setRealName(dto.getRealName() == null ? null : dto.getRealName().trim());
        user.setPhone(dto.getPhone() == null ? null : dto.getPhone().trim());
        user.setRole(dto.getRole());
        user.setStatus(dto.getStatus());
        this.saveOrUpdate(user);
    }

    @Override
    public void changeStatus(Long id, Integer status) {
        if (!STATUSES.contains(status)) {
            throw new BusinessException("账号状态不合法");
        }
        User user = this.getById(id);
        if (user == null) {
            throw new BusinessException("账号不存在");
        }
        if (Integer.valueOf(0).equals(status)) {
            if (isCurrentUser(user)) {
                throw new BusinessException("不能禁用当前登录账号");
            }
            if (Constants.ROLE_ADMIN.equals(user.getRole())
                    && Integer.valueOf(1).equals(user.getStatus())
                    && countEnabledAdmins() <= 1) {
                throw new BusinessException("系统至少需要保留一个启用的管理员账号");
            }
        }
        user.setStatus(status);
        this.updateById(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean removeById(Serializable id) {
        User user = this.getById(id);
        if (user == null) {
            return false;
        }
        if (isCurrentUser(user)) {
            throw new BusinessException("不能删除当前登录账号");
        }
        if (Constants.ROLE_ADMIN.equals(user.getRole())
                && Integer.valueOf(1).equals(user.getStatus())
                && countEnabledAdmins() <= 1) {
            throw new BusinessException("系统至少需要保留一个启用的管理员账号");
        }
        return super.removeById(id);
    }

    @Override
    public void updateProfile(Long userId, ProfileUpdateDTO dto) {
        User user = this.getById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        if (StringUtils.hasText(dto.getRealName())) {
            user.setRealName(dto.getRealName().trim());
        }
        // 手机号允许清空：传入空字符串时保存为空
        if (dto.getPhone() != null) {
            user.setPhone(dto.getPhone().trim());
        }
        if (StringUtils.hasText(dto.getAvatar())) {
            user.setAvatar(dto.getAvatar().trim());
        }
        this.updateById(user);
    }

    private boolean isCurrentUser(User user) {
        Long currentId = UserContext.getUserId();
        return currentId != null && currentId.equals(user.getId());
    }

    private long countEnabledAdmins() {
        return this.count(new LambdaQueryWrapper<User>()
                .eq(User::getRole, Constants.ROLE_ADMIN)
                .eq(User::getStatus, 1));
    }
}
