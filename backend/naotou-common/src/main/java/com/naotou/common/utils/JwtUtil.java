package com.naotou.common.utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.UUID;

/**
 * JWT 工具类
 */
public class JwtUtil {

    private static final long ACCESS_EXPIRE = 2 * 60 * 60 * 1000L; // 2小时
    private static final long REFRESH_EXPIRE = 7 * 24 * 60 * 60 * 1000L; // 7天

    /**
     * 生成密钥
     */
    public static SecretKey getKey(String secret) {
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        // 确保密钥长度 >= 256 bits
        if (keyBytes.length < 32) {
            byte[] padded = new byte[32];
            System.arraycopy(keyBytes, 0, padded, 0, keyBytes.length);
            keyBytes = padded;
        }
        return Keys.hmacShaKeyFor(keyBytes);
    }

    /**
     * 签发访问令牌
     */
    public static String createAccessToken(Long userId, String secret) {
        String jti = UUID.randomUUID().toString().replace("-", "");
        Date now = new Date();
        Date expiry = new Date(now.getTime() + ACCESS_EXPIRE);

        return Jwts.builder()
                .subject(userId.toString())
                .id(jti)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(getKey(secret))
                .compact();
    }

    /**
     * 签发刷新令牌（不带过期时间，由Redis管理）
     */
    public static String createRefreshToken() {
        return UUID.randomUUID().toString().replace("-", "")
                + UUID.randomUUID().toString().replace("-", "");
    }

    /**
     * 解析Token
     */
    public static Claims parseToken(String token, String secret) {
        return Jwts.parser()
                .verifyWith(getKey(secret))
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * 验证Token是否有效
     */
    public static boolean validate(String token, String secret) {
        try {
            parseToken(token, secret);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * 从Token中获取用户ID
     */
    public static Long getUserId(String token, String secret) {
        Claims claims = parseToken(token, secret);
        return Long.parseLong(claims.getSubject());
    }

    /**
     * 从Token中获取JTI
     */
    public static String getJti(String token, String secret) {
        Claims claims = parseToken(token, secret);
        return claims.getId();
    }

    public static long getAccessExpire() {
        return ACCESS_EXPIRE;
    }
}