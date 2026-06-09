package com.naotou.auth.service;

import com.naotou.common.dto.LoginResponse;
import com.naotou.common.dto.UserDTO;

/**
 * 认证服务接口
 */
public interface AuthService {

    /**
     * 用户名密码登录
     */
    LoginResponse login(String username, String password);

    /**
     * 用户注册
     */
    UserDTO register(String username, String password, String name);

    /**
     * 刷新Token
     */
    LoginResponse refreshToken(String refreshToken);

    /**
     * 获取当前用户信息
     */
    UserDTO getCurrentUser(Long userId);

    /**
     * 注销
     */
    void logout(Long userId, String token);
}