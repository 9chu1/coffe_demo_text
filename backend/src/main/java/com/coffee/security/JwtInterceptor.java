package com.coffee.security;

import com.coffee.common.BusinessException;
import com.coffee.common.Constants;
import com.coffee.common.ResultCode;
import com.coffee.entity.User;
import com.coffee.mapper.UserMapper;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.util.StringUtils;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;

/**
 * 登录与角色拦截器
 */
public class JwtInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;
    private final UserMapper userMapper;

    public JwtInterceptor(JwtUtil jwtUtil, UserMapper userMapper) {
        this.jwtUtil = jwtUtil;
        this.userMapper = userMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        // 解析 token（可选登录的接口也尽量解析，便于获取当前用户）
        String token = resolveToken(request);
        if (StringUtils.hasText(token)) {
            Claims claims = jwtUtil.parseToken(token);
            if (claims != null) {
                Long userId = claims.get("userId", Long.class);
                // 以数据库为准校验账号是否仍存在、是否被禁用、角色是否被调整
                User user = userId == null ? null : userMapper.selectById(userId);
                if (user == null || user.getStatus() == null || user.getStatus() == 0) {
                    throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(),
                            "账号已被禁用或不存在，请重新登录");
                }
                UserContext.set(new UserContext.LoginUser(user.getId(), user.getUsername(), user.getRole()));
            }
        }

        // 方法级注解优先于类级注解
        RequiresRole methodAnnotation = handlerMethod.getMethodAnnotation(RequiresRole.class);
        RequiresRole classAnnotation = handlerMethod.getBeanType().getAnnotation(RequiresRole.class);
        RequiresRole requiresRole = methodAnnotation != null ? methodAnnotation : classAnnotation;

        if (requiresRole != null) {
            if (!UserContext.isLogin()) {
                throw new BusinessException(ResultCode.UNAUTHORIZED);
            }
            String currentRole = UserContext.getRole();
            boolean allowed = Arrays.asList(requiresRole.value()).contains(currentRole);
            if (!allowed) {
                throw new BusinessException(ResultCode.FORBIDDEN);
            }
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        UserContext.clear();
    }

    private String resolveToken(HttpServletRequest request) {
        String bearer = request.getHeader(Constants.AUTH_HEADER);
        if (StringUtils.hasText(bearer) && bearer.startsWith(Constants.TOKEN_PREFIX)) {
            return bearer.substring(Constants.TOKEN_PREFIX.length());
        }
        return null;
    }
}
