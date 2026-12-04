package com.course.library.servlet;

import com.course.library.util.HttpResponses;
import javax.servlet.ServletException;
import javax.servlet.http.*;
import java.io.IOException;

/** 管理员读者账号状态维护；角色和口令不通过此控制器修改。 */
public final class UserServlet extends HttpServlet {
    @Override protected void service(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        ReaderManagementController.handle(request,response);
    }
}
