package com.course.library.listener;

import com.course.library.util.AppConfig;
import com.course.library.util.JdbcUtil;
import com.course.library.service.*;
import javax.servlet.*;
import java.nio.file.*;

/** 校验外置配置、运行目录及初始化规则；注入认证服务，不自动建库或写数据库。 */
public final class AppStartupListener implements ServletContextListener {
    @Override public void contextInitialized(ServletContextEvent event) {
        try {
            String location = System.getProperty("library.config");
            if (location == null || location.isBlank()) throw new IllegalArgumentException("Missing library.config");
            AppConfig config = AppConfig.load(Path.of(location));
            config.getRequired("db.url");
            config.getRequired("db.username");
            config.getValue("db.password");
            for (String name : new String[]{"logs", "data/covers", "temp", "backups"}) {
                Path directory = config.getRuntimeRoot().resolve(name);
                Files.createDirectories(directory);
                if (!Files.isWritable(directory)) throw new IllegalStateException("Runtime directory is not writable");
            }
            System.setProperty("library.log.dir", config.getRuntimeRoot().resolve("logs").toString());
            event.getServletContext().setAttribute(AppConfig.class.getName(), config);
            JdbcLoginService login = new JdbcLoginService(new JdbcUtil(config));
            login.verifyDatabase();
            event.getServletContext().setAttribute(AuthService.class.getName(), login);
            event.getServletContext().setAttribute(UserService.class.getName(), login);
            event.getServletContext().setAttribute(ReaderAccountService.class.getName(),new ReaderAccountService(new JdbcUtil(config)));
            event.getServletContext().setAttribute(JdbcBookService.class.getName(),new JdbcBookService(new JdbcUtil(config)));
            event.getServletContext().setAttribute(JdbcCategoryService.class.getName(),new JdbcCategoryService(new JdbcUtil(config)));
            event.getServletContext().setAttribute(StatsService.class.getName(),new JdbcStatsService(new JdbcUtil(config)));
            event.getServletContext().setAttribute(BorrowService.class.getName(),new JdbcBorrowService(new JdbcUtil(config)));
            event.getServletContext().setAttribute(RuleService.class.getName(),new JdbcRuleService(new JdbcUtil(config)));
            org.slf4j.LoggerFactory.getLogger(AppStartupListener.class).info("Authentication services started; database checked read-only");
        } catch (Exception exception) {
            // 不附加可能包含私有路径或凭据的原始配置内容。
            event.getServletContext().log("Startup failed: verify external configuration, database connectivity and initial rule");
            if (exception instanceof java.sql.SQLException sql) {
                event.getServletContext().log("Database startup failure: SQLState="+sql.getSQLState()+", errorCode="+sql.getErrorCode());
            }
            throw new IllegalStateException("Invalid external configuration or runtime directory");
        }
    }
}
