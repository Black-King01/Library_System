package com.course.library.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Objects;

/** JDBC短连接工厂；不自动提交业务事务，不连接或改写数据库结构。 */
public final class JdbcUtil {
    private final AppConfig config;
    public JdbcUtil(AppConfig config) { this.config = Objects.requireNonNull(config); }
    public Connection openConnection() throws SQLException {
        String url = config.getRequired("db.url");
        if (!url.startsWith("jdbc:mysql:")) throw new IllegalArgumentException("Expected MySQL JDBC URL");
        return DriverManager.getConnection(url, config.getRequired("db.username"), config.getValue("db.password"));
    }
}
