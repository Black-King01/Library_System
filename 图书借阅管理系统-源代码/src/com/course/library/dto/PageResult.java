package com.course.library.dto;

import java.util.List;
/** 分页响应：空结果页数为0，越末页不改变真实total。 */
public final class PageResult<T> {
    private final int page, pageSize, totalPages;
    private final long total;
    private final List<T> items;
    public PageResult(PageQuery query, long total, List<T> items) {
        if (query == null || total < 0 || items == null || items.size() > query.getPageSize())
            throw new IllegalArgumentException("Invalid page result");
        this.page = query.getPage(); this.pageSize = query.getPageSize(); this.total = total;
        this.totalPages = Math.toIntExact(total / pageSize + (total % pageSize == 0 ? 0 : 1));
        this.items = List.copyOf(items);
    }
    public int getPage() { return page; }
    public int getPageSize() { return pageSize; }
    public int getTotalPages() { return totalPages; }
    public long getTotal() { return total; }
    public List<T> getItems() { return items; }
}
