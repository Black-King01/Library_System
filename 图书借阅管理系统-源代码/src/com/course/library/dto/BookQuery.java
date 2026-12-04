package com.course.library.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import com.course.library.entity.*;
/** Service应用角色限制后再传给DAO，不信任客户端状态筛选。 */
public class BookQuery {
    /** 分页 */
    private PageQuery page = new PageQuery();
    /** 关键字 */
    private String keyword;
    /** 分类 */
    private Long categoryId;
    /** 状态 */
    private BookStatus status;
    /** 服务端目录可见性约束，绝不从客户端绑定。 */
    private boolean onShelfOnly;
    public boolean isOnShelfOnly() { return onShelfOnly; }
    public void setOnShelfOnly(boolean onShelfOnly) { this.onShelfOnly = onShelfOnly; }
    public PageQuery getPage() { return page; }
    public void setPage(PageQuery page) { this.page = page; }
    public String getKeyword() { return keyword; }
    public void setKeyword(String keyword) { this.keyword = keyword; }
    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
    public BookStatus getStatus() { return status; }
    public void setStatus(BookStatus status) { this.status = status; }
}
