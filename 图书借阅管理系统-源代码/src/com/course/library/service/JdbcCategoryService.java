package com.course.library.service;

import com.course.library.dao.*;
import com.course.library.dto.*;
import com.course.library.entity.*;
import com.course.library.util.*;
import java.sql.*;
import java.time.*;
import java.util.*;

/** 分类权限和事务边界；不会级联停用/删除图书或改写借阅历史。 */
public final class JdbcCategoryService implements CategoryService {
    private final JdbcUtil jdbc;
    private final JdbcCategoryDao dao=new JdbcCategoryDao();
    private final JdbcAuthDao accounts=new JdbcAuthDao();
    public JdbcCategoryService(JdbcUtil jdbc){this.jdbc=Objects.requireNonNull(jdbc);}
    @Override public long save(SessionPrincipal actor,BookCategory input) {
        return transaction(c->{
            requireAdmin(c,actor,true);var parsed=CategoryValidation.validate(input);
            if(!parsed.errors().isEmpty())throw new BusinessException(400,String.join("；",parsed.errors().values()));
            BookCategory category=parsed.category();
            if(category.getId()==null){category.setCreatedAt(LocalDateTime.now(ZoneId.of("Asia/Shanghai")));return dao.insert(c,category);}
            existing(c,category.getId(),true);
            if(!category.isEnabled()&&dao.hasReferences(c,category.getId(),true))throw new BusinessException(409,"分类下存在上架图书，请先下架或调整图书分类后再停用");
            if(dao.update(c,category)!=1)throw new SQLException("Category update failed");return category.getId();
        },"save");
    }
    @Override public void delete(SessionPrincipal actor,long id) {
        transaction(c->{
            requireAdmin(c,actor,true);existing(c,id,true);
            if(dao.hasReferences(c,id,false))throw new BusinessException(409,"分类已被图书引用，不能删除；无上架图书时可改为停用");
            dao.delete(c,id);return id;
        },"delete");
    }
    public PageResult<BookCategory> list(SessionPrincipal actor,PageQuery page) {
        return read(c->{requireAdmin(c,actor,false);if(page==null)throw new BusinessException(400,"分页参数不合法");return dao.list(c,page);});
    }
    public BookCategory find(SessionPrincipal actor,long id) {return read(c->{requireAdmin(c,actor,false);return existing(c,id,false);});}
    private BookCategory existing(Connection c,long id,boolean lock)throws SQLException {
        if(id<1)throw new BusinessException(400,"分类编号不合法");return dao.findById(c,id,lock).filter(category->!category.isDeleted()).orElseThrow(()->new BusinessException(404,"分类不存在"));
    }
    private void requireAdmin(Connection c,SessionPrincipal actor,boolean lock)throws SQLException {
        if(actor==null||actor.getRole()!=Role.ADMIN)throw new BusinessException(403,"仅管理员可管理分类");
        var current=accounts.findActivePrincipal(c,actor.getUserId(),lock);
        if(current.isEmpty()||current.get().getRole()!=Role.ADMIN)throw new BusinessException(403,"管理员账号已失效");
    }
    @FunctionalInterface private interface Work<T>{T run(Connection c)throws SQLException;}
    private <T>T read(Work<T> work) {
        try(Connection c=jdbc.openConnection()){c.setReadOnly(true);c.setAutoCommit(false);
            try{T result=work.run(c);c.commit();return result;}catch(SQLException|RuntimeException ex){rollback(c);throw ex;}}
        catch(SQLException ex){throw databaseError(ex);}
    }
    private <T>T transaction(Work<T> work,String action) {
        try(Connection c=jdbc.openConnection()){c.setAutoCommit(false);T result;
            try{result=work.run(c);c.commit();}catch(SQLException|RuntimeException ex){rollback(c);throw ex;}
            org.slf4j.LoggerFactory.getLogger(JdbcCategoryService.class).info("Category action committed; action={}, categoryId={}",action,result);return result;
        }catch(SQLException ex){throw databaseError(ex);}
    }
    private void rollback(Connection c){try{c.rollback();}catch(SQLException ignored){}}
    private BusinessException databaseError(SQLException ex) {
        if(ex.getErrorCode()==1062)return new BusinessException(409,"分类名称已存在");
        if(ex.getErrorCode()==1213||ex.getErrorCode()==1205)return new BusinessException(409,"操作冲突，请重试");
        if(ex.getErrorCode()==1451||ex.getErrorCode()==1452)return new BusinessException(409,"分类仍被图书引用，不能删除");
        org.slf4j.LoggerFactory.getLogger(JdbcCategoryService.class).error("Category database failure; SQLState={}, errorCode={}",ex.getSQLState(),ex.getErrorCode());return new BusinessException(500,"服务暂时不可用，请稍后核对操作结果");
    }
}
