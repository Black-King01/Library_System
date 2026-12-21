package com.course.library.entity;


/** 借阅状态；RETURNING 表示读者已申请归还、等待管理员确认；逾期为派生值。 */
public enum BorrowState { BORROWING, RETURNING, RETURNED }
