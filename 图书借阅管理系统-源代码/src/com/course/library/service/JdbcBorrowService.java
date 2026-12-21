package com.course.library.service;

import com.course.library.dao.*;
import com.course.library.dto.*;
import com.course.library.entity.*;
import com.course.library.util.*;
import java.sql.*;
import java.time.*;
import java.util.*;

/** 借阅权限、固定锁顺序和事务边界。 */
public final class JdbcBorrowService implements BorrowService {
    private static final ZoneId BUSINESS_ZONE=ZoneId.of("Asia/Shanghai");
    private final JdbcUtil jdbc;
    private final Clock clock;
    private final JdbcBorrowDao borrows=new JdbcBorrowDao();
    private final JdbcBorrowRuleDao rules=new JdbcBorrowRuleDao();
    private final JdbcBookDao books=new JdbcBookDao();
    private final ReaderAccountDao readers=new ReaderAccountDao();
    private final JdbcAuthDao accounts=new JdbcAuthDao();

    public JdbcBorrowService(JdbcUtil jdbc){this(jdbc,Clock.systemUTC());}
    public JdbcBorrowService(JdbcUtil jdbc,Clock clock){this.jdbc=Objects.requireNonNull(jdbc);this.clock=Objects.requireNonNull(clock);}

    @Override public long borrow(SessionPrincipal actor,long targetReaderId,long bookId) {
        requireBorrowActor(actor);
        boolean admin=actor.getRole()==Role.ADMIN;
        if(bookId<1||(admin&&targetReaderId<1))throw new BusinessException(400,"读者或图书编号不合法");
        return transaction(c->{
            long resolvedReaderId=admin?targetReaderId:borrows.findReaderIdByUserId(c,actor.getUserId()).orElseThrow(()->new BusinessException(404,"读者档案不存在"));
            long targetUserId=admin?borrows.findReaderUserId(c,resolvedReaderId).orElseThrow(()->new BusinessException(404,"读者不存在")):actor.getUserId();
            Map<Long,ReaderAccountDao.UserState> lockedUsers=readers.lockUsers(c,actor.getUserId(),targetUserId);
            if(admin){requireActiveAdmin(lockedUsers,actor.getUserId());requireActiveTargetUser(lockedUsers,targetUserId);}
            else requireActiveReaderUser(lockedUsers,actor.getUserId());
            BorrowRule rule=rules.findCurrent(c,false).orElseThrow(()->new BusinessException(500,"借阅规则未初始化"));
            JdbcBorrowDao.ReaderState reader=borrows.findReaderState(c,resolvedReaderId,true).orElseThrow(()->new BusinessException(404,"读者不存在"));
            if(reader.userId()!=targetUserId)throw new BusinessException(403,"读者档案与账号不匹配");
            requireBorrowEligible(reader);
            Book book=books.findById(c,bookId,true).filter(b->!b.isDeleted()).orElseThrow(()->new BusinessException(404,"图书不存在"));
            if(book.getStatus()!=BookStatus.ON_SHELF)throw new BusinessException(409,"图书已下架，不能借阅");
            if(book.getAvailableStock()<=0)throw new BusinessException(409,"图书库存不足");
            if(book.getAvailableStock()>book.getTotalStock()||book.getAvailableStock()<0)throw new BusinessException(409,"图书库存数据异常，请先核对库存");
            List<BorrowRecord> current=borrows.findCurrentByReader(c,resolvedReaderId,true);
            int quota=BorrowPolicy.effectiveQuota(reader.maxBorrowOverride(),rule.getMaxBorrow());
            if(current.size()>=quota)throw new BusinessException(409,"已达到当前借阅额度");
            LocalDate today=today();
            for(BorrowRecord record:current) {
                String currentIsbn=borrows.findBookIsbn(c,record.getBookId()).orElse("");
                if(book.getIsbn().equals(currentIsbn))throw new BusinessException(409,"同一ISBN已有未归还记录");
                if(rule.isBlockBorrowWhenOverdue()&&record.getDueDate().isBefore(today))throw new BusinessException(409,"存在逾期借阅，暂不能新借");
            }
            if(borrows.borrowOne(c,bookId)!=1)throw new BusinessException(409,"图书库存已变化，请刷新后重试");
            LocalDateTime now=LocalDateTime.now(clock.withZone(BUSINESS_ZONE));BorrowRecord record=new BorrowRecord();
            record.setBookId(bookId);record.setReaderId(resolvedReaderId);record.setBorrowOperatorId(actor.getUserId());record.setBorrowTime(now);
            record.setDueDate(today.plusDays(rule.getBorrowDays()));record.setRenewDaysSnapshot(rule.getRenewDays());record.setRenewLimitSnapshot(rule.getMaxRenewCount());
            record.setFineEnabledSnapshot(rule.isFineEnabled());record.setFineRateSnapshot(rule.getDailyFine());
            return borrows.insert(c,record);
        },"borrow");
    }

