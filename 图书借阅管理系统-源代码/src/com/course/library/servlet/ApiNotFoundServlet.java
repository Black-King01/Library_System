package com.course.library.servlet;

import com.course.library.util.HttpResponses;
import javax.servlet.ServletException;
import javax.servlet.http.*;
import java.io.IOException;

/** 未定义API只返回JSON 404，不能回落到HTML错误页。 */
public final class ApiNotFoundServlet extends HttpServlet {
    @Override protected void service(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpResponses.error(request, response, 404, "NOT_FOUND", "接口不存在");
    }
}
