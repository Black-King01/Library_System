package com.course.library.filter;

import com.course.library.dto.SessionPrincipal;
import com.course.library.entity.Role;
import com.course.library.util.HttpResponses;
import javax.servlet.*;
import javax.servlet.http.*;
import java.io.IOException;

/** 管理路由及读者路由分离；记录归属仍须由业务Service校验。 */
public final class RoleFilter implements Filter {
    @Override public void doFilter(ServletRequest raw, ServletResponse output, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) raw;
        HttpServletResponse response = (HttpServletResponse) output;
        String path = HttpResponses.path(request);
        boolean admin = path.startsWith("/admin/") || path.startsWith("/api/admin/");
        boolean reader = path.startsWith("/reader/");
        if (admin || reader) {
            Object value = request.getAttribute("principal");
            if (!(value instanceof SessionPrincipal principal)
                    || (admin && principal.getRole() != Role.ADMIN) || (reader && principal.getRole() != Role.READER)) {
                HttpResponses.error(request, response, 403, "FORBIDDEN", "无权限"); return;
            }
        }
        chain.doFilter(request, response);
    }
}
