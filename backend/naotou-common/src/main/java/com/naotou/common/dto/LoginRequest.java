package com.naotou.common.dto;

import lombok.Data;

/**
 * 登录请求
 */
@Data
public class LoginRequest {
    /** OAuth2授权码 */
    private String code;
    /** 防CSRF的state */
    private String state;
}