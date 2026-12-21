package com.course.library.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import com.course.library.entity.*;
/** 对应borrow_record表；只用于持久化，不直接作为JSON响应。 */
public class BorrowRecord {
    /** 借阅ID */
    private Long id;
    /** 不允许后续任意改写 */
    private Long bookId;
    /** 不允许后续任意改写 */
    private Long readerId;
    /** 实际借书操作者，可能是管理员 */
    private Long borrowOperatorId;
    /** 归还操作者 */
    private Long returnOperatorId;
    /** 借出时间 */
    private LocalDateTime borrowTime;
    /** 应还日，当天不逾期 */
    private LocalDate dueDate;
    /** 首次归还写入 */
    private LocalDateTime returnTime;
    /** BORROWING/RETURNING/RETURNED，无OVERDUE存储态 */
    private BorrowState state = BorrowState.BORROWING;
    /** 已续借次数 */
    private int renewCount = 0;
    /** 1—90，单次续借天数快照 */
    private int renewDaysSnapshot;
    /** 0—5，续借次数上限快照 */
    private int renewLimitSnapshot;
    /** 是否计算估算金额 */
    private boolean fineEnabledSnapshot;
    /** 当时每日费率 */
    private BigDecimal fineRateSnapshot;
    /** 仅RETURNED可归档 */
    private boolean archived = false;
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getBookId() { return bookId; }
    public void setBookId(Long bookId) { this.bookId = bookId; }
    public Long getReaderId() { return readerId; }
    public void setReaderId(Long readerId) { this.readerId = readerId; }
    public Long getBorrowOperatorId() { return borrowOperatorId; }
    public void setBorrowOperatorId(Long borrowOperatorId) { this.borrowOperatorId = borrowOperatorId; }
    public Long getReturnOperatorId() { return returnOperatorId; }
    public void setReturnOperatorId(Long returnOperatorId) { this.returnOperatorId = returnOperatorId; }
    public LocalDateTime getBorrowTime() { return borrowTime; }
    public void setBorrowTime(LocalDateTime borrowTime) { this.borrowTime = borrowTime; }
    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    public LocalDateTime getReturnTime() { return returnTime; }
    public void setReturnTime(LocalDateTime returnTime) { this.returnTime = returnTime; }
    public BorrowState getState() { return state; }
    public void setState(BorrowState state) { this.state = state; }
    public int getRenewCount() { return renewCount; }
    public void setRenewCount(int renewCount) { this.renewCount = renewCount; }
    public int getRenewDaysSnapshot() { return renewDaysSnapshot; }
    public void setRenewDaysSnapshot(int renewDaysSnapshot) { this.renewDaysSnapshot = renewDaysSnapshot; }
    public int getRenewLimitSnapshot() { return renewLimitSnapshot; }
    public void setRenewLimitSnapshot(int renewLimitSnapshot) { this.renewLimitSnapshot = renewLimitSnapshot; }
    public boolean isFineEnabledSnapshot() { return fineEnabledSnapshot; }
    public void setFineEnabledSnapshot(boolean fineEnabledSnapshot) { this.fineEnabledSnapshot = fineEnabledSnapshot; }
    public BigDecimal getFineRateSnapshot() { return fineRateSnapshot; }
    public void setFineRateSnapshot(BigDecimal fineRateSnapshot) { this.fineRateSnapshot = fineRateSnapshot; }
    public boolean isArchived() { return archived; }
    public void setArchived(boolean archived) { this.archived = archived; }
}
