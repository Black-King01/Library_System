package com.course.library.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import com.course.library.entity.*;
/** 对应sys_user表；只用于持久化，不直接作为JSON响应。 */
public class User {
    /** 用户ID */
    private Long id;
    /** 登录名，删除后保留占位 */
    private String username;
    /** 完整BCrypt哈希，无独立salt列 */
    private String passwordHash;
    /** ADMIN或READER；客户端不能提权 */
    private Role role = Role.READER;
    /** 系统账号启用状态 */
    private boolean enabled = true;
    /** 逻辑删除标记 */
    private boolean deleted = false;
    /** 创建时间 */
    private LocalDateTime createdAt;
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public boolean isDeleted() { return deleted; }
    public void setDeleted(boolean deleted) { this.deleted = deleted; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
