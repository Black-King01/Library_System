package com.course.library.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import com.course.library.entity.*;
/** 对应reader表；只用于持久化，不直接作为JSON响应。 */
public class Reader {
    /** 读者ID */
    private Long id;
    /** 一个读者账号一个档案 */
    private Long userId;
    /** 由已生成user_id派生，如R加十进制ID */
    private String readerNo;
    /** 姓名 */
    private String name;
    /** PENDING/APPROVED/REJECTED */
    private ApprovalStatus approvalStatus = ApprovalStatus.PENDING;
    /** 审核原因，拒绝时必须填写 */
    private String approvalNote = "";
    /** 档案启用，不等同账号启用 */
    private boolean enabled = true;
    /** NULL沿用全局，否则1—50 */
    private Integer maxBorrowOverride;
    /** 配套逻辑删除 */
    private boolean deleted = false;
    /** 创建时间 */
    private LocalDateTime createdAt;
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getReaderNo() { return readerNo; }
    public void setReaderNo(String readerNo) { this.readerNo = readerNo; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public ApprovalStatus getApprovalStatus() { return approvalStatus; }
    public void setApprovalStatus(ApprovalStatus approvalStatus) { this.approvalStatus = approvalStatus; }
    public String getApprovalNote() { return approvalNote; }
    public void setApprovalNote(String approvalNote) { this.approvalNote = approvalNote; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public Integer getMaxBorrowOverride() { return maxBorrowOverride; }
    public void setMaxBorrowOverride(Integer maxBorrowOverride) { this.maxBorrowOverride = maxBorrowOverride; }
    public boolean isDeleted() { return deleted; }
    public void setDeleted(boolean deleted) { this.deleted = deleted; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
