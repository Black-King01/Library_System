package com.course.library.service;

import com.course.library.dao.JdbcAuthDao;
import com.course.library.dto.SessionPrincipal;
import com.course.library.util.*;
import java.sql.*;
import java.util.Optional;

/** 认证及注册入口；读者状态事务由ReaderAccountService负责。 */
public final class JdbcLoginService implements AuthService, UserService {
    private final JdbcUtil jdbc;
    private final JdbcAuthDao accounts = new JdbcAuthDao();
    private final PasswordUtil passwords = new BCryptPasswordUtil();
    private final String dummyHash;
    public JdbcLoginService(JdbcUtil jdbc) {
        this.jdbc=java.util.Objects.requireNonNull(jdbc);
        this.dummyHash=passwords.hash(CsrfUtil.newToken());
    }
    /** @return 真实认证成功的登录摘要 @throws AuthenticationFailure 凭据或账号状态无效 */
    @Override public SessionPrincipal login(String username, String password) {
        if (!LoginValidation.errors(username,password).isEmpty()) throw new IllegalArgumentException("Invalid login fields");
        try (Connection connection=jdbc.openConnection()) {
            connection.setReadOnly(true);
            var account=accounts.findByUsername(connection,username);
            boolean matched=passwords.verify(password,account.map(JdbcAuthDao.Account::passwordHash).orElse(dummyHash));
            if (!matched || account.isEmpty() || !account.get().active()) throw new AuthenticationFailure();
            // BCrypt计算后再次读取，避免使用计算前已停用/删除的账号快照。
            return accounts.findActivePrincipal(connection,account.get().id()).orElseThrow(AuthenticationFailure::new);
        } catch (SQLException ex) { throw unavailable(ex); }
    }
    /** @return 每次受保护访问时读取的最新账号摘要；不信任登录时的角色缓存。 */
    @Override public Optional<SessionPrincipal> findActivePrincipal(long userId) {
        if (userId<=0) return Optional.empty();
        try (Connection connection=jdbc.openConnection()) {
            connection.setReadOnly(true);
            return accounts.findActivePrincipal(connection,userId);
        } catch (SQLException ex) { throw unavailable(ex); }
    }
    /** 启动时只读确认目标库已完成规则初始化，不自动建表或写入。 */
    public void verifyDatabase() throws SQLException {
        try (Connection connection=jdbc.openConnection()) {
            connection.setReadOnly(true);
            try (PreparedStatement statement=connection.prepareStatement("SELECT id FROM borrow_rule WHERE id=1");
                 ResultSet rows=statement.executeQuery()) {
                if (!rows.next()) throw new SQLException("Missing initial rule", "02000");
            }
        }
    }
    private IllegalStateException unavailable(SQLException ex) {
        // JDBC异常message可能包含连接细节；日志只保留SQLState和厂商错误码。
        org.slf4j.LoggerFactory.getLogger(JdbcLoginService.class)
            .error("Authentication database failure; SQLState={}, errorCode={}",ex.getSQLState(),ex.getErrorCode());
        return new IllegalStateException("Authentication service unavailable");
    }
    @Override public long register(String username,String password,String name) {
        return new ReaderAccountService(jdbc).register(username,password,name);
    }
    @Override public long save(SessionPrincipal actor,Long userId,String username,String password,String name,boolean enabled) {
        throw new UnsupportedOperationException("User maintenance is not implemented");
    }
    @Override public void delete(SessionPrincipal actor,long userId) {
        throw new UnsupportedOperationException("User maintenance is not implemented");
    }
}
