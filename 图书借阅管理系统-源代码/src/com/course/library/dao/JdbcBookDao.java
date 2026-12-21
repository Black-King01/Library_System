package com.course.library.dao;

import com.course.library.dto.*;
import com.course.library.entity.*;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;

/** 图书参数化SQL；不提交、关闭或复用Service传入的事务连接。 */
public final class JdbcBookDao implements BookDao {
    private static final String COLUMNS="b.id,b.isbn,b.title,b.author,b.publisher,b.category_id,b.total_stock,b.available_stock,b.cover_name,b.status,b.deleted,b.created_at";
    private static final String JOIN=" FROM book b JOIN book_category c ON c.id=b.category_id";
    @Override public Optional<Book> findById(Connection c,long id,boolean lock)throws SQLException {
        try(PreparedStatement s=c.prepareStatement("SELECT "+COLUMNS+" FROM book b WHERE b.id=?"+(lock?" FOR UPDATE":""))) {
            s.setLong(1,id);try(ResultSet r=s.executeQuery()){return r.next()?Optional.of(book(r)):Optional.empty();}
        }
    }
    public Optional<BookView> findView(Connection c,long id)throws SQLException {
        try(PreparedStatement s=c.prepareStatement("SELECT "+COLUMNS+",c.name AS category_name"+JOIN+" WHERE b.id=? AND b.deleted=0")) {
            s.setLong(1,id);try(ResultSet r=s.executeQuery()){return r.next()?Optional.of(view(r)):Optional.empty();}
        }
    }
    @Override public long insert(Connection c,Book b)throws SQLException {
        try(PreparedStatement s=c.prepareStatement("INSERT INTO book(isbn,title,author,publisher,category_id,total_stock,available_stock,cover_name,status,deleted,created_at) VALUES(?,?,?,?,?,?,?,NULL,?,0,?)",Statement.RETURN_GENERATED_KEYS)) {
            metadata(s,b);s.setTimestamp(9,Timestamp.valueOf(b.getCreatedAt()));
            if(s.executeUpdate()!=1)throw new SQLException("Book insert failed");
            try(ResultSet r=s.getGeneratedKeys()){if(!r.next())throw new SQLException("Missing book ID");return r.getLong(1);}
        }
    }
    @Override public int update(Connection c,Book b)throws SQLException {
        try(PreparedStatement s=c.prepareStatement("UPDATE book SET isbn=?,title=?,author=?,publisher=?,category_id=?,total_stock=?,available_stock=?,status=? WHERE id=? AND deleted=0")) {
            metadata(s,b);s.setLong(9,b.getId());return s.executeUpdate();
        }
    }
    @Override public int updateCover(Connection c,long id,String coverName)throws SQLException {
        try(PreparedStatement s=c.prepareStatement("UPDATE book SET cover_name=? WHERE id=? AND deleted=0")) {
            s.setString(1,coverName);s.setLong(2,id);return s.executeUpdate();
        }
    }
    private void metadata(PreparedStatement s,Book b)throws SQLException {
        s.setString(1,b.getIsbn());s.setString(2,b.getTitle());s.setString(3,b.getAuthor());s.setString(4,b.getPublisher());
        s.setLong(5,b.getCategoryId());s.setInt(6,b.getTotalStock());s.setInt(7,b.getAvailableStock());s.setString(8,b.getStatus().name());
    }
    /** COUNT和数据页复用完全相同的条件；由Service维持同一快照。 */
    @Override public PageResult<BookView> search(Connection c,BookQuery q)throws SQLException {
        StringBuilder where=new StringBuilder(" WHERE b.deleted=0");List<Object> params=new ArrayList<>();
        if(q.isOnShelfOnly())where.append(" AND b.status='ON_SHELF'");
        if(q.getCategoryId()!=null){where.append(" AND b.category_id=?");params.add(q.getCategoryId());}
        if(q.getStatus()!=null){where.append(" AND b.status=?");params.add(q.getStatus().name());}
        if(q.getKeyword()!=null&&!q.getKeyword().isEmpty()) {
            where.append(" AND (b.title LIKE ? ESCAPE '!' OR b.author LIKE ? ESCAPE '!' OR b.isbn LIKE ? ESCAPE '!')");
            String pattern="%"+q.getKeyword().replace("!","!!").replace("%","!%").replace("_","!_")+"%";
            params.add(pattern);params.add(pattern);params.add(pattern);
        }
        long total;
        try(PreparedStatement s=c.prepareStatement("SELECT COUNT(*)"+JOIN+where)) {
            bind(s,params);try(ResultSet r=s.executeQuery()){r.next();total=r.getLong(1);}
        }
        List<BookView> items=new ArrayList<>();
        if(q.getPage().getOffset()<total)try(PreparedStatement s=c.prepareStatement("SELECT "+COLUMNS+",c.name AS category_name"+JOIN+where+" ORDER BY b.created_at DESC,b.id DESC LIMIT ? OFFSET ?")) {
            bind(s,params);s.setInt(params.size()+1,q.getPage().getPageSize());s.setLong(params.size()+2,q.getPage().getOffset());
            try(ResultSet r=s.executeQuery()){while(r.next())items.add(view(r));}
        }
        return new PageResult<>(q.getPage(),total,items);
    }
    public List<BookCategory> categories(Connection c,boolean enabledOnly)throws SQLException {
        List<BookCategory> result=new ArrayList<>();
        try(PreparedStatement s=c.prepareStatement("SELECT id,name,enabled FROM book_category WHERE deleted=0"+(enabledOnly?" AND enabled=1":"")+" ORDER BY id")) {
            try(ResultSet r=s.executeQuery()){while(r.next()){BookCategory b=new BookCategory();b.setId(r.getLong("id"));b.setName(r.getString("name"));b.setEnabled(r.getBoolean("enabled"));result.add(b);}}
        }return result;
    }
    public boolean activeCategory(Connection c,long id)throws SQLException {
        try(PreparedStatement s=c.prepareStatement("SELECT id,enabled,deleted FROM book_category WHERE id=? FOR UPDATE")) {
            s.setLong(1,id);try(ResultSet r=s.executeQuery()){return r.next()&&r.getBoolean("enabled")&&!r.getBoolean("deleted");}
        }
    }
    public void status(Connection c,long id,BookStatus status,boolean deleted)throws SQLException {
        try(PreparedStatement s=c.prepareStatement("UPDATE book SET status=?,deleted=? WHERE id=? AND deleted=0")) {
            s.setString(1,status.name());s.setBoolean(2,deleted);s.setLong(3,id);if(s.executeUpdate()!=1)throw new SQLException("Book status update failed");
        }
    }
    /** 当前读锁定引用，不能用事务早期快照决定是否允许物理删除。 */
    public int references(Connection c,long id)throws SQLException {
        int count=0;
        try(PreparedStatement s=c.prepareStatement("SELECT id,state FROM borrow_record WHERE book_id=? ORDER BY id FOR UPDATE")) {
            s.setLong(1,id);try(ResultSet r=s.executeQuery()){while(r.next()){String st=r.getString("state");if("BORROWING".equals(st)||"RETURNING".equals(st))return -1;count++;}}
        }return count;
    }
    public void delete(Connection c,long id)throws SQLException {
        try(PreparedStatement s=c.prepareStatement("DELETE FROM book WHERE id=? AND deleted=0")){s.setLong(1,id);if(s.executeUpdate()!=1)throw new SQLException("Book delete failed");}
    }
    public record BorrowCounts(long currentBorrowed,long overdueCount,long totalBorrowCount) { }
    /** 全量借阅计数；today由Service按上海时区捕获，不能依赖数据库服务器默认时区。 */
    public BorrowCounts borrowCounts(Connection c,LocalDate today)throws SQLException {
        String sql="SELECT COALESCE(SUM(CASE WHEN state IN ('BORROWING','RETURNING') THEN 1 ELSE 0 END),0) AS current_borrowed,"
            +"COALESCE(SUM(CASE WHEN state IN ('BORROWING','RETURNING') AND due_date<? THEN 1 ELSE 0 END),0) AS overdue_count,COUNT(*) AS total_borrow_count FROM borrow_record";
        try(PreparedStatement s=c.prepareStatement(sql)) {
            s.setDate(1,java.sql.Date.valueOf(today));try(ResultSet r=s.executeQuery()) {
                if(!r.next())throw new SQLException("Missing aggregate row");return new BorrowCounts(r.getLong("current_borrowed"),r.getLong("overdue_count"),r.getLong("total_borrow_count"));
            }
        }
    }
    /** 保留归档、下架和逻辑删除图书的历史；无借阅的图书不进入排行。 */
    public List<StatsView.TopBook> topBorrowed(Connection c)throws SQLException {
        List<StatsView.TopBook> top=new ArrayList<>();
        String sql="SELECT b.id AS book_id,b.title,COUNT(*) AS borrow_count FROM borrow_record r JOIN book b ON b.id=r.book_id "
            +"GROUP BY b.id,b.title ORDER BY borrow_count DESC,b.id ASC LIMIT 5";
        try(PreparedStatement s=c.prepareStatement(sql);ResultSet r=s.executeQuery()) {
            while(r.next())top.add(new StatsView.TopBook(r.getLong("book_id"),r.getString("title"),r.getLong("borrow_count")));
        }return top;
    }
    private void bind(PreparedStatement s,List<Object> params)throws SQLException {for(int i=0;i<params.size();i++)s.setObject(i+1,params.get(i));}
    private Book book(ResultSet r)throws SQLException {
        Book b=new Book();b.setId(r.getLong("id"));b.setIsbn(r.getString("isbn"));b.setTitle(r.getString("title"));b.setAuthor(r.getString("author"));b.setPublisher(r.getString("publisher"));
        b.setCategoryId(r.getLong("category_id"));b.setTotalStock(r.getInt("total_stock"));b.setAvailableStock(r.getInt("available_stock"));b.setCoverName(r.getString("cover_name"));
        b.setStatus(BookStatus.valueOf(r.getString("status")));b.setDeleted(r.getBoolean("deleted"));b.setCreatedAt(r.getTimestamp("created_at").toLocalDateTime());return b;
    }
    private BookView view(ResultSet r)throws SQLException {
        BookView b=new BookView();b.setId(r.getLong("id"));b.setIsbn(r.getString("isbn"));b.setTitle(r.getString("title"));b.setAuthor(r.getString("author"));b.setPublisher(r.getString("publisher"));
        b.setCategoryId(r.getLong("category_id"));b.setCategoryName(r.getString("category_name"));b.setTotalStock(r.getInt("total_stock"));b.setAvailableStock(r.getInt("available_stock"));b.setStatus(BookStatus.valueOf(r.getString("status")));
        String cover=r.getString("cover_name");if(cover!=null&&cover.matches("[a-f0-9]{32}\\.(jpg|png)"))b.setCoverUrl("/cover?name="+cover);return b;
    }
}
