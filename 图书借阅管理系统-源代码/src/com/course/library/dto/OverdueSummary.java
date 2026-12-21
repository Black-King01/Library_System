package com.course.library.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** 读者「我的借阅」顶部逾期/临期汇总；用于提醒条展示，不参与列表分页。 */
public class OverdueSummary {
    /** 逾期本数 */
    private int overdueCount;
    /** 最长逾期天数 */
    private long maxOverdueDays;
    /** 估算罚金合计；规则未开启计费时为 null，前端不显示金额 */
    private BigDecimal fineTotal;
    /** 临期记录（应还日期升序） */
    private List<DueSoon> dueSoon = new ArrayList<>();

    public int getOverdueCount() { return overdueCount; }
    public void setOverdueCount(int overdueCount) { this.overdueCount = overdueCount; }
    public long getMaxOverdueDays() { return maxOverdueDays; }
    public void setMaxOverdueDays(long maxOverdueDays) { this.maxOverdueDays = maxOverdueDays; }
    public BigDecimal getFineTotal() { return fineTotal; }
    public void setFineTotal(BigDecimal fineTotal) { this.fineTotal = fineTotal; }
    public List<DueSoon> getDueSoon() { return dueSoon; }
    public void setDueSoon(List<DueSoon> dueSoon) { this.dueSoon = dueSoon; }

    /** 单条临期记录。 */
    public static class DueSoon {
        private String bookTitle;
        private LocalDate dueDate;
        /** 是否可续借：renewCount 未达快照上限 */
        private boolean renewable;
        public String getBookTitle() { return bookTitle; }
        public void setBookTitle(String bookTitle) { this.bookTitle = bookTitle; }
        public LocalDate getDueDate() { return dueDate; }
        public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
        public boolean isRenewable() { return renewable; }
        public void setRenewable(boolean renewable) { this.renewable = renewable; }
    }
}
