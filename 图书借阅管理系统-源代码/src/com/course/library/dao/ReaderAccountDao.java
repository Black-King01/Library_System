package com.course.library.dao;

import com.course.library.dto.*;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

/** 注册与读者状态数据访问；不拥有Connection，不提交、回滚或关闭调用方连接。 */
public final class ReaderAccountDao {
    private static final String COLUMNS="u.id AS user_id,r.id AS reader_id,u.username,r.reader_no,r.name,"
        +"r.approval_status,r.approval_note,u.enabled,r.enabled AS reader_enabled,u.deleted";
    private static final String JOIN=" FROM sys_user u JOIN reader r ON r.user_id=u.id ";
    /** @return 数据库返回的账号主键，禁止用MAX(id)+1推算。 */
    public long insertUser(Connection c,String username,String hash,LocalDateTime now) throws SQLException {
        try(PreparedStatement s=c.prepareStatement("INSERT INTO sys_user(username,password_hash,role,enabled,deleted,created_at) VALUES(?,?,'READER',1,0,?)",Statement.RETURN_GENERATED_KEYS)) {
            s.setString(1,username);s.setString(2,hash);s.setTimestamp(3,Timestamp.valueOf(now));
            if(s.executeUpdate()!=1)throw new SQLException("User insert failed");
            try(ResultSet rows=s.getGeneratedKeys()){if(!rows.next())throw new SQLException("Missing generated user ID");return rows.getLong(1);}
        }
    }
    public void insertReader(Connection c,long userId,String name,LocalDateTime now) throws SQLException {
        try(PreparedStatement s=c.prepareStatement("INSERT INTO reader(user_id,reader_no,name,approval_status,approval_note,enabled,max_borrow_override,deleted,created_at) VALUES(?,?,?,'PENDING','',1,NULL,0,?)")) {
            s.setLong(1,userId);s.setString(2,"R"+userId);s.setString(3,name);s.setTimestamp(4,Timestamp.valueOf(now));
            if(s.executeUpdate()!=1)throw new SQLException("Reader insert failed");
        }
    }
    public Optional<ReaderAccountView> find(Connection c,long id,boolean byReader,boolean lock) throws SQLException {
        String sql="SELECT "+COLUMNS+JOIN+"WHERE u.role='READER' AND "+(byReader?"r.id":"u.id")+"=?"+(lock?" FOR UPDATE":"");
        try(PreparedStatement s=c.prepareStatement(sql)){s.setLong(1,id);try(ResultSet rows=s.executeQuery()){return rows.next()?Optional.of(view(rows)):Optional.empty();}}
    }
    /** 用户ID升序锁定后返回最新状态，防止管理员停用与并发写入之间存在权限窗口。 */
    public Map<Long,UserState> lockUsers(Connection c,long actorId,long targetId) throws SQLException {
        Map<Long,UserState> result=new HashMap<>();
        try(PreparedStatement s=c.prepareStatement("SELECT id,role,enabled,deleted FROM sys_user WHERE id IN (?,?) ORDER BY id FOR UPDATE")){
            s.setLong(1,actorId);s.setLong(2,targetId);
            try(ResultSet rows=s.executeQuery()){while(rows.next())result.put(rows.getLong("id"),new UserState(rows.getString("role"),rows.getBoolean("enabled"),rows.getBoolean("deleted")));}
        }
        return result;
    }
    public record UserState(String role,boolean enabled,boolean deleted) { }
    public void updateReview(Connection c,long readerId,String status,String note) throws SQLException {
        try(PreparedStatement s=c.prepareStatement("UPDATE reader SET approval_status=?,approval_note=? WHERE id=?")){
            s.setString(1,status);s.setString(2,note);s.setLong(3,readerId);s.executeUpdate();
        }
    }
    /** 配套逻辑删除/恢复；不改密码、角色、姓名、额度或历史。 */
    public void updateStatus(Connection c,ReaderAccountView target,boolean enabled,boolean readerEnabled,boolean deleted,String status,String note) throws SQLException {
        try(PreparedStatement s=c.prepareStatement("UPDATE sys_user SET enabled=?,deleted=? WHERE id=? AND role='READER'")){
            s.setBoolean(1,enabled&&!deleted);s.setBoolean(2,deleted);s.setLong(3,target.getUserId());s.executeUpdate();
        }
        try(PreparedStatement s=c.prepareStatement("UPDATE reader SET enabled=?,deleted=?,approval_status=?,approval_note=? WHERE id=?")){
            s.setBoolean(1,readerEnabled&&!deleted);s.setBoolean(2,deleted);s.setString(3,status);s.setString(4,note);s.setLong(5,target.getReaderId());s.executeUpdate();
        }
    }
    public PageResult<ReaderAccountView> list(Connection c,PageQuery page,String status,String deleted,String keyword) throws SQLException {
        StringBuilder where=new StringBuilder(" WHERE u.role='READER'");List<String> values=new ArrayList<>();
        if(!"all".equals(deleted)){where.append(" AND u.deleted=? AND r.deleted=?");values.add("true".equals(deleted)?"1":"0");values.add("true".equals(deleted)?"1":"0");}
        if(status!=null&&!status.isEmpty()){where.append(" AND r.approval_status=?");values.add(status);}
        if(keyword!=null&&!keyword.isEmpty()){
            where.append(" AND (u.username LIKE ? ESCAPE '!' OR r.name LIKE ? ESCAPE '!' OR r.reader_no LIKE ? ESCAPE '!')");
            String pattern="%"+keyword.replace("!","!!").replace("%","!%").replace("_","!_")+"%";
            values.add(pattern);values.add(pattern);values.add(pattern);
        }
        long count;
        try(PreparedStatement s=c.prepareStatement("SELECT COUNT(*)"+JOIN+where)){bind(s,values);try(ResultSet rows=s.executeQuery()){rows.next();count=rows.getLong(1);}}
        List<ReaderAccountView> items=new ArrayList<>();
        try(PreparedStatement s=c.prepareStatement("SELECT "+COLUMNS+JOIN+where+" ORDER BY u.id DESC LIMIT ? OFFSET ?")){
            bind(s,values);s.setInt(values.size()+1,page.getPageSize());s.setLong(values.size()+2,page.getOffset());
            try(ResultSet rows=s.executeQuery()){while(rows.next())items.add(view(rows));}
        }
        return new PageResult<>(page,count,items);
    }
    private void bind(PreparedStatement s,List<String> values)throws SQLException{for(int i=0;i<values.size();i++)s.setString(i+1,values.get(i));}
    private ReaderAccountView view(ResultSet r)throws SQLException{
        return new ReaderAccountView(r.getLong("user_id"),r.getLong("reader_id"),r.getString("username"),r.getString("reader_no"),r.getString("name"),r.getString("approval_status"),r.getString("approval_note"),r.getBoolean("enabled"),r.getBoolean("reader_enabled"),r.getBoolean("deleted"));
    }
}
