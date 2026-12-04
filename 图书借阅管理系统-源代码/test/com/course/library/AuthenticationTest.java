package com.course.library;

import com.course.library.util.PasswordUtil;
import org.junit.Test;
import java.util.Map;
import static org.junit.Assert.*;

/** 认证边界回归：防止弱口令哈希、登录误用注册长度、空白密码被trim或开放回跳。 */
public class AuthenticationTest {
    private Class<?> implementation(String name) {
        try { return Class.forName("com.course.library." + name); }
        catch (ClassNotFoundException ex) { throw new AssertionError("Missing authentication behavior: " + name, ex); }
    }
    private PasswordUtil passwords() throws Exception {
        return (PasswordUtil) implementation("util.BCryptPasswordUtil").getConstructor().newInstance();
    }
    @SuppressWarnings("unchecked")
    private Map<String,String> errors(String name, String password) throws Exception {
        return (Map<String,String>) implementation("util.LoginValidation")
            .getMethod("errors", String.class, String.class).invoke(null, name, password);
    }
    @Test public void bcryptUsesIndependentSaltsAndRejectsWrongPassword() throws Exception {
        PasswordUtil util=passwords();
        String input="test-only-"+java.util.UUID.randomUUID();
        String a=util.hash(input),b=util.hash(input);
        assertTrue(a.startsWith("$2a$10$")); assertNotEquals(a,b);
        assertTrue(util.verify(input,a)); assertFalse(util.verify(input+"x",a));
    }
    @Test public void malformedHashesNeverAuthenticateOrLeakParserErrors() throws Exception {
        PasswordUtil util=passwords();
        for(String hash:new String[]{"", "plain-text", "$2a$99$invalid"}) assertFalse(util.verify("example",hash));
        assertFalse(util.verify(null,null));
    }
    @Test public void passwordWhitespaceIsSignificant() throws Exception {
        PasswordUtil util=passwords();String value=" "+java.util.UUID.randomUUID()+" ";
        String hash=util.hash(value);assertTrue(util.verify(value,hash));assertFalse(util.verify(value.trim(),hash));
    }
    @Test public void loginAcceptsLegacyShortPasswordsButRejectsEmptyAndNonAscii() throws Exception {
        assertTrue(errors("reader0001","a").isEmpty());
        assertTrue(errors("reader0001"," ").isEmpty());
        assertTrue(errors("reader0001","").containsKey("password"));
        assertTrue(errors("reader0001","中").containsKey("password"));
        assertTrue(errors("reader0001","x".repeat(65)).containsKey("password"));
    }
    @Test public void usernameValidationRejectsInjectionAndHonorsBounds() throws Exception {
        assertTrue(errors("abcd","x").isEmpty());assertTrue(errors("a".repeat(50),"x").isEmpty());
        for(String name:new String[]{"", "abc", "a".repeat(51),"' OR 1=1 --","用户名"})
            assertTrue(errors(name,"x").containsKey("username"));
    }
    @Test public void redirectCannotCrossRolesOrLeaveTheApplication() throws Exception {
        Class<?> type=implementation("util.LoginValidation");
        var method=type.getMethod("destination",String.class,com.course.library.entity.Role.class);
        var admin=com.course.library.entity.Role.ADMIN;var reader=com.course.library.entity.Role.READER;
        for(String target:new String[]{"https://evil.invalid","//evil.invalid","/reader/borrows?x=1","/admin/stats"})
            assertEquals("/reader/borrows",method.invoke(null,target,reader));
        assertEquals("/admin/stats",method.invoke(null,"/reader/borrows",admin));
        assertEquals("/books",method.invoke(null,"/books",reader));
        assertEquals("/admin/stats",method.invoke(null,null,admin));
    }
}
