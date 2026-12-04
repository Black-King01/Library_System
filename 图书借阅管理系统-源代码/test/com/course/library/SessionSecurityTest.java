package com.course.library;

import com.course.library.dto.SessionPrincipal;
import com.course.library.entity.Role;
import com.course.library.filter.LoginFilter;
import com.course.library.filter.RoleFilter;
import com.course.library.service.*;
import com.course.library.servlet.AuthServlet;
import com.course.library.util.CsrfUtil;
import org.junit.Test;
import javax.servlet.*;
import javax.servlet.http.*;
import java.io.*;
import java.lang.reflect.*;
import java.util.*;
import static org.junit.Assert.*;

/** 只替代Servlet容器及外部账号读取，执行真实控制器与Filter的安全分支。 */
public class SessionSecurityTest {
    @Test public void disabledAccountCannotReuseAnOldAuthenticatedSession() throws Exception {
        Web web=new Web("GET","/reader/borrows");
        web.session.put("principal",new SessionPrincipal(4,"reader0001",Role.READER));
        web.context.put(UserService.class.getName(),users(Optional.empty(),false));
        new LoginFilter().doFilter(web.request,web.response,(request,response)->web.chained=true);
        assertFalse(web.chained);assertTrue(web.invalidated);assertEquals(302,web.status);
        assertEquals("/library/login",web.headers.get("Location"));
    }
    @Test public void refreshedRoleOverridesTheSessionRole() throws Exception {
        Web web=new Web("GET","/admin/stats");
        web.session.put("principal",new SessionPrincipal(4,"reader0001",Role.ADMIN));
        web.context.put(UserService.class.getName(),users(Optional.of(new SessionPrincipal(4,"reader0001",Role.READER)),false));
        new LoginFilter().doFilter(web.request,web.response,(request,response)->web.chained=true);
        assertTrue(web.chained);
        assertEquals(Role.READER,((SessionPrincipal)web.attributes.get("principal")).getRole());
        assertEquals(Role.READER,((SessionPrincipal)web.session.get("principal")).getRole());
    }
    @Test public void databaseFailureDoesNotPassThroughTheAuthenticationFilter() throws Exception {
        Web web=new Web("GET","/api/books");
        web.session.put("principal",new SessionPrincipal(4,"reader0001",Role.READER));
        web.context.put(UserService.class.getName(),users(Optional.empty(),true));
        new LoginFilter().doFilter(web.request,web.response,(request,response)->web.chained=true);
        assertFalse(web.chained);assertEquals(500,web.status);
        assertTrue(web.output.toString().contains("INTERNAL_ERROR"));
        assertFalse(web.output.toString().contains("private-database-detail"));
    }
    @Test public void wrongRoleHtmlRequestReturnsToCurrentRoleWorkspaceWithExplanation() throws Exception {
        Web readerWeb=new Web("GET","/admin/stats");
        readerWeb.attributes.put("principal",new SessionPrincipal(7,"reader0001",Role.READER));
        new RoleFilter().doFilter(readerWeb.request,readerWeb.response,(request,response)->readerWeb.chained=true);
        assertFalse(readerWeb.chained);assertEquals(302,readerWeb.status);
        assertEquals("/library/reader/borrows",readerWeb.headers.get("Location"));
        assertEquals("当前会话已切换为读者账号，已返回读者中心。",readerWeb.session.get("flash"));

        Web adminWeb=new Web("GET","/reader/borrows");
        adminWeb.attributes.put("principal",new SessionPrincipal(8,"admin",Role.ADMIN));
        new RoleFilter().doFilter(adminWeb.request,adminWeb.response,(request,response)->adminWeb.chained=true);
        assertFalse(adminWeb.chained);assertEquals(302,adminWeb.status);
        assertEquals("/library/admin/stats",adminWeb.headers.get("Location"));
        assertEquals("当前会话已切换为管理员账号，已返回管理工作台。",adminWeb.session.get("flash"));
    }
    @Test public void wrongRoleApiRequestKeepsJson403AndDoesNotRedirect() throws Exception {
        Web web=new Web("GET","/api/admin/stats");
        web.attributes.put("principal",new SessionPrincipal(7,"reader0001",Role.READER));
        new RoleFilter().doFilter(web.request,web.response,(request,response)->web.chained=true);
        assertFalse(web.chained);assertEquals(403,web.status);assertFalse(web.headers.containsKey("Location"));
    }
    @Test public void successfulLoginRotatesIdentityTokenAndClearsAnonymousAttributes() throws Exception {
        Web web=new Web("POST","/login");String old=CsrfUtil.newToken();
        web.session.put("csrfToken",old);web.session.put("untrusted","anonymous-state");
        web.parameters.put("csrfToken",new String[]{old});web.parameters.put("username",new String[]{" reader0001 "});
        web.parameters.put("password",new String[]{"test-value"});web.parameters.put("redirect",new String[]{"//evil.invalid"});
        web.context.put(AuthService.class.getName(),new AuthService() {
            public long register(String a,String b,String c) { throw new AssertionError(); }
            public SessionPrincipal login(String name,String password) {
                assertEquals("reader0001",name);return new SessionPrincipal(4,name,Role.READER);
            }
        });
        AuthServlet servlet=new AuthServlet();servlet.init(web.config);
        servlet.service((ServletRequest)web.request,(ServletResponse)web.response);
        assertEquals(303,web.status);assertTrue(web.rotated);
        assertEquals("/library/reader/borrows",web.headers.get("Location"));
        assertNotEquals(old,web.session.get("csrfToken"));assertFalse(web.session.containsKey("untrusted"));
        assertEquals(1800,web.timeout);assertTrue(web.session.get("principal") instanceof SessionPrincipal);
    }
    @Test public void backendExceptionKeepsLoginFormAndDoesNotExposeItsMessage() throws Exception {
        Web web=new Web("POST","/login");String token=CsrfUtil.newToken();
        web.session.put("csrfToken",token);web.parameters.put("csrfToken",new String[]{token});
        web.parameters.put("username",new String[]{"reader0001"});web.parameters.put("password",new String[]{"test-value"});
        web.context.put(AuthService.class.getName(),new AuthService() {
            public long register(String a,String b,String c) { throw new AssertionError(); }
            public SessionPrincipal login(String a,String b) { throw new IllegalStateException("private-database-detail"); }
        });
        AuthServlet servlet=new AuthServlet();servlet.init(web.config);
        servlet.service((ServletRequest)web.request,(ServletResponse)web.response);
        assertEquals(500,web.status);assertEquals("/WEB-INF/views/auth/login.jsp",web.forwarded);
        assertFalse(web.attributes.toString().contains("private-database-detail"));
        assertFalse(web.attributes.containsKey("password"));assertFalse(web.session.containsKey("principal"));
    }
    private UserService users(Optional<SessionPrincipal> current,boolean fail) {
        return new UserService() {
            public Optional<SessionPrincipal> findActivePrincipal(long id) {
                if(fail) throw new IllegalStateException("private-database-detail");return current;
            }
            public long save(SessionPrincipal a,Long b,String c,String d,String e,boolean f) { throw new AssertionError(); }
            public void delete(SessionPrincipal a,long b) { throw new AssertionError(); }
        };
    }
    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> type,InvocationHandler handler) {
        return (T)Proxy.newProxyInstance(type.getClassLoader(),new Class<?>[]{type},handler);
    }
    /** Servlet对象替身只实现本测试会用的容器行为；不是生产测试开关。 */
    private static final class Web {
        final Map<String,Object> session=new HashMap<>(),attributes=new HashMap<>(),context=new HashMap<>();
        final Map<String,String[]> parameters=new HashMap<>();final Map<String,String> headers=new HashMap<>();
        final StringWriter output=new StringWriter();
        boolean invalidated,chained,rotated;int status=200,timeout;String forwarded;
        final HttpServletRequest request;final HttpServletResponse response;final ServletConfig config;
        Web(String method,String path) {
            HttpSession httpSession=proxy(HttpSession.class,(p,m,a)->switch(m.getName()) {
                case "getAttribute" -> session.get(a[0]);
                case "setAttribute" -> {session.put((String)a[0],a[1]);yield null;}
                case "removeAttribute" -> {session.remove(a[0]);yield null;}
                case "getAttributeNames" -> Collections.enumeration(session.keySet());
                case "setMaxInactiveInterval" -> {timeout=(int)a[0];yield null;}
                case "invalidate" -> {invalidated=true;session.clear();yield null;}
                default -> null;
            });
            ServletContext servletContext=proxy(ServletContext.class,(p,m,a)->m.getName().equals("getAttribute")?context.get(a[0]):null);
            config=proxy(ServletConfig.class,(p,m,a)->m.getName().equals("getServletContext")?servletContext:null);
            request=proxy(HttpServletRequest.class,(p,m,a)->switch(m.getName()) {
                case "getMethod" -> method;
                case "getServletPath" -> path;
                case "getPathInfo" -> null;
                case "getContextPath" -> "/library";
                case "getContentType" -> "application/x-www-form-urlencoded";
                case "getSession" -> httpSession;
                case "getServletContext" -> servletContext;
                case "getAttribute" -> attributes.get(a[0]);
                case "setAttribute" -> {attributes.put((String)a[0],a[1]);yield null;}
                case "getParameterMap" -> parameters;
                case "getParameterValues" -> parameters.get(a[0]);
                case "getParameter" -> parameters.containsKey(a[0])?parameters.get(a[0])[0]:null;
                case "changeSessionId" -> {rotated=true;yield "rotated-test-session";}
                case "getRequestDispatcher" -> {
                    String location=(String)a[0];
                    yield proxy(RequestDispatcher.class,(dp,dm,da)->{forwarded=location;return null;});
                }
                default -> null;
            });
            response=proxy(HttpServletResponse.class,(p,m,a)->switch(m.getName()) {
                case "setStatus" -> {status=(int)a[0];yield null;}
                case "setHeader" -> {headers.put((String)a[0],(String)a[1]);yield null;}
                case "sendRedirect" -> {status=302;headers.put("Location",(String)a[0]);yield null;}
                case "getWriter" -> new PrintWriter(output);
                default -> null;
            });
        }
    }
}
