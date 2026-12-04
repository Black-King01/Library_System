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
            if (!(value instanceof SessionPrincipal principal)) {
                HttpResponses.error(request, response, 403, "FORBIDDEN", "无权限"); return;
            }
            boolean wrongRole=(admin&&principal.getRole()!=Role.ADMIN)||(reader&&principal.getRole()!=Role.READER);
            if(wrongRole) {
                // API调用方必须收到稳定403；网页在多标签切换账号后回到当前身份的工作台。
                if(path.startsWith("/api/")) {HttpResponses.error(request,response,403,"FORBIDDEN","无权限");return;}
                boolean isAdmin=principal.getRole()==Role.ADMIN;
                HttpSession session=request.getSession(false);
                if(session!=null)session.setAttribute("flash",isAdmin
                    ?"当前会话已切换为管理员账号，已返回管理工作台。"
                    :"当前会话已切换为读者账号，已返回读者中心。");
                response.sendRedirect(request.getContextPath()+(isAdmin?"/admin/stats":"/reader/borrows"));
                return;
            }
        }
        chain.doFilter(request, response);
    }
}
