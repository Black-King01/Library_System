package com.course.library.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import com.course.library.entity.*;
/** 图书JSON与页面DTO，无账号及敏感字段。 */
public class BookView {
    /** 图书展示字段 */
    private long id;
    /** 图书展示字段 */
    private String isbn;
    /** 图书展示字段 */
    private String title;
    /** 图书展示字段 */
    private String author;
    /** 图书展示字段 */
    private String publisher;
    /** 图书展示字段 */
    private long categoryId;
    /** 图书展示字段 */
    private String categoryName;
    /** 图书展示字段 */
    private int availableStock;
    /** 图书展示字段 */
    private int totalStock;
    /** 图书展示字段 */
    private BookStatus status;
    /** 图书展示字段 */
    private String coverUrl;
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getIsbn() { return isbn; }
    public void setIsbn(String isbn) { this.isbn = isbn; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }
    public String getPublisher() { return publisher; }
    public void setPublisher(String publisher) { this.publisher = publisher; }
    public long getCategoryId() { return categoryId; }
    public void setCategoryId(long categoryId) { this.categoryId = categoryId; }
    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
    public int getAvailableStock() { return availableStock; }
    public void setAvailableStock(int availableStock) { this.availableStock = availableStock; }
    public int getTotalStock() { return totalStock; }
    public void setTotalStock(int totalStock) { this.totalStock = totalStock; }
    public BookStatus getStatus() { return status; }
    public void setStatus(BookStatus status) { this.status = status; }
    public String getCoverUrl() { return coverUrl; }
    public void setCoverUrl(String coverUrl) { this.coverUrl = coverUrl; }
}
