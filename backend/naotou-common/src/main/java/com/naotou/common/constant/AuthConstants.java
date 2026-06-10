package com.naotou.common.constant;

/**
 * 认证相关常量
 */
public class AuthConstants {

    /** Token请求头 */
    public static final String TOKEN_HEADER = "Authorization";

    /** Token前缀 */
    public static final String TOKEN_PREFIX = "Bearer ";

    /** 用户ID请求头（网关注入） */
    public static final String USER_ID_HEADER = "X-User-Id";

    /** 用户名称请求头（网关注入） */
    public static final String USER_NAME_HEADER = "X-User-Name";

    /** Redis刷新令牌前缀 */
    public static final String REFRESH_TOKEN_PREFIX = "naotou:refresh:";

    /** Redis刷新令牌反向索引（token→userId，用于O(1)查找） */
    public static final String REFRESH_TOKEN_INDEX = "naotou:refresh_token:";

    /** Redis黑名单前缀 */
    public static final String BLACKLIST_PREFIX = "naotou:blacklist:";

    /** 登录白名单路径 */
    public static final String[] AUTH_WHITELIST = {
            "/api/auth/login",
            "/api/auth/register"
    };
}