    @Override public void applyReturn(SessionPrincipal actor,long borrowId) {
        requirePositiveId(borrowId,"借阅");if(actor==null||actor.getRole()!=Role.READER)throw new BusinessException(403,"仅读者可申请归还");
        transaction(c->{
            BorrowRecord record=lockForReturn(c,actor,borrowId);
            if(record.getState()!=BorrowState.BORROWING)throw new BusinessException(409,"当前状态不能申请归还，可能已提交归还申请");
            record.setState(BorrowState.RETURNING);
            if(borrows.update(c,record)!=1)throw new BusinessException(409,"借阅记录已变化，请刷新后重试");
            return borrowId;
        },"applyReturn");
    }

    @Override public void cancelReturn(SessionPrincipal actor,long borrowId) {
        requirePositiveId(borrowId,"借阅");if(actor==null||actor.getRole()!=Role.READER)throw new BusinessException(403,"仅读者可取消申请");
        transaction(c->{
            BorrowRecord record=lockForReturn(c,actor,borrowId);
            if(record.getState()!=BorrowState.RETURNING)throw new BusinessException(409,"当前状态不能取消申请");
            record.setState(BorrowState.BORROWING);
            if(borrows.update(c,record)!=1)throw new BusinessException(409,"借阅记录已变化，请刷新后重试");
            return borrowId;
        },"cancelReturn");
    }

    @Override public void confirmReturn(SessionPrincipal actor,long borrowId) {
        requirePositiveId(borrowId,"借阅");if(actor==null||actor.getRole()!=Role.ADMIN)throw new BusinessException(403,"仅管理员可确认归还");
        transaction(c->{
            BorrowRecord record=lockForReturn(c,actor,borrowId);
            if(record.getState()!=BorrowState.BORROWING&&record.getState()!=BorrowState.RETURNING)throw new BusinessException(409,"该借阅记录已归还");
            Book book=books.findById(c,record.getBookId(),true).orElseThrow(()->new BusinessException(404,"图书不存在"));
            if(book.getAvailableStock()<0||book.getAvailableStock()>=book.getTotalStock())throw new BusinessException(409,"图书库存数据异常，无法归还入库");
            record.setState(BorrowState.RETURNED);record.setReturnTime(LocalDateTime.now(clock.withZone(BUSINESS_ZONE)));record.setReturnOperatorId(actor.getUserId());
            if(borrows.update(c,record)!=1||borrows.returnOne(c,book.getId())!=1)throw new BusinessException(409,"归还状态或库存已变化，请刷新后重试");
            return borrowId;
        },"confirmReturn");
    }

    @Override public void rejectReturn(SessionPrincipal actor,long borrowId) {
        requirePositiveId(borrowId,"借阅");if(actor==null||actor.getRole()!=Role.ADMIN)throw new BusinessException(403,"仅管理员可拒绝归还申请");
        transaction(c->{
            BorrowRecord record=lockForReturn(c,actor,borrowId);
            if(record.getState()!=BorrowState.RETURNING)throw new BusinessException(409,"当前状态不能拒绝申请");
            record.setState(BorrowState.BORROWING);
            if(borrows.update(c,record)!=1)throw new BusinessException(409,"借阅记录已变化，请刷新后重试");
            return borrowId;
        },"rejectReturn");
    }

