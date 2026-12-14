package com.cloudmall.common.util;

import java.util.Locale;

/**
 * 敏感数据脱敏工具
 */
public final class DesensitizeUtils {

    private DesensitizeUtils() {
    }

    /**
     * 手机号掩码：13800138000 -> 138****8000
     */
    public static String maskPhone(String phone) {
        if (phone == null || phone.isBlank()) {
            return phone;
        }
        String trimmed = phone.trim();
        if (trimmed.length() < 7) {
            return "****";
        }
        if (trimmed.length() == 11) {
            return trimmed.substring(0, 3) + "****" + trimmed.substring(7);
        }
        return trimmed.substring(0, 3) + "****" + trimmed.substring(trimmed.length() - 3);
    }

    /**
     * 判断参数键名是否为敏感字段（用于日志过滤）
     */
    public static boolean isSensitiveKey(String key) {
        if (key == null || key.isBlank()) {
            return false;
        }
        String lower = key.toLowerCase(Locale.ROOT);
        return lower.contains("password")
                || lower.contains("pwd")
                || lower.contains("token")
                || lower.contains("secret");
    }
}
