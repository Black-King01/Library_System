package com.course.library.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import com.course.library.entity.*;
/** 对应borrow_rule表；只用于持久化，不直接作为JSON响应。 */
public class BorrowRule {
    /** 唯一规则行 */
    private Integer id = 1;
    /** 1—50 */
    private int maxBorrow = 5;
    /** 1—180 */
    private int borrowDays = 30;
    /** 1—90 */
    private int renewDays = 15;
    /** 0—5 */
    private int maxRenewCount = 1;
    /** 当前逾期是否禁借 */
    private boolean blockBorrowWhenOverdue = true;
    /** 当前逾期是否可续借 */
    private boolean allowRenewWhenOverdue = false;
    /** 对新借阅启用估算 */
    private boolean fineEnabled = false;
    /** 0.00—100.00 */
    private BigDecimal dailyFine = new BigDecimal("0.20");
    /** 每次成功修改加1 */
    private int version = 0;
    /** 初始化可无修改人 */
    private Long updatedBy;
    /** 最近修改时间 */
    private LocalDateTime updatedAt;
    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public int getMaxBorrow() { return maxBorrow; }
    public void setMaxBorrow(int maxBorrow) { this.maxBorrow = maxBorrow; }
    public int getBorrowDays() { return borrowDays; }
    public void setBorrowDays(int borrowDays) { this.borrowDays = borrowDays; }
    public int getRenewDays() { return renewDays; }
    public void setRenewDays(int renewDays) { this.renewDays = renewDays; }
    public int getMaxRenewCount() { return maxRenewCount; }
    public void setMaxRenewCount(int maxRenewCount) { this.maxRenewCount = maxRenewCount; }
    public boolean isBlockBorrowWhenOverdue() { return blockBorrowWhenOverdue; }
    public void setBlockBorrowWhenOverdue(boolean blockBorrowWhenOverdue) { this.blockBorrowWhenOverdue = blockBorrowWhenOverdue; }
    public boolean isAllowRenewWhenOverdue() { return allowRenewWhenOverdue; }
    public void setAllowRenewWhenOverdue(boolean allowRenewWhenOverdue) { this.allowRenewWhenOverdue = allowRenewWhenOverdue; }
    public boolean isFineEnabled() { return fineEnabled; }
    public void setFineEnabled(boolean fineEnabled) { this.fineEnabled = fineEnabled; }
    public BigDecimal getDailyFine() { return dailyFine; }
    public void setDailyFine(BigDecimal dailyFine) { this.dailyFine = dailyFine; }
    public int getVersion() { return version; }
    public void setVersion(int version) { this.version = version; }
    public Long getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(Long updatedBy) { this.updatedBy = updatedBy; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