    /** 归还类操作的统一加锁与鉴权：按 sys_user→reader→book→borrow_record 固定顺序加锁，返回已锁定记录。 */
    private BorrowRecord lockForReturn(Connection c,SessionPrincipal actor,long borrowId)throws SQLException {
        requireBorrowActor(actor);BorrowRecord target=borrows.findLockTargets(c,borrowId).orElseThrow(()->new BusinessException(404,"借阅记录不存在"));
        long targetUserId=borrows.findReaderUserId(c,target.getReaderId()).orElseThrow(()->new BusinessException(404,"读者不存在"));
        boolean admin=actor.getRole()==Role.ADMIN;
        if(!admin&&targetUserId!=actor.getUserId())throw new BusinessException(403,"不能操作他人的借阅记录");
        Map<Long,ReaderAccountDao.UserState> lockedUsers=readers.lockUsers(c,actor.getUserId(),targetUserId);
        if(admin)requireActiveAdmin(lockedUsers,actor.getUserId());else requireActiveReaderUser(lockedUsers,actor.getUserId());
        rules.findCurrent(c,false).orElseThrow(()->new BusinessException(500,"借阅规则未初始化"));
        JdbcBorrowDao.ReaderState reader=borrows.findReaderState(c,target.getReaderId(),true).orElseThrow(()->new BusinessException(404,"读者不存在"));
        if(reader.userId()!=targetUserId)throw new BusinessException(409,"读者档案已变化，请刷新后重试");
        books.findById(c,target.getBookId(),true).orElseThrow(()->new BusinessException(404,"图书不存在"));
        return borrows.findById(c,borrowId,true).orElseThrow(()->new BusinessException(404,"借阅记录不存在"));
    }

    @Override public void renew(SessionPrincipal actor,long borrowId) {
        requirePositiveId(borrowId,"借阅");transaction(c->{
            requireBorrowActor(actor);BorrowRecord target=borrows.findLockTargets(c,borrowId).orElseThrow(()->new BusinessException(404,"借阅记录不存在"));
            long targetUserId=borrows.findReaderUserId(c,target.getReaderId()).orElseThrow(()->new BusinessException(404,"读者不存在"));
            boolean admin=actor.getRole()==Role.ADMIN;
            if(!admin&&targetUserId!=actor.getUserId())throw new BusinessException(403,"不能续借他人的借阅记录");
            Map<Long,ReaderAccountDao.UserState> lockedUsers=readers.lockUsers(c,actor.getUserId(),targetUserId);
            if(admin){requireActiveAdmin(lockedUsers,actor.getUserId());requireActiveTargetUser(lockedUsers,targetUserId);}
            else requireActiveReaderUser(lockedUsers,actor.getUserId());
            BorrowRule rule=rules.findCurrent(c,false).orElseThrow(()->new BusinessException(500,"借阅规则未初始化"));
            JdbcBorrowDao.ReaderState reader=borrows.findReaderState(c,target.getReaderId(),true).orElseThrow(()->new BusinessException(404,"读者不存在"));
            if(reader.userId()!=targetUserId)throw new BusinessException(409,"读者档案已变化，请刷新后重试");requireBorrowEligible(reader);
            Book book=books.findById(c,target.getBookId(),true).filter(b->!b.isDeleted()).orElseThrow(()->new BusinessException(404,"图书不存在"));
            if(book.getStatus()!=BookStatus.ON_SHELF)throw new BusinessException(409,"图书已下架，不能续借");
            BorrowRecord record=borrows.findById(c,borrowId,true).orElseThrow(()->new BusinessException(404,"借阅记录不存在"));
            if(record.getState()==BorrowState.RETURNING)throw new BusinessException(409,"待确认归还记录不能续借");
            if(record.getState()!=BorrowState.BORROWING)throw new BusinessException(409,"已归还记录不能续借");
            if(record.getRenewCount()>=record.getRenewLimitSnapshot())throw new BusinessException(409,"该借阅记录已达到续借次数上限");
            if(record.getDueDate().isBefore(today())&&!rule.isAllowRenewWhenOverdue())throw new BusinessException(409,"当前规则不允许逾期续借");
            record.setDueDate(record.getDueDate().plusDays(record.getRenewDaysSnapshot()));record.setRenewCount(record.getRenewCount()+1);
            if(borrows.update(c,record)!=1)throw new BusinessException(409,"借阅记录已变化，请刷新后重试");return borrowId;
        },"renew");
    }

