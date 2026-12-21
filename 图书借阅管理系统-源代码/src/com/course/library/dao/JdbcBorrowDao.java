package com.course.library.dao;

import com.course.library.dto.*;
import com.course.library.entity.*;
import com.course.library.util.BorrowPolicy;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;

/** 借阅记录持久化；所有写入复用Service传入的事务连接。 */
public final class JdbcBorrowDao implements BorrowDao {
    private static final String RECORD_COLUMNS="id,book_id,reader_id,borrow_operator_id,return_operator_id,borrow_time,due_date,return_time,state,renew_count,renew_days_snapshot,renew_limit_snapshot,fine_enabled_snapshot,fine_rate_snapshot,archived";
    private static final String VIEW_COLUMNS="r.id AS borrow_id,r.book_id,r.reader_id,b.title AS book_title,rd.name AS reader_name,"
        +"r.borrow_time,r.due_date,r.return_time,r.state,r.renew_count,r.fine_enabled_snapshot,r.fine_rate_snapshot,r.archived";
    private final JdbcBorrowRuleDao rules=new JdbcBorrowRuleDao();

    @Override public Optional<BorrowRecord> findById(Connection c,long id,boolean forUpdate)throws SQLException {
        try(PreparedStatement s=c.prepareStatement("SELECT "+RECORD_COLUMNS+" FROM borrow_record WHERE id=?"+(forUpdate?" FOR UPDATE":""))) {
            s.setLong(1,id);try(ResultSet r=s.executeQuery()){return r.next()?Optional.of(record(r)):Optional.empty();}
        }
    }
    @Override public Optional<BorrowRecord> findLockTargets(Connection c,long id)throws SQLException {
        return findById(c,id,false);
    }
    @Override public Optional<BorrowView> findViewById(Connection c,long id,LocalDate today)throws SQLException {
        BorrowRule currentRule=currentRule(c);
        String sql="SELECT "+VIEW_COLUMNS+" FROM borrow_record r JOIN book b ON b.id=r.book_id JOIN reader rd ON rd.id=r.reader_id WHERE r.id=?";
        try(PreparedStatement s=c.prepareStatement(sql)) {s.setLong(1,id);try(ResultSet r=s.executeQuery()){return r.next()?Optional.of(view(r,today,currentRule)):Optional.empty();}}
    }
    @Override public Optional<Long> findReaderUserId(Connection c,long readerId)throws SQLException {
        try(PreparedStatement s=c.prepareStatement("SELECT user_id FROM reader WHERE id=?")) {
            s.setLong(1,readerId);try(ResultSet r=s.executeQuery()){return r.next()?Optional.of(r.getLong(1)):Optional.empty();}
        }
    }
    @Override public Optional<Long> findReaderIdByUserId(Connection c,long userId)throws SQLException {
        try(PreparedStatement s=c.prepareStatement("SELECT id FROM reader WHERE user_id=? AND deleted=0")) {
            s.setLong(1,userId);try(ResultSet r=s.executeQuery()){return r.next()?Optional.of(r.getLong(1)):Optional.empty();}
        }
    }
    public Optional<ReaderState> findReaderState(Connection c,long readerId,boolean lock)throws SQLException {
        String sql="SELECT user_id,enabled,deleted,approval_status,max_borrow_override FROM reader WHERE id=?"+(lock?" FOR UPDATE":"");
        try(PreparedStatement s=c.prepareStatement(sql)) {
            s.setLong(1,readerId);try(ResultSet r=s.executeQuery()) {
                if(!r.next())return Optional.empty();int quota=r.getInt("max_borrow_override");Integer override=r.wasNull()?null:quota;
                return Optional.of(new ReaderState(r.getLong("user_id"),r.getBoolean("enabled"),r.getBoolean("deleted"),r.getString("approval_status"),override));
            }
        }
    }
    public Optional<String> findBookIsbn(Connection c,long bookId)throws SQLException {
        try(PreparedStatement s=c.prepareStatement("SELECT isbn FROM book WHERE id=?")) {
            s.setLong(1,bookId);try(ResultSet r=s.executeQuery()){return r.next()?Optional.of(r.getString(1)):Optional.empty();}
        }
    }
    public int borrowOne(Connection c,long bookId)throws SQLException {
        try(PreparedStatement s=c.prepareStatement("UPDATE book SET available_stock=available_stock-1 WHERE id=? AND status='ON_SHELF' AND deleted=0 AND available_stock>0 AND available_stock<=total_stock")) {s.setLong(1,bookId);return s.executeUpdate();}
    }
    public int returnOne(Connection c,long bookId)throws SQLException {
        try(PreparedStatement s=c.prepareStatement("UPDATE book SET available_stock=available_stock+1 WHERE id=? AND available_stock>=0 AND available_stock<total_stock")) {s.setLong(1,bookId);return s.executeUpdate();}
    }
    @Override public long insert(Connection c,BorrowRecord entity)throws SQLException {
        String sql="INSERT INTO borrow_record(book_id,reader_id,borrow_operator_id,return_operator_id,borrow_time,due_date,return_time,state,renew_count,renew_days_snapshot,renew_limit_snapshot,fine_enabled_snapshot,fine_rate_snapshot,archived) VALUES(?,?,?,NULL,?,?,NULL,'BORROWING',0,?,?,?, ?,0)";
        try(PreparedStatement s=c.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS)) {
            s.setLong(1,entity.getBookId());s.setLong(2,entity.getReaderId());s.setLong(3,entity.getBorrowOperatorId());
            s.setTimestamp(4,Timestamp.valueOf(entity.getBorrowTime()));s.setDate(5,java.sql.Date.valueOf(entity.getDueDate()));
            s.setInt(6,entity.getRenewDaysSnapshot());s.setInt(7,entity.getRenewLimitSnapshot());
            s.setBoolean(8,entity.isFineEnabledSnapshot());s.setBigDecimal(9,entity.getFineRateSnapshot());
            if(s.executeUpdate()!=1)throw new SQLException("Borrow insert failed");
            try(ResultSet keys=s.getGeneratedKeys()){if(!keys.next())throw new SQLException("Missing borrow ID");return keys.getLong(1);}
        }
    }
    @Override public int update(Connection c,BorrowRecord entity)throws SQLException {
        String sql="UPDATE borrow_record SET return_operator_id=?,due_date=?,return_time=?,state=?,renew_count=?,archived=? WHERE id=?";
        try(PreparedStatement s=c.prepareStatement(sql)) {
            if(entity.getReturnOperatorId()==null)s.setNull(1,Types.BIGINT);else s.setLong(1,entity.getReturnOperatorId());
            s.setDate(2,java.sql.Date.valueOf(entity.getDueDate()));
            if(entity.getReturnTime()==null)s.setNull(3,Types.TIMESTAMP);else s.setTimestamp(3,Timestamp.valueOf(entity.getReturnTime()));
            s.setString(4,entity.getState().name());s.setInt(5,entity.getRenewCount());s.setBoolean(6,entity.isArchived());s.setLong(7,entity.getId());
            return s.executeUpdate();
        }
    }
    @Override public List<BorrowRecord> findCurrentByReader(Connection c,long readerId,boolean forUpdate)throws SQLException {
        List<BorrowRecord> rows=new ArrayList<>();
        try(PreparedStatement s=c.prepareStatement("SELECT "+RECORD_COLUMNS+" FROM borrow_record WHERE reader_id=? AND state IN ('BORROWING','RETURNING') ORDER BY id"+(forUpdate?" FOR UPDATE":""))) {
            s.setLong(1,readerId);try(ResultSet r=s.executeQuery()){while(r.next())rows.add(record(r));}
        }return rows;
    }
    @Override public PageResult<BorrowView> search(Connection c,BorrowQuery query)throws SQLException {
        StringBuilder where=new StringBuilder(" WHERE r.archived=?");List<Object> params=new ArrayList<>();params.add(query.isArchived());
        if(query.getReaderId()!=null){where.append(" AND r.reader_id=?");params.add(query.getReaderId());}
        if(query.getState()!=null){where.append(" AND r.state=?");params.add(query.getState().name());}
        LocalDate today=query.getToday();
        if(query.isOverdueOnly()){where.append(" AND r.state IN ('BORROWING','RETURNING') AND r.due_date<?");params.add(java.sql.Date.valueOf(today));}
        String keyword=query.getKeyword()==null?"":query.getKeyword().trim();
        if(!keyword.isEmpty()) {
            String like="%"+keyword+"%";
            where.append(" AND (b.title LIKE ? OR b.isbn LIKE ? OR rd.name LIKE ?");
            params.add(like);params.add(like);params.add(like);
            if(keyword.matches("\\d+")){where.append(" OR r.id=?");params.add(Long.parseLong(keyword));}
            where.append(")");
        }
        String from=" FROM borrow_record r JOIN book b ON b.id=r.book_id JOIN reader rd ON rd.id=r.reader_id";
        long total;
        try(PreparedStatement s=c.prepareStatement("SELECT COUNT(*)"+from+where)) {
            bind(s,params);try(ResultSet r=s.executeQuery()){r.next();total=r.getLong(1);}
        }
        List<BorrowView> items=new ArrayList<>();
        BorrowRule currentRule=currentRule(c);
        if(query.getPage().getOffset()<total) {
            String sql="SELECT "+VIEW_COLUMNS+from+where+" ORDER BY CASE WHEN r.state IN ('BORROWING','RETURNING') AND r.due_date<? THEN 0 ELSE 1 END, r.due_date ASC, r.borrow_time DESC, r.id DESC LIMIT ? OFFSET ?";
            try(PreparedStatement s=c.prepareStatement(sql)) {
                bind(s,params);
                int idx=params.size()+1;
                s.setDate(idx,java.sql.Date.valueOf(today));
                s.setInt(idx+1,query.getPage().getPageSize());s.setLong(idx+2,query.getPage().getOffset());
                try(ResultSet r=s.executeQuery()){while(r.next())items.add(view(r,today,currentRule));}
            }
        }
        return new PageResult<>(query.getPage(),total,items);
    }
    @Override public List<ReaderAccountView> eligibleReaders(Connection c)throws SQLException {
        String sql="SELECT u.id AS user_id,r.id AS reader_id,u.username,r.reader_no,r.name,r.approval_status,r.approval_note,u.enabled,r.enabled AS reader_enabled,u.deleted "
            +"FROM sys_user u JOIN reader r ON r.user_id=u.id WHERE u.role='READER' AND u.enabled=1 AND u.deleted=0 AND r.enabled=1 AND r.deleted=0 AND r.approval_status='APPROVED' ORDER BY r.name,r.id";
        List<ReaderAccountView> rows=new ArrayList<>();
        try(PreparedStatement s=c.prepareStatement(sql);ResultSet r=s.executeQuery()){while(r.next())rows.add(new ReaderAccountView(r.getLong("user_id"),r.getLong("reader_id"),r.getString("username"),r.getString("reader_no"),r.getString("name"),r.getString("approval_status"),r.getString("approval_note"),r.getBoolean("enabled"),r.getBoolean("reader_enabled"),r.getBoolean("deleted")));}
        return rows;
    }
    @Override public List<BookView> borrowableBooks(Connection c)throws SQLException {
        String sql="SELECT b.id,b.isbn,b.title,b.author,b.publisher,b.category_id,c.name AS category_name,b.available_stock,b.total_stock,b.status FROM book b JOIN book_category c ON c.id=b.category_id WHERE b.status='ON_SHELF' AND b.deleted=0 AND b.available_stock>0 AND c.enabled=1 AND c.deleted=0 ORDER BY b.title,b.id";
        List<BookView> rows=new ArrayList<>();
        try(PreparedStatement s=c.prepareStatement(sql);ResultSet r=s.executeQuery()){while(r.next()){BookView v=new BookView();v.setId(r.getLong("id"));v.setIsbn(r.getString("isbn"));v.setTitle(r.getString("title"));v.setAuthor(r.getString("author"));v.setPublisher(r.getString("publisher"));v.setCategoryId(r.getLong("category_id"));v.setCategoryName(r.getString("category_name"));v.setAvailableStock(r.getInt("available_stock"));v.setTotalStock(r.getInt("total_stock"));v.setStatus(BookStatus.valueOf(r.getString("status")));rows.add(v);}}
        return rows;
    }
    private void bind(PreparedStatement s,List<Object> params)throws SQLException {for(int i=0;i<params.size();i++)s.setObject(i+1,params.get(i));}
    private BorrowRecord record(ResultSet r)throws SQLException {
        BorrowRecord b=new BorrowRecord();b.setId(r.getLong("id"));b.setBookId(r.getLong("book_id"));b.setReaderId(r.getLong("reader_id"));b.setBorrowOperatorId(r.getLong("borrow_operator_id"));
        long returnOperator=r.getLong("return_operator_id");if(!r.wasNull())b.setReturnOperatorId(returnOperator);
        b.setBorrowTime(r.getTimestamp("borrow_time").toLocalDateTime());b.setDueDate(r.getDate("due_date").toLocalDate());
        Timestamp returned=r.getTimestamp("return_time");if(returned!=null)b.setReturnTime(returned.toLocalDateTime());
        b.setState(BorrowState.valueOf(r.getString("state")));b.setRenewCount(r.getInt("renew_count"));b.setRenewDaysSnapshot(r.getInt("renew_days_snapshot"));
        b.setRenewLimitSnapshot(r.getInt("renew_limit_snapshot"));b.setFineEnabledSnapshot(r.getBoolean("fine_enabled_snapshot"));b.setFineRateSnapshot(r.getBigDecimal("fine_rate_snapshot"));b.setArchived(r.getBoolean("archived"));return b;
    }
    private BorrowView view(ResultSet r,LocalDate today,BorrowRule currentRule)throws SQLException {
        BorrowView v=new BorrowView();v.setBorrowId(r.getLong("borrow_id"));v.setBookId(r.getLong("book_id"));v.setReaderId(r.getLong("reader_id"));v.setBookTitle(r.getString("book_title"));v.setReaderName(r.getString("reader_name"));
        v.setBorrowTime(r.getTimestamp("borrow_time").toLocalDateTime());v.setDueDate(r.getDate("due_date").toLocalDate());Timestamp returned=r.getTimestamp("return_time");
        if(returned!=null)v.setReturnTime(returned.toLocalDateTime());v.setState(BorrowState.valueOf(r.getString("state")));v.setRenewCount(r.getInt("renew_count"));v.setArchived(r.getBoolean("archived"));
        LocalDate end=v.getReturnTime()==null?today:v.getReturnTime().toLocalDate();long overdue=BorrowPolicy.overdueDays(v.getDueDate(),end);v.setOverdueDays(overdue);
        if(v.getState()==BorrowState.RETURNED) {
            boolean enabled=r.getBoolean("fine_enabled_snapshot");v.setFineEnabled(enabled);v.setFineSource("SNAPSHOT");
            v.setEstimatedFine(BorrowPolicy.estimatedFine(enabled,r.getBigDecimal("fine_rate_snapshot"),overdue));
        } else {
            boolean enabled=currentRule.isFineEnabled();v.setFineEnabled(enabled);v.setFineSource("CURRENT");
            v.setEstimatedFine(BorrowPolicy.estimatedFine(enabled,currentRule.getDailyFine(),overdue));
        }
        return v;
    }
    private BorrowRule currentRule(Connection c)throws SQLException {
        return rules.findCurrent(c,false).orElseGet(BorrowRule::new);
    }
    /** 读者逾期/临期只读汇总：逾期本数、最长天数、估算罚金合计、临期记录。 */
    public OverdueSummary overdueSummary(Connection c,long readerId,LocalDate today,BorrowRule currentRule)throws SQLException {
        OverdueSummary summary=new OverdueSummary();
        String countSql="SELECT COUNT(*), COALESCE(MAX(DATEDIFF(?,due_date)),0) FROM borrow_record WHERE reader_id=? AND state IN ('BORROWING','RETURNING') AND due_date<?";
        try(PreparedStatement s=c.prepareStatement(countSql)) {
            s.setDate(1,java.sql.Date.valueOf(today));s.setLong(2,readerId);s.setDate(3,java.sql.Date.valueOf(today));
            try(ResultSet r=s.executeQuery()){r.next();summary.setOverdueCount(r.getInt(1));summary.setMaxOverdueDays(r.getLong(2));}
        }
        if(currentRule.isFineEnabled()&&summary.getOverdueCount()>0) {
            String fineSql="SELECT COALESCE(SUM(LEAST(?,DATEDIFF(?,due_date)*?)),0.00) FROM borrow_record WHERE reader_id=? AND state IN ('BORROWING','RETURNING') AND due_date<?";
            try(PreparedStatement s=c.prepareStatement(fineSql)) {
                s.setBigDecimal(1,BorrowPolicy.FINE_CAP);s.setDate(2,java.sql.Date.valueOf(today));s.setBigDecimal(3,currentRule.getDailyFine());
                s.setLong(4,readerId);s.setDate(5,java.sql.Date.valueOf(today));
                try(ResultSet r=s.executeQuery()){r.next();summary.setFineTotal(r.getBigDecimal(1));}
            }
        }
        String dueSoonSql="SELECT b.title,r.due_date,(r.renew_count<r.renew_limit_snapshot AND r.state='BORROWING') AS renewable FROM borrow_record r JOIN book b ON b.id=r.book_id "
            +"WHERE r.reader_id=? AND r.state IN ('BORROWING','RETURNING') AND r.due_date>=? AND r.due_date<=? ORDER BY r.due_date ASC";
        List<OverdueSummary.DueSoon> dueSoon=new ArrayList<>();
        try(PreparedStatement s=c.prepareStatement(dueSoonSql)) {
            s.setLong(1,readerId);s.setDate(2,java.sql.Date.valueOf(today));s.setDate(3,java.sql.Date.valueOf(today.plusDays(3)));
            try(ResultSet r=s.executeQuery()) {
                while(r.next()) {
                    OverdueSummary.DueSoon d=new OverdueSummary.DueSoon();
                    d.setBookTitle(r.getString("title"));d.setDueDate(r.getDate("due_date").toLocalDate());d.setRenewable(r.getBoolean("renewable"));
                    dueSoon.add(d);
                }
            }
        }
        summary.setDueSoon(dueSoon);
        return summary;
    }
    public record ReaderState(long userId,boolean enabled,boolean deleted,String approvalStatus,Integer maxBorrowOverride) { }
}
