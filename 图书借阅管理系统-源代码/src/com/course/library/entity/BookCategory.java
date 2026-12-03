package com.course.library.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import com.course.library.entity.*;
/** 对应book_category表；只用于持久化，不直接作为JSON响应。 */
public class BookCategory {
    /** 分类ID */
    private Long id;
    /** 分类名称 */
    private String name;
    /** 停用前必须处理上架图书 */
    private boolean enabled = true;
    /** 保留历史的逻辑状态 */
    private boolean deleted = false;
    /** 创建时间 */
    private LocalDateTime createdAt;
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public boolean isDeleted() { return deleted; }
    public void setDeleted(boolean deleted) { this.deleted = deleted; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
