package com.course.library.dao;

import com.course.library.entity.BorrowRule;
import java.sql.*;
import java.util.Optional;

/** 读取唯一借阅规则行；调用方拥有事务连接。 */
public final class JdbcBorrowRuleDao {
    public Optional<BorrowRule> findCurrent(Connection c,boolean lock)throws SQLException {
        String sql="SELECT id,max_borrow,borrow_days,renew_days,max_renew_count,block_borrow_when_overdue,allow_renew_when_overdue,fine_enabled,daily_fine,version,updated_by,updated_at FROM borrow_rule WHERE id=1"+(lock?" FOR UPDATE":" LOCK IN SHARE MODE");
        try(PreparedStatement s=c.prepareStatement(sql);ResultSet r=s.executeQuery()) {
            if(!r.next())return Optional.empty();BorrowRule rule=new BorrowRule();rule.setId(r.getInt("id"));rule.setMaxBorrow(r.getInt("max_borrow"));rule.setBorrowDays(r.getInt("borrow_days"));rule.setRenewDays(r.getInt("renew_days"));rule.setMaxRenewCount(r.getInt("max_renew_count"));
            rule.setBlockBorrowWhenOverdue(r.getBoolean("block_borrow_when_overdue"));rule.setAllowRenewWhenOverdue(r.getBoolean("allow_renew_when_overdue"));rule.setFineEnabled(r.getBoolean("fine_enabled"));rule.setDailyFine(r.getBigDecimal("daily_fine"));rule.setVersion(r.getInt("version"));
            long updatedBy=r.getLong("updated_by");if(!r.wasNull())rule.setUpdatedBy(updatedBy);Timestamp updatedAt=r.getTimestamp("updated_at");if(updatedAt!=null)rule.setUpdatedAt(updatedAt.toLocalDateTime());return Optional.of(rule);
        }
    }
}
