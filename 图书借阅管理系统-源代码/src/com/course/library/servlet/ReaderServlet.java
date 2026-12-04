package com.course.library.servlet;

import com.course.library.util.HttpResponses;
import javax.servlet.ServletException;
import javax.servlet.http.*;
import java.io.IOException;

/** 管理员读者列表、审核和逻辑删除入口；其他读者维护功能仍明确返回未实现。 */
public final class ReaderServlet extends HttpServlet {
    @Override protected void service(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        ReaderManagementController.handle(request,response);
    }
}
