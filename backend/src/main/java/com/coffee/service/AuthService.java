package com.coffee.service;

import com.coffee.dto.LoginDTO;
import com.coffee.dto.LoginVO;
import com.coffee.dto.RegisterDTO;

public interface AuthService {

    /**
     * 统一登录
     */
    LoginVO login(LoginDTO dto);

    /**
     * 顾客注册
     */
    void register(RegisterDTO dto);
}
