package com.course.library.service;

import com.course.library.dao.*;
import com.course.library.dto.SessionPrincipal;
import com.course.library.entity.*;
import com.course.library.util.*;
import java.sql.*;
import java.time.*;
import java.util.*;

/** 管理员全局借阅规则读取与版本化更新事务。 */
public final class JdbcRuleService implements RuleService {
    private static final ZoneId BUSINESS_ZONE=ZoneId.of("Asia/Shanghai");
    private final JdbcUtil jdbc;
    private final RuleDao rules=new JdbcRuleDao();
    private final JdbcAuthDao accounts=new JdbcAuthDao();
    public JdbcRuleService(JdbcUtil jdbc){this.jdbc=Objects.requireNonNull(jdbc);}

    @Override public BorrowRule findCurrent(SessionPrincipal actor) {
        return read(c->{requireAdmin(c,actor,false);return rules.findCurrent(c,false).orElseThrow(()->new BusinessException(500,"借阅规则未初始化，请联系系统管理员"));});
    }
    @Override public int save(SessionPrincipal actor,BorrowRule input,int expectedVersion) {
        Map<String,String> errors=RuleValidation.validate(input);
        if(!errors.isEmpty()||expectedVersion<0||input==null||input.getVersion()!=expectedVersion)
            throw new BusinessException(400,"规则参数不合法，请检查字段范围和版本号");
        if(expectedVersion==Integer.MAX_VALUE)throw new BusinessException(409,"规则版本已达到最大值，无法继续更新");
        return update(actor,input,expectedVersion,"save");
    }
    @Override public int reset(SessionPrincipal actor,int expectedVersion) {
        if(expectedVersion<0)throw new BusinessException(400,"规则版本不合法，请刷新页面");
        if(expectedVersion==Integer.MAX_VALUE)throw new BusinessException(409,"规则版本已达到最大值，无法继续更新");
        BorrowRule defaults=new BorrowRule();return update(actor,defaults,expectedVersion,"reset");
    }

    private int update(SessionPrincipal actor,BorrowRule values,int expectedVersion,String action) {
        return transaction(c->{
            requireAdmin(c,actor,true);
            BorrowRule current=rules.findCurrent(c,false).orElseThrow(()->new BusinessException(500,"借阅规则未初始化，请联系系统管理员"));
            if(current.getVersion()!=expectedVersion)throw new BusinessException(409,"规则已被其他管理员修改，请核对最新规则后再提交");
            values.setId(1);values.setVersion(expectedVersion);values.setUpdatedBy(actor.getUserId());values.setUpdatedAt(LocalDateTime.now(Clock.systemUTC().withZone(BUSINESS_ZONE)));
            int updated=rules.updateIfVersionMatches(c,values,expectedVersion);
            if(updated!=1) {
                BorrowRule latest=rules.findById(c,1,true).orElseThrow(()->new BusinessException(500,"借阅规则未初始化，请联系系统管理员"));
                if(latest.getVersion()!=expectedVersion)throw new BusinessException(409,"规则已被其他管理员修改，请核对最新规则后再提交");
                throw new SQLException("Rule version update affected no rows without a version change");
            }
            return expectedVersion+1;
        },action);
    }

    private void requireAdmin(Connection c,SessionPrincipal actor,boolean lock)throws SQLException {
        if(actor==null||actor.getRole()!=Role.ADMIN)throw new BusinessException(403,"仅管理员可管理借阅规则");
        if(accounts.findActivePrincipal(c,actor.getUserId(),lock).filter(p->p.getRole()==Role.ADMIN).isEmpty())throw new BusinessException(403,"管理员账号已失效");
    }
    @FunctionalInterface private interface Work<T>{T run(Connection c)throws SQLException;}
    private <T>T read(Work<T> work) {
        try(Connection c=jdbc.openConnection()){c.setReadOnly(true);c.setAutoCommit(false);try{T result=work.run(c);c.commit();return result;}catch(SQLException|RuntimeException ex){rollback(c);throw ex;}}
        catch(SQLException ex){throw databaseError(ex);}
    }
    private <T>T transaction(Work<T> work,String action) {
        try(Connection c=jdbc.openConnection()){c.setAutoCommit(false);T result;try{result=work.run(c);c.commit();}
            catch(SQLException|RuntimeException ex){rollback(c);throw ex;}
            org.slf4j.LoggerFactory.getLogger(JdbcRuleService.class).info("Borrow rule action committed; action={}, version={}",action,result);return result;}
        catch(SQLException ex){throw databaseError(ex);}
    }
    private void rollback(Connection c){try{c.rollback();}catch(SQLException ignored){}}
    private BusinessException databaseError(SQLException ex) {
        if(ex.getErrorCode()==1213||ex.getErrorCode()==1205)return new BusinessException(409,"操作冲突，请刷新后重试");
        org.slf4j.LoggerFactory.getLogger(JdbcRuleService.class).error("Borrow rule database failure; SQLState={}, errorCode={}",ex.getSQLState(),ex.getErrorCode());
        return new BusinessException(500,"服务暂时不可用，请稍后核对规则");
    }
}
