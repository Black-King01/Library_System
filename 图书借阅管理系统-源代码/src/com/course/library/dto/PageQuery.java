package com.course.library.dto;


/** 严格分页参数；使用long计算offset，避免页码乘法溢出。 */
public final class PageQuery {
    private final int page;
    private final int pageSize;
    public PageQuery() { this(1, 10); }
    public PageQuery(int page, int pageSize) {
        if (page < 1 || (pageSize != 5 && pageSize != 10 && pageSize != 20))
            throw new IllegalArgumentException("Invalid page parameters");
        this.page = page; this.pageSize = pageSize;
    }
    public int getPage() { return page; }
    public int getPageSize() { return pageSize; }
    public long getOffset() { return (long) (page - 1) * pageSize; }
}
