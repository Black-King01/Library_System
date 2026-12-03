package com.course.library.dto;

import java.util.List;
/** 管理统计DTO；计数来自同一只读事务快照。 */
public final class StatsView {
    private final long currentBorrowed, overdueCount, totalBorrowCount;
    private final List<TopBook> topBooks;
    public StatsView(long currentBorrowed, long overdueCount, long totalBorrowCount, List<TopBook> topBooks) {
        if (currentBorrowed < 0 || overdueCount < 0 || overdueCount > currentBorrowed || totalBorrowCount < currentBorrowed
                || topBooks == null || topBooks.size() > 5) throw new IllegalArgumentException("Invalid statistics");
        this.currentBorrowed = currentBorrowed; this.overdueCount = overdueCount;
        this.totalBorrowCount = totalBorrowCount; this.topBooks = List.copyOf(topBooks);
    }
    public long getCurrentBorrowed() { return currentBorrowed; }
    public long getOverdueCount() { return overdueCount; }
    public long getTotalBorrowCount() { return totalBorrowCount; }
    public List<TopBook> getTopBooks() { return topBooks; }
    public static final class TopBook {
        private final long bookId, borrowCount;
        private final String title;
        public TopBook(long bookId, String title, long borrowCount) {
            this.bookId = bookId; this.title = java.util.Objects.requireNonNull(title); this.borrowCount = borrowCount;
        }
        public long getBookId() { return bookId; }
        public String getTitle() { return title; }
        public long getBorrowCount() { return borrowCount; }
    }
}
