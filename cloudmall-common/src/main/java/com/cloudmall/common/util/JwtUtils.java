package com.cloudmall.common.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * 基于 JJWT 0.12.x 的 JWT 工具类
 */
public final class JwtUtils {

    /**
     * 默认密钥（至少 32 字节以适配 HS256）
     */
    public static final String DEFAULT_SECRET = "CloudMallMicroserviceJwtSecretKey2026!@#";
    public static final long DEFAULT_EXPIRE_MILLIS = 24L * 60 * 60 * 1000;

    public static final String CLAIM_USER_ID = "userId";
    public static final String CLAIM_USERNAME = "username";
    public static final String CLAIM_ROLE = "role";

    private JwtUtils() {
    }

    public static String generateToken(Long userId, String username, String role) {
        return generateToken(userId, username, role, DEFAULT_SECRET, DEFAULT_EXPIRE_MILLIS);
    }

    public static String generateToken(Long userId, String username, String role, String secret, long expireMillis) {
        Date now = new Date();
        Date expiration = new Date(now.getTime() + expireMillis);
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim(CLAIM_USER_ID, userId)
                .claim(CLAIM_USERNAME, username)
                .claim(CLAIM_ROLE, role)
                .issuedAt(now)
                .expiration(expiration)
                .signWith(buildKey(secret))
                .compact();
    }

    public static Claims parseClaims(String token) {
        return parseClaims(token, DEFAULT_SECRET);
    }

    public static Claims parseClaims(String token, String secret) {
        return Jwts.parser()
                .verifyWith(buildKey(secret))
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public static boolean isValid(String token) {
        return isValid(token, DEFAULT_SECRET);
    }

    public static boolean isValid(String token, String secret) {
        if (token == null || token.isBlank()) {
            return false;
        }
        try {
            parseClaims(token, secret);
            return true;
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    private static SecretKey buildKey(String secret) {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }
}
