package com.course.library.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;

/** 随机CSRF token，缺失或空token一律校验失败。 */
public final class CsrfUtil {
    private static final SecureRandom RANDOM = new SecureRandom();
    private CsrfUtil() { }
    public static String newToken() {
        byte[] bytes = new byte[32]; RANDOM.nextBytes(bytes); return HexFormat.of().formatHex(bytes);
    }
    public static boolean matches(String expected, String supplied) {
        if (expected == null || supplied == null || expected.isBlank() || supplied.isBlank()) return false;
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), supplied.getBytes(StandardCharsets.UTF_8));
    }
}
