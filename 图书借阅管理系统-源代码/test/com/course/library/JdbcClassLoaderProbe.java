package com.course.library;

import com.course.library.util.AppConfig;
import com.course.library.util.JdbcUtil;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.*;

/** 独立JVM类加载回归；只尝试本机未监听端口，不使用数据库账号或实际数据。 */
public final class JdbcClassLoaderProbe {
    public static void main(String[] args) throws Exception {
        // 父加载器没有Connector/J，模拟Tomcat的JRE内存泄露预防监听器预加载JDBC。
        DriverManager.getDrivers();
        URL tests=JdbcClassLoaderProbe.class.getProtectionDomain().getCodeSource().getLocation();
        try (URLClassLoader application=new URLClassLoader(new URL[]{new URL(args[0]),new URL(args[1]),tests},ClassLoader.getPlatformClassLoader())) {
            Thread.currentThread().setContextClassLoader(application);
            try {
                application.loadClass("com.course.library.JdbcClassLoaderProbe$ApplicationProbe").getMethod("run").invoke(null);
            } catch (java.lang.reflect.InvocationTargetException ex) {
                throw new AssertionError("Application driver probe failed",ex.getCause());
            }
        }
    }
    public static final class ApplicationProbe {
        public static void run() throws Exception {
            // 启动器把java.io.tmpdir限制到Git忽略的工作区构建目录。
            Path directory=Path.of(System.getProperty("java.io.tmpdir"));
            Path config=Files.createTempFile(directory,"jdbc-loader-",".properties");
            Files.writeString(config,"runtime.root="+directory.toAbsolutePath().toString().replace('\\','/')
                +"\ndb.url=jdbc:mysql://127.0.0.1:1/library_db?connectTimeout=200&socketTimeout=200"
                +"\ndb.username=unused_probe\ndb.password=\n",StandardCharsets.UTF_8);
            JdbcUtil jdbc=new JdbcUtil(AppConfig.load(config));
            try (Connection ignored=jdbc.openConnection()) { }
            catch (SQLException expected) {
                // 连接被拒绝可以接受；驱动未注册则下面getDriver会失败。
            }
            DriverManager.getDriver("jdbc:mysql://127.0.0.1:1/library_db");
        }
    }
}