    @Override public void archive(SessionPrincipal actor,long borrowId) {
        requirePositiveId(borrowId,"借阅");transaction(c->{
            requireAdminIdentity(actor);BorrowRecord target=borrows.findLockTargets(c,borrowId).orElseThrow(()->new BusinessException(404,"借阅记录不存在"));
            long targetUserId=borrows.findReaderUserId(c,target.getReaderId()).orElseThrow(()->new BusinessException(404,"读者不存在"));
            Map<Long,ReaderAccountDao.UserState> lockedUsers=readers.lockUsers(c,actor.getUserId(),targetUserId);requireActiveAdmin(lockedUsers,actor.getUserId());
            rules.findCurrent(c,false).orElseThrow(()->new BusinessException(500,"借阅规则未初始化"));
            borrows.findReaderState(c,target.getReaderId(),true).orElseThrow(()->new BusinessException(404,"读者不存在"));
            books.findById(c,target.getBookId(),true).orElseThrow(()->new BusinessException(404,"图书不存在"));
            BorrowRecord record=borrows.findById(c,borrowId,true).orElseThrow(()->new BusinessException(404,"借阅记录不存在"));
            if(record.getState()!=BorrowState.RETURNED)throw new BusinessException(409,"未归还记录不能归档");
            if(record.isArchived())return borrowId;
            record.setArchived(true);if(borrows.update(c,record)!=1)throw new BusinessException(409,"借阅记录已变化，请刷新后重试");return borrowId;
        },"archive");
    }

    @Override public PageResult<BorrowView> search(SessionPrincipal actor,BorrowQuery input) {
        return read(c->{if(input==null||input.getPage()==null)throw new BusinessException(400,"分页参数不合法");
            BorrowQuery query=new BorrowQuery();query.setPage(input.getPage());query.setState(input.getState());query.setOverdueOnly(input.isOverdueOnly());query.setToday(today());
            if(actor!=null&&actor.getRole()==Role.ADMIN){requireAdmin(c,actor);if(input.getReaderId()!=null&&input.getReaderId()<1)throw new BusinessException(400,"读者编号不合法");query.setReaderId(input.getReaderId());query.setArchived(input.isArchived());query.setKeyword(input.getKeyword());}
            else if(actor!=null&&actor.getRole()==Role.READER){requireReader(c,actor);query.setReaderId(borrows.findReaderIdByUserId(c,actor.getUserId()).orElseThrow(()->new BusinessException(404,"读者档案不存在")));query.setArchived(false);}
            else throw new BusinessException(403,"无权查询借阅记录");
            return borrows.search(c,query);});
    }
    @Override public BorrowView detail(SessionPrincipal actor,long borrowId) {
        requirePositiveId(borrowId,"借阅");return read(c->{
            if(actor!=null&&actor.getRole()==Role.ADMIN)requireAdmin(c,actor);
            else if(actor!=null&&actor.getRole()==Role.READER){
                requireReader(c,actor);BorrowRecord record=borrows.findById(c,borrowId,false).orElseThrow(()->new BusinessException(404,"借阅记录不存在"));
                if(borrows.findReaderUserId(c,record.getReaderId()).orElse(0L)!=actor.getUserId())throw new BusinessException(403,"不能查看他人的借阅记录");
                if(record.isArchived())throw new BusinessException(404,"借阅记录不存在");
            } else throw new BusinessException(403,"无权查看借阅记录");
            return borrows.findViewById(c,borrowId,today()).orElseThrow(()->new BusinessException(404,"借阅记录不存在"));});
    }
    @Override public OverdueSummary overdueSummary(SessionPrincipal actor) {
        return read(c->{
            if(actor==null||actor.getRole()!=Role.READER)throw new BusinessException(403,"无权查看借阅汇总");
            requireReader(c,actor);
            long readerId=borrows.findReaderIdByUserId(c,actor.getUserId()).orElseThrow(()->new BusinessException(404,"读者档案不存在"));
            BorrowRule rule=rules.findCurrent(c,false).orElseGet(BorrowRule::new);
            return borrows.overdueSummary(c,readerId,today(),rule);
        });
    }
    @Override public List<ReaderAccountView> eligibleReaders(SessionPrincipal actor) {return read(c->{requireAdmin(c,actor);return borrows.eligibleReaders(c);});}
    @Override public List<BookView> borrowableBooks(SessionPrincipal actor) {return read(c->{requireAdmin(c,actor);return borrows.borrowableBooks(c);});}

