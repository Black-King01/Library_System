package com.course.library.listener;

import com.course.library.util.AppConfig;
import javax.servlet.*;
import java.nio.file.*;

/** 骨架启动：校验外置配置与目录、初始化日志；不自动建库、迁移或连接数据库。 */
public final class AppStartupListener implements ServletContextListener {
    @Override public void contextInitialized(ServletContextEvent event) {
        try {
            String location = System.getProperty("library.config");
            if (location == null || location.isBlank()) throw new IllegalArgumentException("Missing library.config");
            AppConfig config = AppConfig.load(Path.of(location));
            for (String name : new String[]{"logs", "data/covers", "temp", "backups"}) {
                Path directory = config.getRuntimeRoot().resolve(name);
                Files.createDirectories(directory);
                if (!Files.isWritable(directory)) throw new IllegalStateException("Runtime directory is not writable");
            }
            System.setProperty("library.log.dir", config.getRuntimeRoot().resolve("logs").toString());
            event.getServletContext().setAttribute(AppConfig.class.getName(), config);
            org.slf4j.LoggerFactory.getLogger(AppStartupListener.class).info("Skeleton started; business services are not enabled");
        } catch (Exception exception) {
            // 不附加可能包含私有路径或凭据的原始配置内容。
            event.getServletContext().log("Skeleton startup failed: verify library.config and runtime.root");
            throw new IllegalStateException("Invalid external configuration or runtime directory");
        }
    }
}
