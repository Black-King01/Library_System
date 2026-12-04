package com.course.library.servlet;

import com.course.library.util.*;
import com.course.library.dto.SessionPrincipal;
import com.course.library.service.*;
import javax.servlet.ServletException;
import javax.servlet.http.*;
import java.io.IOException;
import java.util.*;

/** 登录/退出入口；字段、CSRF和页面反馈在控制器，认证读取由Service负责。 */
public final class AuthServlet extends HttpServlet {
    @Override protected void service(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!HttpResponses.validateMethod(request, response)) return;
        String path = HttpResponses.path(request);
        response.setHeader("Cache-Control", "no-store");
        if (request.getMethod().equals("GET")) {
            ensureToken(request);
            if (path.equals("/register")) {
                try { parameters(request,Set.of()); }
                catch(IllegalArgumentException ex){response.setStatus(400);request.setAttribute("message","请求参数不合法");}
                request.getRequestDispatcher("/WEB-INF/views/auth/register.jsp").forward(request,response);
            } else {
                try {
                    parameters(request,Set.of("redirect"));
                    request.setAttribute("redirect",LoginValidation.safeRedirect(request.getParameter("redirect")));
                    Object value=request.getSession().getAttribute("flash");
                    if (value instanceof String text) request.setAttribute("message",text);
                    request.getSession().removeAttribute("flash");
                    renderLogin(request,response,200,null);
                } catch (IllegalArgumentException ex) { renderLogin(request,response,400,"请求参数不合法"); }
            }
            return;
        }
        String contentType=request.getContentType();
        if (contentType==null || !contentType.split(";",2)[0].trim().equalsIgnoreCase("application/x-www-form-urlencoded")) {
            HttpResponses.error(request,response,415,"VALIDATION_ERROR","请使用登录表单提交"); return;
        }
        HttpSession session = request.getSession(false);
        String[] values = request.getParameterValues("csrfToken");
        String expected = session == null ? null : (String) session.getAttribute("csrfToken");
        if (values == null || values.length != 1 || !CsrfUtil.matches(expected, values[0])) {
            if (path.equals("/login")) renderLogin(request,response,403,"页面已过期，请刷新后重新登录");
            else if(path.equals("/register")) renderRegister(request,response,403,"页面已过期，请刷新后重新注册");
            else HttpResponses.error(request, response, 403, "FORBIDDEN", "CSRF校验失败");
            return;
        }
        if (path.equals("/logout")) {
            try { parameters(request,Set.of("csrfToken")); }
            catch (IllegalArgumentException ex) { HttpResponses.error(request,response,400,"VALIDATION_ERROR","请求参数不合法"); return; }
            session.invalidate();
            response.setStatus(303);
            response.setHeader("Location",request.getContextPath()+"/login");
            return;
        }
        if (path.equals("/register")) {
            register(request,response);return;
        }
        String username=request.getParameter("username");
        username=username==null ? "" : username.strip();
        request.setAttribute("form",Map.of("username",username.length()>50 ? username.substring(0,50) : username));
        request.setAttribute("redirect",LoginValidation.safeRedirect(request.getParameter("redirect")));
        try { parameters(request,Set.of("username","password","csrfToken","redirect")); }
        catch (IllegalArgumentException ex) { renderLogin(request,response,400,"请求参数不合法，请重新填写"); return; }
        Map<String,String> errors=LoginValidation.errors(username,request.getParameter("password"));
        if (!errors.isEmpty()) {
            request.setAttribute("fieldErrors",errors);
            renderLogin(request,response,400,null); return;
        }
        try {
            Object service=getServletContext().getAttribute(AuthService.class.getName());
            if (!(service instanceof AuthService auth)) throw new IllegalStateException("Authentication service not available");
            SessionPrincipal principal=auth.login(username,request.getParameter("password"));
            request.changeSessionId();
            for (String name:Collections.list(session.getAttributeNames())) session.removeAttribute(name);
            session.setMaxInactiveInterval(30*60);
            session.setAttribute("principal",principal);
            session.setAttribute("csrfToken",CsrfUtil.newToken());
            session.setAttribute("flash","登录成功");
            response.setStatus(303);
            response.setHeader("Location",request.getContextPath()+LoginValidation.destination(request.getParameter("redirect"),principal.getRole()));
            org.slf4j.LoggerFactory.getLogger(AuthServlet.class).info("Login succeeded; userId={}",principal.getUserId());
        } catch (AuthenticationFailure ex) {
            session.removeAttribute("principal");
            org.slf4j.LoggerFactory.getLogger(AuthServlet.class).info("Login rejected");
            renderLogin(request,response,401,"用户名或密码错误");
        } catch (RuntimeException ex) {
            // 不记录原始请求、密码、token或可能包含凭据的异常message。
            org.slf4j.LoggerFactory.getLogger(AuthServlet.class).error("Login unavailable; exceptionType={}",ex.getClass().getSimpleName());
            renderLogin(request,response,500,"登录暂时不可用，请稍后重试");
        }
    }
    private void ensureToken(HttpServletRequest request) {
        HttpSession session=request.getSession(true);
        if (!(session.getAttribute("csrfToken") instanceof String)) session.setAttribute("csrfToken",CsrfUtil.newToken());
    }
    private void renderLogin(HttpServletRequest request,HttpServletResponse response,int status,String message)
            throws ServletException,IOException {
        ensureToken(request);
        response.setStatus(status);
        response.setContentType("text/html;charset=UTF-8");
        if (message!=null) request.setAttribute("message",message);
        request.getRequestDispatcher("/WEB-INF/views/auth/login.jsp").forward(request,response);
    }
    private void parameters(HttpServletRequest request,Set<String> allowed) {
        for (var entry:request.getParameterMap().entrySet()) {
            if (!allowed.contains(entry.getKey()) || entry.getValue().length!=1)
                throw new IllegalArgumentException("Invalid form parameters");
        }
    }
    private void register(HttpServletRequest request,HttpServletResponse response)throws IOException,ServletException{
        String username=FormParameters.text(request,"username"),name=FormParameters.text(request,"name");
        request.setAttribute("form",Map.of("username",username.length()>50?username.substring(0,50):username,"name",name.length()>100?name.substring(0,100):name));
        try{
            parameters(request,Set.of("username","password","name","csrfToken"));
            var errors=AccountValidation.registrationErrors(username,request.getParameter("password"),name);
            if(!errors.isEmpty()){request.setAttribute("fieldErrors",errors);renderRegister(request,response,400,null);return;}
            Object value=getServletContext().getAttribute(AuthService.class.getName());
            if(!(value instanceof AuthService auth))throw new IllegalStateException("Registration unavailable");
            auth.register(username,request.getParameter("password"),name);
            request.getSession().setAttribute("flash","注册成功，请登录查看审核状态；审核通过后可借书。");
            request.getSession().setAttribute("csrfToken",CsrfUtil.newToken());
            response.setStatus(303);response.setHeader("Location",request.getContextPath()+"/login");
        }catch(BusinessException ex){renderRegister(request,response,ex.getStatus(),ex.getMessage());}
        catch(IllegalArgumentException ex){renderRegister(request,response,400,"请求参数不合法，请重新填写");}
        catch(RuntimeException ex){renderRegister(request,response,500,"注册暂时不可用，请稍后核对操作结果");}
    }
    private void renderRegister(HttpServletRequest request,HttpServletResponse response,int status,String message)throws IOException,ServletException{
        ensureToken(request);response.setStatus(status);response.setContentType("text/html;charset=UTF-8");
        if(message!=null)request.setAttribute("message",message);
        request.getRequestDispatcher("/WEB-INF/views/auth/register.jsp").forward(request,response);
    }
}