    private void requireAdminIdentity(SessionPrincipal actor) {if(actor==null||actor.getRole()!=Role.ADMIN)throw new BusinessException(403,"仅管理员可管理借阅");}
    private void requireBorrowActor(SessionPrincipal actor) {
        if(actor==null||(actor.getRole()!=Role.ADMIN&&actor.getRole()!=Role.READER))throw new BusinessException(403,"无权办理借阅");
    }
    private void requireAdmin(Connection c,SessionPrincipal actor)throws SQLException {
        requireAdminIdentity(actor);if(accounts.findActivePrincipal(c,actor.getUserId()).filter(p->p.getRole()==Role.ADMIN).isEmpty())throw new BusinessException(403,"管理员账号已失效");
    }
    private void requireActiveAdmin(Map<Long,ReaderAccountDao.UserState> states,long id) {
        ReaderAccountDao.UserState state=states.get(id);if(state==null||!"ADMIN".equals(state.role())||!state.enabled()||state.deleted())throw new BusinessException(403,"管理员账号已失效");
    }
    private void requireActiveTargetUser(Map<Long,ReaderAccountDao.UserState> states,long id) {
        ReaderAccountDao.UserState state=states.get(id);if(state==null||!"READER".equals(state.role())||!state.enabled()||state.deleted())throw new BusinessException(409,"读者账号已停用或删除");
    }
    private void requireActiveReaderUser(Map<Long,ReaderAccountDao.UserState> states,long id) {
        ReaderAccountDao.UserState state=states.get(id);if(state==null||!"READER".equals(state.role())||!state.enabled()||state.deleted())throw new BusinessException(403,"读者账号已失效");
    }
    private void requireReader(Connection c,SessionPrincipal actor)throws SQLException {
        if(actor==null||actor.getRole()!=Role.READER||accounts.findActivePrincipal(c,actor.getUserId()).filter(p->p.getRole()==Role.READER).isEmpty())throw new BusinessException(403,"读者账号已失效");
    }
    private void requireBorrowEligible(JdbcBorrowDao.ReaderState reader) {
        if(!reader.enabled()||reader.deleted()||!"APPROVED".equals(reader.approvalStatus()))throw new BusinessException(409,"读者档案未启用或尚未审核通过");
    }
    private LocalDate today(){return LocalDate.now(clock.withZone(BUSINESS_ZONE));}
    private void requirePositiveId(long id,String type){if(id<1)throw new BusinessException(400,type+"编号不合法");}
    @FunctionalInterface private interface Work<T>{T run(Connection c)throws SQLException;}
    private <T>T read(Work<T> work) {
        try(Connection c=jdbc.openConnection()){c.setReadOnly(true);c.setAutoCommit(false);try{T result=work.run(c);c.commit();return result;}catch(SQLException|RuntimeException ex){rollback(c);throw ex;}}
        catch(SQLException ex){throw databaseError(ex);}
    }
    private <T>T transaction(Work<T> work,String action) {
        try(Connection c=jdbc.openConnection()){c.setAutoCommit(false);T result;try{result=work.run(c);c.commit();}catch(SQLException|RuntimeException ex){rollback(c);throw ex;}
            org.slf4j.LoggerFactory.getLogger(JdbcBorrowService.class).info("Borrow action committed; action={}, recordId={}",action,result);return result;}
        catch(SQLException ex){throw databaseError(ex);}
    }
    private void rollback(Connection c){try{c.rollback();}catch(SQLException ignored){}}
    private BusinessException databaseError(SQLException ex) {
        if(ex.getErrorCode()==1213||ex.getErrorCode()==1205)return new BusinessException(409,"操作冲突，请刷新后重试");
        if(ex.getErrorCode()==1451||ex.getErrorCode()==1452)return new BusinessException(409,"关联数据已变化，请刷新后重试");
        org.slf4j.LoggerFactory.getLogger(JdbcBorrowService.class).error("Borrow database failure; SQLState={}, errorCode={}",ex.getSQLState(),ex.getErrorCode());
        return new BusinessException(500,"服务暂时不可用，请稍后核对操作结果");
    }
}
