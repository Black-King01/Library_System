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
        // Tomcat可能在Web应用部署前初始化DriverManager，其SPI扫描看不到WEB-INF/lib。
        // 由本应用类加载器显式初始化驱动，避免IDE部署时报No suitable driver。
        try { Class.forName("com.mysql.cj.jdbc.Driver",true,JdbcUtil.class.getClassLoader()); }
        catch (ClassNotFoundException exception) {
            throw new SQLException("MySQL JDBC driver is missing from the application runtime", "08001");
        }
        java.util.Properties options=new java.util.Properties();
        options.setProperty("user",config.getRequired("db.username"));
        options.setProperty("password",config.getValue("db.password"));
        options.setProperty("connectTimeout","5000");
        options.setProperty("socketTimeout","10000");
        return DriverManager.getConnection(url,options);
    }
}
