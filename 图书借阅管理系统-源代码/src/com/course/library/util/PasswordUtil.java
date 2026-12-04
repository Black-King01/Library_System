package com.course.library.util;

/** BCrypt工具契约；现由BCryptPasswordUtil使用已确认的jBCrypt 0.4实现。 */
public interface PasswordUtil {
    /** @param password 经输入规则校验后的明文；不得记录日志。 @return 完整BCrypt哈希 */
    String hash(String password);
    /** @return 仅密码与哈希真实匹配时为true；未接入时不能默认通过。 */
    boolean verify(String password, String passwordHash);
}
