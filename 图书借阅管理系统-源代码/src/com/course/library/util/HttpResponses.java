package com.course.library.util;

import com.course.library.dto.ApiResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import javax.servlet.ServletException;
import javax.servlet.http.*;
import java.io.IOException;

/** 协议输出工具，不承担路由反射或业务逻辑。 */
public final class HttpResponses {
    private static final ObjectMapper JSON = new ObjectMapper();
    private HttpResponses() { }
    public static String path(HttpServletRequest request) {
        return request.getServletPath() + (request.getPathInfo() == null ? "" : request.getPathInfo());
    }
    public static void error(HttpServletRequest request, HttpServletResponse response, int status,
                             String code, String message) throws IOException, ServletException {
        response.setStatus(status);
        response.setHeader("Cache-Control", "no-store");
        if (path(request).startsWith("/api/")) {
            response.setContentType("application/json;charset=UTF-8");
            JSON.writeValue(response.getWriter(), ApiResponse.error(code, message));
        } else {
            request.setAttribute("errorMessage",message);
            response.setContentType("text/html;charset=UTF-8");
            request.getRequestDispatcher("/WEB-INF/views/error/status.jsp").forward(request, response);
        }
    }
    public static boolean validateMethod(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
        var methods = Routes.METHODS.get(path(request));
        if (methods == null) { error(request, response, 404, "NOT_FOUND", "接口不存在"); return false; }
        if (!methods.contains(request.getMethod())) {
            response.setHeader("Allow", String.join(", ", new java.util.TreeSet<>(methods)));
            error(request, response, 405, "VALIDATION_ERROR", "请求方法不允许"); return false;
        }
        return true;
    }
    /** 尚未接入业务必须失败，不能返回空数据伪装成功。 */
    public static void notImplemented(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
        if (!validateMethod(request, response)) return;
        if ("POST".equals(request.getMethod())) {
            HttpSession session = request.getSession(false);
            String expected = session == null ? null : (String) session.getAttribute("csrfToken");
            String[] values = request.getParameterValues("csrfToken");
            if (values == null || values.length != 1 || !CsrfUtil.matches(expected, values[0])) {
                error(request, response, 403, "FORBIDDEN", "CSRF校验失败"); return;
            }
        }
        error(request, response, 501, "INTERNAL_ERROR", "该功能接口尚未实现");
    }
}
