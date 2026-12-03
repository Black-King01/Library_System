package com.course.library;

import com.course.library.dto.ApiResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mysql.cj.jdbc.Driver;
import org.junit.Test;
import org.mindrot.jbcrypt.BCrypt;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.Assert.*;

/** 验证实际JAR在JDK17下能协作；不连接数据库，不替代后续业务与事务测试。 */
public final class DependencySmokeTest {
    @Test
    public void bcryptVerifiesPasswordsAndUsesIndependentSalts() {
        String first = BCrypt.hashpw("dependency-test-only", BCrypt.gensalt(4));
        String second = BCrypt.hashpw("dependency-test-only", BCrypt.gensalt(4));
        assertNotEquals(first, second);
        assertTrue(BCrypt.checkpw("dependency-test-only", first));
        assertFalse(BCrypt.checkpw("different-password", first));
    }

    @Test
    public void jdbcDriverRecognizesMysqlWithoutOpeningConnection() throws Exception {
        Driver driver = new Driver();
        assertTrue(driver.acceptsURL("jdbc:mysql://127.0.0.1:3308/library_db"));
        assertFalse(driver.acceptsURL("jdbc:postgresql://127.0.0.1/library_db"));
    }

    @Test
    public void jstlIncludesCoreTagLibraryDescriptor() throws Exception {
        try (InputStream stream = getClass().getClassLoader().getResourceAsStream("META-INF/c.tld")) {
            assertNotNull("The JSTL implementation must include its TLD", stream);
            String descriptor = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(descriptor.contains("http://java.sun.com/jsp/jstl/core"));
            assertTrue(descriptor.contains("org.apache.taglibs.standard"));
        }
    }

    @Test
    public void jacksonAndHamcrestPreserveResponseContract() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        String json = mapper.writeValueAsString(ApiResponse.success(Map.of("title", "中文图书")));
        assertThat(mapper.readTree(json).get("code").asText(), is("OK"));
        assertThat(mapper.readTree(json).get("data").get("title").asText(), is("中文图书"));
        assertTrue(mapper.readTree(mapper.writeValueAsString(ApiResponse.error("CONFLICT", "冲突"))).get("data").isNull());
    }

    @Test
    public void slf4jUsesLogbackAndWritesExternalLog() {
        assertEquals("ch.qos.logback.classic.LoggerContext", LoggerFactory.getILoggerFactory().getClass().getName());
        LoggerFactory.getLogger(DependencySmokeTest.class).info("Dependency compatibility check completed");
        assertTrue(Files.isRegularFile(Path.of(System.getProperty("library.log.dir"), "library.log")));
    }
}
