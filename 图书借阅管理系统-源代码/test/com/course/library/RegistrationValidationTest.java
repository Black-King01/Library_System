package com.course.library;

import org.junit.Test;
import java.util.Map;
import static org.junit.Assert.*;

/** 注册规则必须区别于登录，并正确处理Unicode字符数和审核原因。 */
public class RegistrationValidationTest {
    private Class<?> rules() {
        try { return Class.forName("com.course.library.util.AccountValidation"); }
        catch (ClassNotFoundException ex) { throw new AssertionError("Registration validation is not implemented",ex); }
    }
    @SuppressWarnings("unchecked") private Map<String,String> errors(String u,String p,String n) throws Exception {
        return (Map<String,String>)rules().getMethod("registrationErrors",String.class,String.class,String.class).invoke(null,u,p,n);
    }
    @Test public void registrationRejectsShortPasswordsThatLoginWouldAccept() throws Exception {
        assertTrue(errors("reader_new","1234567","张三").containsKey("password"));
        assertTrue(errors("reader_new","12345678","张三").isEmpty());
        assertTrue(errors("reader_new","x".repeat(64),"张三").isEmpty());
        assertTrue(errors("reader_new","x".repeat(65),"张三").containsKey("password"));
    }
    @Test public void namesUseUnicodeCodePointsAndRejectBlank() throws Exception {
        assertTrue(errors("reader_new","12345678","😀".repeat(50)).isEmpty());
        assertTrue(errors("reader_new","12345678","😀".repeat(51)).containsKey("name"));
        assertTrue(errors("reader_new","12345678"," ").containsKey("name"));
    }
    @Test public void registrationRejectsIllegalUsernameAndNonAsciiPasswords() throws Exception {
        assertTrue(errors("a' OR 1=1","12345678","李四").containsKey("username"));
        assertTrue(errors("reader_new","密码不可用abc","李四").containsKey("password"));
        assertTrue(errors("reader_new","        ","李四").isEmpty());
    }
    @Test public void rejectedReviewRequiresNonBlankReason() throws Exception {
        var method=rules().getMethod("reviewError",String.class,String.class,boolean.class);
        assertNotNull(method.invoke(null,"REJECTED"," ",false));
        assertNull(method.invoke(null,"REJECTED","请补充姓名",false));
        assertNotNull(method.invoke(null,"PENDING","",false));
        assertNull(method.invoke(null,"PENDING","",true));
        assertNotNull(method.invoke(null,"ADMIN","",true));
        assertNotNull(method.invoke(null,"APPROVED","字".repeat(201),true));
    }
}
