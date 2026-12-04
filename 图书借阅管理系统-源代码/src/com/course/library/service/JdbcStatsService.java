package com.course.library.service;

import com.course.library.dao.*;
import com.course.library.dto.*;
import com.course.library.entity.Role;
import com.course.library.util.JdbcUtil;
import java.sql.*;
import java.time.*;
import java.util.Objects;

/** 统计只读事务：三个计数和排行共用一个REPEATABLE READ快照，不锁业务行。 */
public final class JdbcStatsService implements StatsService {
    private static final ZoneId ZONE=ZoneId.of("Asia/Shanghai");
    private final JdbcUtil jdbc;
    private final Clock clock;
    private final JdbcBookDao books=new JdbcBookDao();
    private final JdbcAuthDao accounts=new JdbcAuthDao();
    public JdbcStatsService(JdbcUtil jdbc){this(jdbc,Clock.system(ZONE));}
    /** Clock注入仅用于固定日期边界验证；实际统计始终转换为上海日期。 */
    public JdbcStatsService(JdbcUtil jdbc,Clock clock){this.jdbc=Objects.requireNonNull(jdbc);this.clock=Objects.requireNonNull(clock).withZone(ZONE);}
    @Override public StatsView summary(SessionPrincipal actor) {
        if(actor==null||actor.getRole()!=Role.ADMIN)throw new BusinessException(403,"仅管理员可查看统计");
        try(Connection c=jdbc.openConnection()) {
            c.setReadOnly(true);c.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);c.setAutoCommit(false);
            try {
                var current=accounts.findActivePrincipal(c,actor.getUserId());
                if(current.isEmpty()||current.get().getRole()!=Role.ADMIN)throw new BusinessException(403,"管理员账号已失效");
                var counts=books.borrowCounts(c,LocalDate.now(clock));var top=books.topBorrowed(c);
                StatsView result=new StatsView(counts.currentBorrowed(),counts.overdueCount(),counts.totalBorrowCount(),top);c.commit();return result;
            }catch(SQLException|RuntimeException ex){try{c.rollback();}catch(SQLException ignored){}throw ex;}
        }catch(SQLException ex) {
            org.slf4j.LoggerFactory.getLogger(JdbcStatsService.class).error("Statistics query failed; SQLState={}, errorCode={}",ex.getSQLState(),ex.getErrorCode());
            throw new BusinessException(500,"统计暂时不可用，请稍后重试");
        }
    }
}
