package com.course.library.filter;

import com.course.library.dto.SessionPrincipal;
import com.course.library.service.UserService;
import com.course.library.util.HttpResponses;
import com.course.library.util.Routes;
import javax.servlet.*;
import javax.servlet.http.*;
import java.io.IOException;

/** 受保护请求重查账号及角色；账号失效注销Session，数据库失败安全拒绝访问。 */
public final class LoginFilter implements Filter {
    @Override public void doFilter(ServletRequest raw, ServletResponse output, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) raw;
        HttpServletResponse response = (HttpServletResponse) output;
        String path = HttpResponses.path(request);
        if (path.startsWith("/api/") && !Routes.METHODS.containsKey(path)) {
            HttpResponses.error(request, response, 404, "NOT_FOUND", "接口不存在"); return;
        }
        if (path.equals("/login") || path.equals("/register") || path.startsWith("/static/")) {
            chain.doFilter(request, response); return;
        }
        HttpSession session = request.getSession(false);
        Object value = session == null ? null : session.getAttribute("principal");
        Object service = request.getServletContext().getAttribute(UserService.class.getName());
        if (value instanceof SessionPrincipal principal && service instanceof UserService users) {
            java.util.Optional<SessionPrincipal> current;
            try { current=users.findActivePrincipal(principal.getUserId()); }
            catch (RuntimeException ex) {
                HttpResponses.error(request,response,500,"INTERNAL_ERROR","服务暂时不可用，请稍后重试"); return;
            }
            if (current.isPresent()) {
                session.setAttribute("principal",current.get());
                request.setAttribute("principal", current.get());
                response.setHeader("Cache-Control","no-store");
                chain.doFilter(request, response); return;
            }
        }
        if (session != null) session.invalidate();
        if (path.startsWith("/api/")) HttpResponses.error(request, response, 401, "UNAUTHENTICATED", "请先登录");
        else response.sendRedirect(request.getContextPath() + "/login");
    }
}
