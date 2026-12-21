package com.course.library.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/** 不访问数据库或隐式读取系统日期的纯业务规则计算。 */
public final class BorrowPolicy {
    private BorrowPolicy() { }
    public static long overdueDays(LocalDate dueDate, LocalDate endDate) {
        return Math.max(0, ChronoUnit.DAYS.between(Objects.requireNonNull(dueDate), Objects.requireNonNull(endDate)));
    }
    /** 单笔罚金估算封顶，避免历史误填日费率导致的夸张金额。 */
    public static final BigDecimal FINE_CAP = new BigDecimal("20.00");
    /** 日罚金费率上限（元/天），前后端同步收紧。 */
    public static final BigDecimal FINE_RATE_MAX = new BigDecimal("5.00");
    public static BigDecimal estimatedFine(boolean enabled, BigDecimal dailyRate, long days) {
        if (dailyRate == null || dailyRate.signum() < 0 || dailyRate.compareTo(FINE_RATE_MAX) > 0
                || days < 0) throw new IllegalArgumentException("Invalid fine parameters");
        if (!enabled) return new BigDecimal("0.00");
        BigDecimal fine = dailyRate.multiply(BigDecimal.valueOf(days));
        if (fine.compareTo(FINE_CAP) > 0) fine = FINE_CAP;
        return fine.setScale(2, RoundingMode.UNNECESSARY);
    }
    public static int effectiveQuota(Integer override, int global) {
        if (global < 1 || global > 50 || (override != null && (override < 1 || override > 50)))
            throw new IllegalArgumentException("Invalid quota");
        return override == null ? global : override;
    }
}
