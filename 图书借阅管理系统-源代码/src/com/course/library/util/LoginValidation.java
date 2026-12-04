package com.course.library.util;

import com.course.library.entity.Role;
import java.util.LinkedHashMap;
import java.util.Map;

/** 登录字段及应用内回跳白名单；密码不得trim，登录不套用注册的8位下限。 */
public final class LoginValidation {
    private LoginValidation() { }
    /** @return 字段错误映射；用户名应先由请求入口去两端空白。 */
    public static Map<String,String> errors(String username, String password) {
        Map<String,String> errors = new LinkedHashMap<>();
        if (username == null || username.isEmpty()) errors.put("username", "请输入用户名");
        else if (!username.matches("[A-Za-z0-9_]{4,50}")) errors.put("username", "用户名为4—50位字母、数字或下划线");
        if (password == null || password.isEmpty()) errors.put("password", "请输入密码");
        else if (!password.matches("[\\x20-\\x7E]{1,64}")) errors.put("password", "密码最多64个可打印ASCII字符");
        return errors;
    }
    /** @return 精确白名单路径；外部URL、带查询串或角色不允许的路径回退到默认首页。 */
    public static String destination(String redirect, Role role) {
        if ("/books".equals(redirect)) return redirect;
        if (role == Role.ADMIN && "/admin/stats".equals(redirect)) return redirect;
        if (role == Role.READER && "/reader/borrows".equals(redirect)) return redirect;
        return role == Role.ADMIN ? "/admin/stats" : "/reader/borrows";
    }
    public static String safeRedirect(String redirect) {
        return "/books".equals(redirect) || "/admin/stats".equals(redirect) || "/reader/borrows".equals(redirect)
            ? redirect : "";
    }
}
