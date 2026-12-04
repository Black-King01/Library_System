package com.course.library.service;

import com.course.library.dao.*;
import com.course.library.dto.*;
import com.course.library.entity.Role;
import com.course.library.util.*;
import java.sql.*;
import java.time.*;
import java.util.*;

/** 注册及读者管理事务边界；不允许此入口修改管理员、角色或口令。 */
public final class ReaderAccountService {
    private final JdbcUtil jdbc;
    private final ReaderAccountDao dao=new ReaderAccountDao();
    private final JdbcAuthDao accounts=new JdbcAuthDao();
    private final PasswordUtil passwords=new BCryptPasswordUtil();
    public ReaderAccountService(JdbcUtil jdbc){this.jdbc=Objects.requireNonNull(jdbc);}
    /** 账号与PENDING档案原子创建；重复用户名由唯一索引兜底，包含并发注册。 */
    public long register(String username,String password,String name){
        String user=username==null?"":username.strip(), fullName=name==null?"":name.strip();
        if(!AccountValidation.registrationErrors(user,password,fullName).isEmpty())throw new BusinessException(400,"注册信息不合法");
        String hash=passwords.hash(password);
        return transaction(c->{
            LocalDateTime now=LocalDateTime.now(ZoneId.of("Asia/Shanghai"));
            long id=dao.insertUser(c,user,hash,now);dao.insertReader(c,id,fullName,now);return id;
        },"register");
    }
    public PageResult<ReaderAccountView> list(SessionPrincipal actor,PageQuery page,String status,String deleted,String keyword){
        if(status!=null&&!status.isEmpty()&&!Set.of("PENDING","APPROVED","REJECTED").contains(status))throw new BusinessException(400,"审核筛选不合法");
        if(!Set.of("true","false","all").contains(deleted))throw new BusinessException(400,"删除状态不合法");
        if(keyword!=null&&AccountValidation.length(keyword)>100)throw new BusinessException(400,"检索内容不能超过100个字符");
        try(Connection c=jdbc.openConnection()){
            c.setReadOnly(true);c.setAutoCommit(false);
            try{requireAdmin(c,actor);var result=dao.list(c,page,status,deleted,keyword);c.commit();return result;}
            catch(RuntimeException|SQLException ex){c.rollback();throw ex;}
        }catch(SQLException ex){throw databaseError(ex);}
    }
    public ReaderAccountView find(SessionPrincipal actor,long userId){
        try(Connection c=jdbc.openConnection()){c.setReadOnly(true);requireAdmin(c,actor);return dao.find(c,userId,false,false).orElseThrow(()->new BusinessException(404,"读者账号不存在"));}
        catch(SQLException ex){throw databaseError(ex);}
    }
    /** 本人摘要仅使用服务端principal，不能指定其他用户ID。 */
    public ReaderAccountView own(SessionPrincipal actor){
        if(actor==null||actor.getRole()!=Role.READER)throw new BusinessException(403,"无权限");
        try(Connection c=jdbc.openConnection()){
            c.setReadOnly(true);
            var current=accounts.findActivePrincipal(c,actor.getUserId());
            if(current.isEmpty()||current.get().getRole()!=Role.READER)throw new BusinessException(403,"账号已失效");
            return dao.find(c,actor.getUserId(),false,false).orElseThrow(()->new BusinessException(404,"读者档案不存在"));
        }catch(SQLException ex){throw databaseError(ex);}
    }
    public void review(SessionPrincipal actor,long readerId,String status,String note){
        String reason=note==null?"":note.strip();String error=AccountValidation.reviewError(status,reason,false);
        if(error!=null)throw new BusinessException(400,error);
        transaction(c->{
            var initial=dao.find(c,readerId,true,false).orElseThrow(()->new BusinessException(404,"读者档案不存在"));
            var target=lockTarget(c,actor,initial.getUserId());
            if(target.isDeleted())throw new BusinessException(404,"读者档案已删除");
            dao.updateReview(c,target.getReaderId(),status,reason);return target.getUserId();
        },"review");
    }
    public void updateStatus(SessionPrincipal actor,long userId,boolean enabled,boolean readerEnabled,boolean deleted,String status,String note){
        String reason=note==null?"":note.strip();String error=AccountValidation.reviewError(status,reason,true);
        if(error!=null)throw new BusinessException(400,error);
        transaction(c->{var target=lockTarget(c,actor,userId);dao.updateStatus(c,target,enabled,readerEnabled,deleted,status,reason);return userId;},"status");
    }
    public void setEnabled(SessionPrincipal actor,long userId,boolean enabled){
        transaction(c->{var target=lockTarget(c,actor,userId);if(target.isDeleted())throw new BusinessException(409,"请先通过状态管理恢复已删除账号");
            dao.updateStatus(c,target,enabled,target.isReaderEnabled(),false,target.getApprovalStatus(),target.getApprovalNote());return userId;},"enabled");
    }
    public void delete(SessionPrincipal actor,long userId){
        transaction(c->{var target=lockTarget(c,actor,userId);dao.updateStatus(c,target,false,false,true,target.getApprovalStatus(),target.getApprovalNote());return userId;},"delete");
    }
    public void deleteByReader(SessionPrincipal actor,long readerId){
        transaction(c->{var initial=dao.find(c,readerId,true,false).orElseThrow(()->new BusinessException(404,"读者档案不存在"));
            var target=lockTarget(c,actor,initial.getUserId());dao.updateStatus(c,target,false,false,true,target.getApprovalStatus(),target.getApprovalNote());return target.getUserId();},"delete");
    }
    private void requireAdmin(Connection c,SessionPrincipal actor)throws SQLException{
        if(actor==null||actor.getRole()!=Role.ADMIN)throw new BusinessException(403,"仅管理员可操作");
        var current=accounts.findActivePrincipal(c,actor.getUserId());
        if(current.isEmpty()||current.get().getRole()!=Role.ADMIN)throw new BusinessException(403,"管理员账号已失效");
    }
    private ReaderAccountView lockTarget(Connection c,SessionPrincipal actor,long userId)throws SQLException{
        if(actor==null||actor.getRole()!=Role.ADMIN)throw new BusinessException(403,"仅管理员可操作");
        var users=dao.lockUsers(c,actor.getUserId(),userId);var admin=users.get(actor.getUserId());
        if(admin==null||!"ADMIN".equals(admin.role())||!admin.enabled()||admin.deleted())throw new BusinessException(403,"管理员账号已失效");
        var target=users.get(userId);
        if(target==null)throw new BusinessException(404,"读者账号不存在");
        if(!"READER".equals(target.role()))throw new BusinessException(403,"此入口只能管理读者账号");
        return dao.find(c,userId,false,true).orElseThrow(()->new BusinessException(404,"读者档案不存在"));
    }
    @FunctionalInterface private interface Work<T>{T run(Connection c)throws SQLException;}
    private <T>T transaction(Work<T> work,String action){
        try(Connection c=jdbc.openConnection()){
            c.setAutoCommit(false);
            T result;
            try{result=work.run(c);c.commit();}
            catch(SQLException|RuntimeException ex){try{c.rollback();}catch(SQLException ignored){}throw ex;}
            org.slf4j.LoggerFactory.getLogger(ReaderAccountService.class).info("Reader account action committed; action={}, userId={}",action,result);
            return result;
        }catch(SQLException ex){throw databaseError(ex);}
    }
    private BusinessException databaseError(SQLException ex){
        if(ex.getErrorCode()==1062)return new BusinessException(409,"用户名已被使用");
        if(ex.getErrorCode()==1213||ex.getErrorCode()==1205)return new BusinessException(409,"操作冲突，请重试");
        org.slf4j.LoggerFactory.getLogger(ReaderAccountService.class).error("Account database failure; SQLState={}, errorCode={}",ex.getSQLState(),ex.getErrorCode());
        return new BusinessException(500,"服务暂时不可用，请稍后核对操作结果");
    }
}
