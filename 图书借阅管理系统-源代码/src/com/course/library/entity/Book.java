package com.course.library.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import com.course.library.entity.*;
/** 对应book表；只用于持久化，不直接作为JSON响应。 */
public class Book {
    /** 图书ID */
    private Long id;
    /** 支持ISBN-10/13规范值 */
    private String isbn;
    /** 书名 */
    private String title;
    /** 作者 */
    private String author;
    /** 出版社 */
    private String publisher;
    /** 分类 */
    private Long categoryId;
    /** 0—10000 */
    private int totalStock = 0;
    /** 由服务端维护，不能直接提交覆盖 */
    private int availableStock = 0;
    /** 随机文件名，无服务器绝对路径 */
    private String coverName;
    /** ON_SHELF/OFF_SHELF，提交上架须分类有效 */
    private BookStatus status = BookStatus.OFF_SHELF;
    /** 删除时同时下架 */
    private boolean deleted = false;
    /** 创建时间 */
    private LocalDateTime createdAt;
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getIsbn() { return isbn; }
    public void setIsbn(String isbn) { this.isbn = isbn; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }
    public String getPublisher() { return publisher; }
    public void setPublisher(String publisher) { this.publisher = publisher; }
    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
    public int getTotalStock() { return totalStock; }
    public void setTotalStock(int totalStock) { this.totalStock = totalStock; }
    public int getAvailableStock() { return availableStock; }
    public void setAvailableStock(int availableStock) { this.availableStock = availableStock; }
    public String getCoverName() { return coverName; }
    public void setCoverName(String coverName) { this.coverName = coverName; }
    public BookStatus getStatus() { return status; }
    public void setStatus(BookStatus status) { this.status = status; }
    public boolean isDeleted() { return deleted; }
    public void setDeleted(boolean deleted) { this.deleted = deleted; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
