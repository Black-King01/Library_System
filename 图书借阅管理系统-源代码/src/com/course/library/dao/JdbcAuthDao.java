package com.course.library.dao;

import com.course.library.dto.SessionPrincipal;
import com.course.library.entity.Role;
import java.sql.*;
import java.util.Optional;

/** 认证只读查询；连接由Service持有，全部条件使用PreparedStatement。 */
public final class JdbcAuthDao {
    /** 仅在Service内短暂使用；禁止放入Session、日志或页面。 */
    public record Account(long id, String username, String passwordHash, Role role, boolean active) { }

    private static final String COLUMNS = "u.id,u.username,u.password_hash,u.role,u.enabled,u.deleted,"
        + "r.id AS reader_id,r.deleted AS reader_deleted";

    /** @param connection Service所有的连接 @param username 规范化登录名 @return 包含内部校验哈希的账号 */
    public Optional<Account> findByUsername(Connection connection, String username) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM sys_user u LEFT JOIN reader r ON r.user_id=u.id WHERE u.username=?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(account(rows)) : Optional.empty();
            }
        }
    }

    /** @return 最新可登录摘要；读者待审/拒绝/档案停用不阻断登录，档案缺失或删除拒绝。 */
    public Optional<SessionPrincipal> findActivePrincipal(Connection connection, long userId) throws SQLException {
        return findActivePrincipal(connection,userId,false);
    }
    /** 写事务在业务对象之前锁定操作者，防止停用/角色变化与更新之间的权限窗口。 */
    public Optional<SessionPrincipal> findActivePrincipal(Connection connection, long userId, boolean lock) throws SQLException {
        String sql = "SELECT u.id,u.username,u.role FROM sys_user u LEFT JOIN reader r ON r.user_id=u.id "
            + "WHERE u.id=? AND u.enabled=1 AND u.deleted=0 "
            + "AND (u.role='ADMIN' OR (u.role='READER' AND r.id IS NOT NULL AND r.deleted=0))"+(lock?" FOR UPDATE":"");
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) return Optional.empty();
                return Optional.of(new SessionPrincipal(rows.getLong("id"),rows.getString("username"),role(rows.getString("role"))));
            }
        }
    }
    private Account account(ResultSet rows) throws SQLException {
        Role role=role(rows.getString("role"));
        boolean active=rows.getBoolean("enabled") && !rows.getBoolean("deleted")
            && (role==Role.ADMIN || (rows.getObject("reader_id")!=null && !rows.getBoolean("reader_deleted")));
        return new Account(rows.getLong("id"),rows.getString("username"),rows.getString("password_hash"),role,active);
    }
    private Role role(String role) throws SQLException {
        try { return Role.valueOf(role); }
        catch (IllegalArgumentException | NullPointerException ex) { throw new SQLException("Invalid account role", "22000"); }
    }
}
