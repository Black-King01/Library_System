package com.course.library.service;

/** 所有无效凭据共用一种异常，不暴露账号是否存在或停用原因。 */
public final class AuthenticationFailure extends RuntimeException {
    public AuthenticationFailure() { super("用户名或密码错误"); }
}
