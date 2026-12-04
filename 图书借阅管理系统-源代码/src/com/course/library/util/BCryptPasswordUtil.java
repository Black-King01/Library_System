package com.course.library.util;

import org.mindrot.jbcrypt.BCrypt;

/** 使用现有jBCrypt 0.4；cost固定10，不提供明文或弱哈希兜底。 */
public final class BCryptPasswordUtil implements PasswordUtil {
    /** @param password 8—64个可打印ASCII字符，保留首尾空格 @return 独立盐的完整BCrypt哈希 */
    @Override public String hash(String password) {
        if (password == null || !password.matches("[\\x20-\\x7E]{8,64}"))
            throw new IllegalArgumentException("Invalid new password");
        return BCrypt.hashpw(password, BCrypt.gensalt(10));
    }

    /** @return 非空口令与合法BCrypt哈希匹配时为true；坏数据安全拒绝。 */
    @Override public boolean verify(String password, String passwordHash) {
        if (password == null || !password.matches("[\\x20-\\x7E]{1,64}") || passwordHash == null
                || !passwordHash.matches("\\$2a\\$(0[4-9]|1[0-4])\\$[./A-Za-z0-9]{53}")) return false;
        try { return BCrypt.checkpw(password, passwordHash); }
        catch (IllegalArgumentException exception) { return false; }
    }
}
