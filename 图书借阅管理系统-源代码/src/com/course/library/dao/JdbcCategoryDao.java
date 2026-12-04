package com.course.library.dao;

import com.course.library.dto.*;
import com.course.library.entity.BookCategory;
import java.sql.*;
import java.util.*;

/** 分类参数化SQL；事务和连接生命周期由Service管理。 */
public final class JdbcCategoryDao implements CategoryDao {
    private static final String COLUMNS="id,name,enabled,deleted,created_at";
    @Override public Optional<BookCategory> findById(Connection c,long id,boolean lock)throws SQLException {
        try(PreparedStatement s=c.prepareStatement("SELECT "+COLUMNS+" FROM book_category WHERE id=?"+(lock?" FOR UPDATE":""))) {
            s.setLong(1,id);try(ResultSet r=s.executeQuery()){return r.next()?Optional.of(category(r)):Optional.empty();}
        }
    }
    @Override public long insert(Connection c,BookCategory category)throws SQLException {
        try(PreparedStatement s=c.prepareStatement("INSERT INTO book_category(name,enabled,deleted,created_at) VALUES(?,?,0,?)",Statement.RETURN_GENERATED_KEYS)) {
            s.setString(1,category.getName());s.setBoolean(2,category.isEnabled());s.setTimestamp(3,Timestamp.valueOf(category.getCreatedAt()));
            if(s.executeUpdate()!=1)throw new SQLException("Category insert failed");try(ResultSet r=s.getGeneratedKeys()){if(!r.next())throw new SQLException("Missing category ID");return r.getLong(1);}
        }
    }
    @Override public int update(Connection c,BookCategory category)throws SQLException {
        try(PreparedStatement s=c.prepareStatement("UPDATE book_category SET name=?,enabled=? WHERE id=? AND deleted=0")) {
            s.setString(1,category.getName());s.setBoolean(2,category.isEnabled());s.setLong(3,category.getId());return s.executeUpdate();
        }
    }
    public PageResult<BookCategory> list(Connection c,PageQuery page)throws SQLException {
        long total;try(PreparedStatement s=c.prepareStatement("SELECT COUNT(*) FROM book_category WHERE deleted=0");ResultSet r=s.executeQuery()){r.next();total=r.getLong(1);}
        List<BookCategory> items=new ArrayList<>();
        if(page.getOffset()<total)try(PreparedStatement s=c.prepareStatement("SELECT "+COLUMNS+" FROM book_category WHERE deleted=0 ORDER BY created_at DESC,id DESC LIMIT ? OFFSET ?")) {
            s.setInt(1,page.getPageSize());s.setLong(2,page.getOffset());try(ResultSet r=s.executeQuery()){while(r.next())items.add(category(r));}
        }return new PageResult<>(page,total,items);
    }
    /** 锁定分类之后再当前读相关图书，与图书保存/上架保持相同的分类→图书顺序。 */
    public boolean hasReferences(Connection c,long id,boolean onlyOnShelf)throws SQLException {
        String sql="SELECT id FROM book WHERE category_id=?"+(onlyOnShelf?" AND status='ON_SHELF' AND deleted=0":"")+" ORDER BY id LIMIT 1 FOR UPDATE";
        try(PreparedStatement s=c.prepareStatement(sql)){s.setLong(1,id);try(ResultSet r=s.executeQuery()){return r.next();}}
    }
    public void delete(Connection c,long id)throws SQLException {
        try(PreparedStatement s=c.prepareStatement("DELETE FROM book_category WHERE id=? AND deleted=0")){s.setLong(1,id);if(s.executeUpdate()!=1)throw new SQLException("Category delete failed");}
    }
    private BookCategory category(ResultSet r)throws SQLException {
        BookCategory category=new BookCategory();category.setId(r.getLong("id"));category.setName(r.getString("name"));category.setEnabled(r.getBoolean("enabled"));category.setDeleted(r.getBoolean("deleted"));category.setCreatedAt(r.getTimestamp("created_at").toLocalDateTime());return category;
    }
}
