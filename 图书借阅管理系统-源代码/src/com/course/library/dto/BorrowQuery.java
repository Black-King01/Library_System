package com.course.library.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import com.course.library.entity.*;
/** 借阅列表查询条件。 */
public class BorrowQuery {
    /** 分页 */
    private PageQuery page = new PageQuery();
    /** 管理筛选；读者路径由身份覆盖 */
    private Long readerId;
    /** 状态 */
    private BorrowState state;
    /** 仅当前逾期 */
    private boolean overdueOnly = false;
    /** 归档筛选，仅管理员可选 */
    private boolean archived = false;
    /** 关键字搜索：书名/ISBN/读者姓名模糊 + 借阅编号精确 */
    private String keyword;
    /** 由Service注入的上海业务日期，不接受请求参数。 */
    private LocalDate today = LocalDate.now(java.time.ZoneId.of("Asia/Shanghai"));
    public PageQuery getPage() { return page; }
    public void setPage(PageQuery page) { this.page = page; }
    public Long getReaderId() { return readerId; }
    public void setReaderId(Long readerId) { this.readerId = readerId; }
    public BorrowState getState() { return state; }
    public void setState(BorrowState state) { this.state = state; }
    public boolean isOverdueOnly() { return overdueOnly; }
    public void setOverdueOnly(boolean overdueOnly) { this.overdueOnly = overdueOnly; }
    public boolean isArchived() { return archived; }
    public void setArchived(boolean archived) { this.archived = archived; }
    public String getKeyword() { return keyword; }
    public void setKeyword(String keyword) { this.keyword = keyword; }
    public LocalDate getToday() { return today; }
    public void setToday(LocalDate today) { this.today = today; }
}
