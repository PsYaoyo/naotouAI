package com.naotou.auth.service.impl;

import com.naotou.auth.entity.User;
import com.naotou.auth.mapper.UserMapper;
import com.naotou.auth.service.AuthService;
import com.naotou.common.constant.AuthConstants;
import com.naotou.common.dto.LoginResponse;
import com.naotou.common.dto.UserDTO;
import com.naotou.common.exception.BusinessException;
import com.naotou.common.exception.UnauthorizedException;
import com.naotou.common.utils.JwtUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserMapper userMapper;
    private final StringRedisTemplate redisTemplate;
    private final PasswordEncoder passwordEncoder;

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Override
    @Transactional
    public UserDTO register(String username, String password, String name) {
        // Check if username already exists
        User existing = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, username));
        if (existing != null) {
            throw new BusinessException("用户名已存在");
        }

        // Create user with BCrypt password
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setName(name != null ? name : username);
        user.setStatus(1);
        userMapper.insert(user);
        log.info("用户注册成功: userId={}, username={}", user.getId(), username);
        return toUserDTO(user);
    }

    @Override
    public LoginResponse login(String username, String password) {
        // Find user by username
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, username));
        if (user == null) {
            throw new BusinessException("用户名或密码错误");
        }
        if (user.getStatus() == 0) {
            throw new BusinessException("账号已被禁用");
        }

        // Verify password
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new BusinessException("用户名或密码错误");
        }

        // Issue tokens
        String accessToken = JwtUtil.createAccessToken(user.getId(), jwtSecret);
        String refreshToken = JwtUtil.createRefreshToken();

        String refreshKey = AuthConstants.REFRESH_TOKEN_PREFIX + user.getId() + ":" + refreshToken;
        redisTemplate.opsForValue().set(refreshKey, "1", 7, TimeUnit.DAYS);

        return LoginResponse.builder()
                .token(accessToken)
                .refreshToken(refreshToken)
                .expiresIn(JwtUtil.getAccessExpire() / 1000)
                .user(toUserDTO(user))
                .build();
    }

    @Override
    public LoginResponse refreshToken(String refreshToken) {
        // 通过扫描Redis key找到对应的用户
        String pattern = AuthConstants.REFRESH_TOKEN_PREFIX + "*:" + refreshToken;
        var keys = redisTemplate.keys(pattern);
        if (keys == null || keys.isEmpty()) {
            throw new UnauthorizedException("刷新令牌无效或已过期");
        }

        String key = keys.iterator().next();
        Long userId = Long.parseLong(key.split(":")[2]);

        // 删除旧的refresh token
        redisTemplate.delete(key);

        User user = userMapper.selectById(userId);
        if (user == null || user.getStatus() == 0) {
            throw new UnauthorizedException("用户不存在或已被禁用");
        }

        // 签发新Token
        String newAccessToken = JwtUtil.createAccessToken(userId, jwtSecret);
        String newRefreshToken = JwtUtil.createRefreshToken();

        String newRefreshKey = AuthConstants.REFRESH_TOKEN_PREFIX + userId + ":" + newRefreshToken;
        redisTemplate.opsForValue().set(newRefreshKey, "1", 7, TimeUnit.DAYS);

        return LoginResponse.builder()
                .token(newAccessToken)
                .refreshToken(newRefreshToken)
                .expiresIn(JwtUtil.getAccessExpire() / 1000)
                .user(toUserDTO(user))
                .build();
    }

    @Override
    public UserDTO getCurrentUser(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new UnauthorizedException("用户不存在");
        }
        return toUserDTO(user);
    }

    @Override
    public void logout(Long userId, String token) {
        // 将当前Token加入黑名单
        String jti = JwtUtil.getJti(token, jwtSecret);
        long remaining = JwtUtil.getAccessExpire() / 1000;
        redisTemplate.opsForValue().set(
                AuthConstants.BLACKLIST_PREFIX + jti,
                userId.toString(),
                remaining, TimeUnit.SECONDS
        );

        // 清除该用户所有RefreshToken
        String pattern = AuthConstants.REFRESH_TOKEN_PREFIX + userId + ":*";
        var keys = redisTemplate.keys(pattern);
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
        }

        log.info("用户注销: userId={}", userId);
    }

    private UserDTO toUserDTO(User user) {
        return new UserDTO(
                user.getId(),
                user.getUsername(),
                user.getName(),
                user.getAvatarUrl(),
                user.getEmail(),
                user.getDepartment()
        );
    }
}