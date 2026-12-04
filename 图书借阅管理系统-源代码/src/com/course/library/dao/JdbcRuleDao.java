package com.course.library.dao;

import com.course.library.entity.BorrowRule;
import java.sql.*;
import java.util.Optional;

/** 全局借阅规则唯一行的参数化读写。 */
public final class JdbcRuleDao implements RuleDao {
    private static final String COLUMNS="id,max_borrow,borrow_days,renew_days,max_renew_count,block_borrow_when_overdue,allow_renew_when_overdue,fine_enabled,daily_fine,version,updated_by,updated_at";

    @Override public Optional<BorrowRule> findById(Connection c,long id,boolean forUpdate)throws SQLException {
        String sql="SELECT "+COLUMNS+" FROM borrow_rule WHERE id=?"+(forUpdate?" FOR UPDATE":"");
        try(PreparedStatement s=c.prepareStatement(sql)){s.setLong(1,id);try(ResultSet r=s.executeQuery()){return r.next()?Optional.of(rule(r)):Optional.empty();}}
    }
    @Override public Optional<BorrowRule> findCurrent(Connection c,boolean sharedLock)throws SQLException {
        String sql="SELECT "+COLUMNS+" FROM borrow_rule WHERE id=1"+(sharedLock?" LOCK IN SHARE MODE":"");
        try(PreparedStatement s=c.prepareStatement(sql);ResultSet r=s.executeQuery()){return r.next()?Optional.of(rule(r)):Optional.empty();}
    }
    @Override public int updateIfVersionMatches(Connection c,BorrowRule rule,int expectedVersion)throws SQLException {
        String sql="UPDATE borrow_rule SET max_borrow=?,borrow_days=?,renew_days=?,max_renew_count=?,block_borrow_when_overdue=?,allow_renew_when_overdue=?,fine_enabled=?,daily_fine=?,version=version+1,updated_by=?,updated_at=? WHERE id=1 AND version=?";
        try(PreparedStatement s=c.prepareStatement(sql)) {
            s.setInt(1,rule.getMaxBorrow());s.setInt(2,rule.getBorrowDays());s.setInt(3,rule.getRenewDays());s.setInt(4,rule.getMaxRenewCount());
            s.setBoolean(5,rule.isBlockBorrowWhenOverdue());s.setBoolean(6,rule.isAllowRenewWhenOverdue());s.setBoolean(7,rule.isFineEnabled());s.setBigDecimal(8,rule.getDailyFine());
            if(rule.getUpdatedBy()==null)s.setNull(9,Types.BIGINT);else s.setLong(9,rule.getUpdatedBy());
            s.setTimestamp(10,Timestamp.valueOf(rule.getUpdatedAt()));s.setInt(11,expectedVersion);return s.executeUpdate();
        }
    }
    private BorrowRule rule(ResultSet r)throws SQLException {
        BorrowRule value=new BorrowRule();value.setId(r.getInt("id"));value.setMaxBorrow(r.getInt("max_borrow"));value.setBorrowDays(r.getInt("borrow_days"));
        value.setRenewDays(r.getInt("renew_days"));value.setMaxRenewCount(r.getInt("max_renew_count"));value.setBlockBorrowWhenOverdue(r.getBoolean("block_borrow_when_overdue"));
        value.setAllowRenewWhenOverdue(r.getBoolean("allow_renew_when_overdue"));value.setFineEnabled(r.getBoolean("fine_enabled"));value.setDailyFine(r.getBigDecimal("daily_fine"));value.setVersion(r.getInt("version"));
        long updatedBy=r.getLong("updated_by");if(!r.wasNull())value.setUpdatedBy(updatedBy);Timestamp updatedAt=r.getTimestamp("updated_at");if(updatedAt!=null)value.setUpdatedAt(updatedAt.toLocalDateTime());return value;
    }
}
