package com.course.library.dto;

import com.course.library.entity.Role;
/** 只保存登录摘要，禁止加入密码或哈希。 */
public final class SessionPrincipal implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private final long userId;
    private final String username;
    private final Role role;
    public SessionPrincipal(long userId, String username, Role role) {
        if (userId <= 0 || username == null || role == null) throw new IllegalArgumentException("Invalid principal");
        this.userId = userId; this.username = username; this.role = role;
    }
    public long getUserId() { return userId; }
    public String getUsername() { return username; }
    public Role getRole() { return role; }
}
