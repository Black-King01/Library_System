package com.course.library;

import com.course.library.util.JdbcUtil;
import org.junit.Test;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import static org.junit.Assert.*;

/** 重现IDE/Tomcat先初始化DriverManager、后加载Web应用JDBC驱动的顺序。 */
public final class JdbcClassLoaderTest {
    @Test public void webApplicationLoadsItsDriverAfterContainerInitializedDriverManager() throws Exception {
        String java=Path.of(System.getProperty("java.home"),"bin","java.exe").toString();
        String testClasses=Path.of(getClass().getProtectionDomain().getCodeSource().getLocation().toURI()).toString();
        String classes=JdbcUtil.class.getProtectionDomain().getCodeSource().getLocation().toExternalForm();
        String connector=com.mysql.cj.jdbc.Driver.class.getProtectionDomain().getCodeSource().getLocation().toExternalForm();
        Process process=new ProcessBuilder(java,"-Dfile.encoding=UTF-8","-Djava.io.tmpdir="+Path.of(testClasses).getParent(),
            "-cp",testClasses,"com.course.library.JdbcClassLoaderProbe",classes,connector).redirectErrorStream(true).start();
        assertTrue("Driver probe must finish",process.waitFor(15,TimeUnit.SECONDS));
        String output=new String(process.getInputStream().readAllBytes(),StandardCharsets.UTF_8);
        assertEquals("Application-local JDBC driver unavailable after parent initialization: "+output,0,process.exitValue());
    }
}
