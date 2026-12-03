package com.course.library.util;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Properties;

/** 外置UTF-8配置；不提供默认数据库用户，不输出凭据。 */
public final class AppConfig {
    private final Properties values;
    private final Path runtimeRoot;
    private AppConfig(Properties values) {
        this.values = values;
        Path path = Path.of(getRequired("runtime.root"));
        if (!path.isAbsolute()) throw new IllegalArgumentException("runtime.root must be absolute");
        this.runtimeRoot = path.toAbsolutePath().normalize();
    }
    public static AppConfig load(Path file) throws IOException {
        Properties values = new Properties();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) { values.load(reader); }
        return new AppConfig(values);
    }
    public String getValue(String key) {
        String value = values.getProperty(key);
        if (value == null) throw new IllegalArgumentException("Required configuration is missing: " + key);
        return value;
    }
    public String getRequired(String key) {
        String value = getValue(key);
        if (value.isBlank()) throw new IllegalArgumentException("Required configuration is blank: " + key);
        return value;
    }
    public Path getRuntimeRoot() { return runtimeRoot; }
}
