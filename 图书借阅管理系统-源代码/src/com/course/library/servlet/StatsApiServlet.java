package com.course.library.servlet;

import com.course.library.util.HttpResponses;
import javax.servlet.ServletException;
import javax.servlet.http.*;
import java.io.IOException;

/** StatsApiServlet控制器边界；业务Service未接入，拒绝返回虚假成功。 */
public final class StatsApiServlet extends HttpServlet {
    @Override protected void service(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpResponses.notImplemented(request, response);
    }
}
