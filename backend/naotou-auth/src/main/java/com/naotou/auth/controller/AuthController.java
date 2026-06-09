package com.naotou.auth.controller;

import com.naotou.auth.service.AuthService;
import com.naotou.common.constant.AuthConstants;
import com.naotou.common.dto.LoginResponse;
import com.naotou.common.dto.R;
import com.naotou.common.dto.UserDTO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * 用户名密码登录
     */
    @PostMapping("/login")
    public R<LoginResponse> login(@RequestBody @Valid LoginReq req) {
        return R.ok(authService.login(req.getUsername(), req.getPassword()));
    }

    /**
     * 用户注册
     */
    @PostMapping("/register")
    public R<UserDTO> register(@RequestBody @Valid RegisterReq req) {
        return R.ok(authService.register(req.getUsername(), req.getPassword(), req.getName()));
    }

    /**
     * 刷新Token
     */
    @PostMapping("/refresh")
    public R<LoginResponse> refresh(@RequestBody RefreshRequest request) {
        return R.ok(authService.refreshToken(request.getRefreshToken()));
    }

    /**
     * 获取当前用户信息
     */
    @GetMapping("/me")
    public R<UserDTO> me(HttpServletRequest request) {
        Long userId = Long.parseLong(request.getHeader(AuthConstants.USER_ID_HEADER));
        return R.ok(authService.getCurrentUser(userId));
    }

    /**
     * 注销
     */
    @DeleteMapping("/logout")
    public R<Void> logout(HttpServletRequest request) {
        Long userId = Long.parseLong(request.getHeader(AuthConstants.USER_ID_HEADER));
        String token = request.getHeader(AuthConstants.TOKEN_HEADER);
        if (token != null && token.startsWith(AuthConstants.TOKEN_PREFIX)) {
            token = token.substring(AuthConstants.TOKEN_PREFIX.length());
        }
        authService.logout(userId, token);
        return R.ok();
    }

    @lombok.Data
    static class LoginReq {
        @NotBlank private String username;
        @NotBlank private String password;
    }

    @lombok.Data
    static class RegisterReq {
        @NotBlank private String username;
        @NotBlank private String password;
        private String name;
    }

    @lombok.Data
    static class RefreshRequest {
        private String refreshToken;
    }
}