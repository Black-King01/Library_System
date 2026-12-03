package com.course.library.servlet;

import com.course.library.util.*;
import javax.servlet.ServletException;
import javax.servlet.http.*;
import java.io.IOException;

/** 登录与注册页面入口；尚未实现认证，不建立任何登录摘要。 */
public final class AuthServlet extends HttpServlet {
    @Override protected void service(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!HttpResponses.validateMethod(request, response)) return;
        String path = HttpResponses.path(request);
        if (request.getMethod().equals("GET")) {
            HttpSession session = request.getSession(true);
            if (session.getAttribute("csrfToken") == null) session.setAttribute("csrfToken", CsrfUtil.newToken());
            response.setHeader("Cache-Control", "no-store");
            request.getRequestDispatcher(path.equals("/register")
                ? "/WEB-INF/views/auth/register.jsp" : "/WEB-INF/views/auth/login.jsp").forward(request, response);
            return;
        }
        HttpSession session = request.getSession(false);
        String[] values = request.getParameterValues("csrfToken");
        String expected = session == null ? null : (String) session.getAttribute("csrfToken");
        if (values == null || values.length != 1 || !CsrfUtil.matches(expected, values[0])) {
            HttpResponses.error(request, response, 403, "FORBIDDEN", "CSRF校验失败"); return;
        }
        HttpResponses.error(request, response, 501, "INTERNAL_ERROR", "认证业务尚未接入");
    }
}
