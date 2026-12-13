package com.course.library.service;

import com.course.library.dao.*;
import com.course.library.dto.*;
import com.course.library.entity.*;
import com.course.library.util.*;
import java.sql.*;
import java.time.*;
import java.util.*;

/** 图书权限与事务边界；不实现借还或封面写入。 */
public final class JdbcBookService implements BookService {
    private final JdbcUtil jdbc;
    private final JdbcBookDao dao=new JdbcBookDao();
    private final JdbcAuthDao accounts=new JdbcAuthDao();
    public JdbcBookService(JdbcUtil jdbc){this.jdbc=Objects.requireNonNull(jdbc);}
    @Override public long save(SessionPrincipal actor,Book input) {
        return transaction(c->{
            require(c,actor,true,true);
            var parsed=BookValidation.validate(input);
            if(!parsed.errors().isEmpty())throw new BusinessException(400,String.join("；",parsed.errors().values()));
            Book book=parsed.book();
            if(!dao.activeCategory(c,book.getCategoryId()))throw new BusinessException(400,"请选择存在且启用的分类");
            if(book.getId()==null) {
                book.setAvailableStock(book.getTotalStock());book.setCreatedAt(LocalDateTime.now(ZoneId.of("Asia/Shanghai")));return dao.insert(c,book);
            }
            Book old=existing(c,book.getId(),true);
            int borrowed=old.getTotalStock()-old.getAvailableStock();
            if(borrowed<0||old.getAvailableStock()<0)throw new BusinessException(409,"库存数据异常，请先核对库存");
            if(book.getTotalStock()<borrowed)throw new BusinessException(409,"总库存不能小于当前借出数量（"+borrowed+"）");
            book.setAvailableStock(book.getTotalStock()-borrowed);
            if(dao.update(c,book)!=1)throw new SQLException("Book update failed");return book.getId();
        },"save");
    }
    @Override public void changeStatus(SessionPrincipal actor,long id,BookStatus status) {
        transaction(c->{
            require(c,actor,true,true);if(status==null)throw new BusinessException(400,"图书状态不合法");
            Book before=existing(c,id,false);
            // 与保存一致：先分类再图书。锁定后复核分类，拒绝并发编辑造成的旧分类判断。
            if(status==BookStatus.ON_SHELF&&!dao.activeCategory(c,before.getCategoryId()))throw new BusinessException(409,"分类已停用或删除，不能上架");
            Book current=existing(c,id,true);
            if(!Objects.equals(before.getCategoryId(),current.getCategoryId()))throw new BusinessException(409,"图书已更新，请刷新后重试");
            dao.status(c,id,status,false);return id;
        },"status");
    }
    @Override public void delete(SessionPrincipal actor,long id) {
        transaction(c->{
            require(c,actor,true,true);existing(c,id,true);int references=dao.references(c,id);
            if(references<0)throw new BusinessException(409,"该图书存在未归还借阅，不能删除，可先下架");
            if(references==0)dao.delete(c,id);else dao.status(c,id,BookStatus.OFF_SHELF,true);return id;
        },"delete");
    }
    @Override public void updateCover(SessionPrincipal actor,long id,String coverName) {
        if(coverName==null||!coverName.matches("[a-f0-9]{32}\\.(jpg|png)"))
            throw new BusinessException(400,"封面名称不合法");
        transaction(c->{
            require(c,actor,true,true);existing(c,id,true);
            if(dao.updateCover(c,id,coverName)!=1)throw new SQLException("Cover update failed");
            return id;
        },"cover");
    }
    @Override public void removeCover(SessionPrincipal actor,long id) {
        transaction(c->{
            require(c,actor,true,true);existing(c,id,true);
            // 只清空 cover_name；磁盘文件按约定保留，不在此事务内删除。
            if(dao.updateCover(c,id,null)!=1)throw new SQLException("Cover clear failed");
            return id;
        },"cover-remove");
    }
    @Override public PageResult<BookView> search(SessionPrincipal actor,BookQuery input) {
        return read(c->{
            require(c,actor,false,false);
            if(input==null||input.getPage()==null)throw new BusinessException(400,"分页参数不合法");
            BookQuery query=new BookQuery();query.setPage(input.getPage());query.setCategoryId(input.getCategoryId());query.setStatus(input.getStatus());
            String keyword=input.getKeyword()==null?"":input.getKeyword().strip();
            if(keyword.codePointCount(0,keyword.length())>100)throw new BusinessException(400,"关键词不能超过100个字符");
            if(query.getCategoryId()!=null&&query.getCategoryId()<1)throw new BusinessException(400,"分类编号不合法");
            query.setKeyword(keyword);query.setOnShelfOnly(input.isOnShelfOnly()||actor.getRole()==Role.READER);return dao.search(c,query);
        });
    }
    /** 普通目录对ADMIN也限制上架；管理列表/API的ADMIN不使用此限制。 */
    public BookView find(SessionPrincipal actor,long id,boolean catalogOnly) {
        return read(c->{require(c,actor,false,false);BookView book=dao.findView(c,id).orElseThrow(()->new BusinessException(404,"图书不存在"));
            if((catalogOnly||actor.getRole()==Role.READER)&&book.getStatus()!=BookStatus.ON_SHELF)throw new BusinessException(404,"图书不存在");return book;});
    }
    public List<BookCategory> categories(SessionPrincipal actor,boolean enabledOnly) {return read(c->{require(c,actor,false,false);return dao.categories(c,enabledOnly);});}
    private Book existing(Connection c,long id,boolean lock)throws SQLException {
        if(id<1)throw new BusinessException(400,"图书编号不合法");
        return dao.findById(c,id,lock).filter(b->!b.isDeleted()).orElseThrow(()->new BusinessException(404,"图书不存在"));
    }
    private void require(Connection c,SessionPrincipal actor,boolean admin,boolean lock)throws SQLException {
        if(actor==null||(admin&&actor.getRole()!=Role.ADMIN))throw new BusinessException(403,"无权操作图书");
        var current=accounts.findActivePrincipal(c,actor.getUserId(),lock);
        if(current.isEmpty()||current.get().getRole()!=actor.getRole())throw new BusinessException(403,"账号已失效，请重新登录");
    }
    @FunctionalInterface private interface Work<T>{T run(Connection c)throws SQLException;}
    private <T>T read(Work<T> work) {
        try(Connection c=jdbc.openConnection()){c.setReadOnly(true);c.setAutoCommit(false);
            try{T value=work.run(c);c.commit();return value;}catch(SQLException|RuntimeException ex){rollback(c);throw ex;}}
        catch(SQLException ex){throw databaseError(ex);}
    }
    private <T>T transaction(Work<T> work,String action) {
        try(Connection c=jdbc.openConnection()){c.setAutoCommit(false);T result;
            try{result=work.run(c);c.commit();}catch(SQLException|RuntimeException ex){rollback(c);throw ex;}
            org.slf4j.LoggerFactory.getLogger(JdbcBookService.class).info("Book action committed; action={}, bookId={}",action,result);return result;
        }catch(SQLException ex){throw databaseError(ex);}
    }
    private void rollback(Connection c){try{c.rollback();}catch(SQLException ignored){}}
    private BusinessException databaseError(SQLException ex) {
        if(ex.getErrorCode()==1062)return new BusinessException(409,"ISBN 已存在");
        if(ex.getErrorCode()==1213||ex.getErrorCode()==1205)return new BusinessException(409,"操作冲突，请重试");
        if(ex.getErrorCode()==1451||ex.getErrorCode()==1452)return new BusinessException(409,"关联数据已变化，请刷新后重试");
        org.slf4j.LoggerFactory.getLogger(JdbcBookService.class).error("Book database failure; SQLState={}, errorCode={}",ex.getSQLState(),ex.getErrorCode());
        return new BusinessException(500,"服务暂时不可用，请稍后核对操作结果");
    }
}
