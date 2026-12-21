package com.course.library.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import com.course.library.entity.*;
/** 借阅JSP视图，不新增借阅JSON接口。 */
public class BorrowView {
    private static final DateTimeFormatter DISPLAY_TIME=DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    /** 借阅展示字段 */
    private long borrowId;
    /** 借阅展示字段 */
    private long bookId;
    /** 借阅展示字段 */
    private long readerId;
    /** 借阅展示字段 */
    private String bookTitle;
    /** 借阅展示字段 */
    private String readerName;
    /** 借阅展示字段 */
    private LocalDateTime borrowTime;
    /** 借阅展示字段 */
    private LocalDate dueDate;
    /** 借阅展示字段 */
    private LocalDateTime returnTime;
    /** 借阅展示字段 */
    private BorrowState state;
    /** 借阅展示字段 */
    private int renewCount;
    /** 借阅展示字段 */
    private long overdueDays;
    /** 借阅展示字段 */
    private BigDecimal estimatedFine;
    /** 罚金估算是否启用（用于三态展示） */
    private boolean fineEnabled;
    /** 罚金来源：CURRENT 当前规则 / SNAPSHOT 借出快照 */
    private String fineSource;
    /** 管理员列表可查看历史归档标记 */
    private boolean archived;
    public long getBorrowId() { return borrowId; }
    public void setBorrowId(long borrowId) { this.borrowId = borrowId; }
    public long getBookId() { return bookId; }
    public void setBookId(long bookId) { this.bookId = bookId; }
    public long getReaderId() { return readerId; }
    public void setReaderId(long readerId) { this.readerId = readerId; }
    public String getBookTitle() { return bookTitle; }
    public void setBookTitle(String bookTitle) { this.bookTitle = bookTitle; }
    public String getReaderName() { return readerName; }
    public void setReaderName(String readerName) { this.readerName = readerName; }
    public LocalDateTime getBorrowTime() { return borrowTime; }
    public void setBorrowTime(LocalDateTime borrowTime) { this.borrowTime = borrowTime; }
    public String getBorrowTimeText() { return borrowTime==null?"":DISPLAY_TIME.format(borrowTime); }
    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    public LocalDateTime getReturnTime() { return returnTime; }
    public void setReturnTime(LocalDateTime returnTime) { this.returnTime = returnTime; }
    public String getReturnTimeText() { return returnTime==null?"":DISPLAY_TIME.format(returnTime); }
    public BorrowState getState() { return state; }
    public void setState(BorrowState state) { this.state = state; }
    public int getRenewCount() { return renewCount; }
    public void setRenewCount(int renewCount) { this.renewCount = renewCount; }
    public long getOverdueDays() { return overdueDays; }
    public void setOverdueDays(long overdueDays) { this.overdueDays = overdueDays; }
    public BigDecimal getEstimatedFine() { return estimatedFine; }
    public void setEstimatedFine(BigDecimal estimatedFine) { this.estimatedFine = estimatedFine; }
    public boolean isFineEnabled() { return fineEnabled; }
    public void setFineEnabled(boolean fineEnabled) { this.fineEnabled = fineEnabled; }
    public String getFineSource() { return fineSource; }
    public void setFineSource(String fineSource) { this.fineSource = fineSource; }
    public boolean isArchived() { return archived; }
    public void setArchived(boolean archived) { this.archived = archived; }
}
