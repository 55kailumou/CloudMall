package com.cloudmall.common.constant;

/**
 * 认证与网关透传常量定义
 */
public final class AuthConstants {

    private AuthConstants() {
    }

    public static final String HEADER_AUTHORIZATION = "Authorization";
    public static final String BEARER_PREFIX = "Bearer ";

    public static final String HEADER_USER_ID = "X-User-Id";
    public static final String HEADER_USERNAME = "X-Username";
    public static final String HEADER_USER_ROLE = "X-User-Role";

    public static final String ROLE_USER = "USER";
    public static final String ROLE_ADMIN = "ADMIN";

    public static final String INTERNAL_PATH_PREFIX = "/internal/";
}
