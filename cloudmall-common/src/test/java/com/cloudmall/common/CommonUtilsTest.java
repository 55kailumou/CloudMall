package com.cloudmall.common;

import com.cloudmall.common.util.DesensitizeUtils;
import com.cloudmall.common.util.JwtUtils;
import com.cloudmall.common.util.PasswordUtils;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CommonUtilsTest {

    /**
     * 与 deploy/init-sql/01_init_user.sql 中种子账号密码 (123456) 保持一致
     */
    public static final String SEED_USER_PASSWORD_HASH =
            "$2a$10$5/M2UYcaJd4F3qmxJP.a1ulXzHQfw0rSZsDxQ6dqWMieCEDZyuVqK";

    @Test
    void testJwtGenerateParseAndTamper() {
        String token = JwtUtils.generateToken(1001L, "alice", "USER");
        assertNotNull(token);
        assertTrue(JwtUtils.isValid(token));

        Claims claims = JwtUtils.parseClaims(token);
        assertEquals("1001", claims.getSubject());
        assertEquals(1001L, claims.get(JwtUtils.CLAIM_USER_ID, Long.class));
        assertEquals("alice", claims.get(JwtUtils.CLAIM_USERNAME, String.class));
        assertEquals("USER", claims.get(JwtUtils.CLAIM_ROLE, String.class));

        // 篡改签名后应校验失败
        String tampered = token.substring(0, token.length() - 2) + "xx";
        assertFalse(JwtUtils.isValid(tampered));
        assertFalse(JwtUtils.isValid(""));
        assertFalse(JwtUtils.isValid(null));
    }

    @Test
    void testPasswordEncodeAndSeedMatch() {
        String encoded = PasswordUtils.encode("123456");
        assertNotEquals("123456", encoded);
        assertTrue(PasswordUtils.matches("123456", encoded));
        assertFalse(PasswordUtils.matches("wrong_pwd", encoded));

        // 校验初始化 SQL 种子哈希确实对应明文 123456
        assertTrue(PasswordUtils.matches("123456", SEED_USER_PASSWORD_HASH));
    }

    @Test
    void testDesensitizePhoneAndSensitiveKeys() {
        assertEquals("138****8000", DesensitizeUtils.maskPhone("13800138000"));
        assertEquals("****", DesensitizeUtils.maskPhone("12345"));
        assertNull(DesensitizeUtils.maskPhone(null));

        assertTrue(DesensitizeUtils.isSensitiveKey("password"));
        assertTrue(DesensitizeUtils.isSensitiveKey("oldPwd"));
        assertTrue(DesensitizeUtils.isSensitiveKey("accessToken"));
        assertFalse(DesensitizeUtils.isSensitiveKey("username"));
    }
}
