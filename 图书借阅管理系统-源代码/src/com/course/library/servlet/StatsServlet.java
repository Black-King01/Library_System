package com.course.library.servlet;

import com.course.library.util.HttpResponses;
import com.course.library.util.FormParameters;
import com.course.library.dto.SessionPrincipal;
import com.course.library.service.*;
import javax.servlet.ServletException;
import javax.servlet.http.*;
import java.io.IOException;

/** 统计首页主渲染；未实现借阅/规则导航仍由原页面展示明确提示。 */
public final class StatsServlet extends HttpServlet {
    @Override protected void service(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if(!HttpResponses.validateMethod(request,response))return;
        try {
            FormParameters.allow(request);
            StatsService service=(StatsService)getServletContext().getAttribute(StatsService.class.getName());
            if(service==null)throw new BusinessException(500,"统计服务暂时不可用");
            request.setAttribute("summary",service.summary((SessionPrincipal)request.getAttribute("principal")));
            request.setAttribute("homeTitle","统计首页");
            request.getRequestDispatcher("/WEB-INF/views/common/authenticated.jsp").forward(request,response);
        }catch(BusinessException ex){HttpResponses.error(request,response,ex.getStatus(),ex.getCode(),ex.getMessage());}
        catch(RuntimeException ex) {
            org.slf4j.LoggerFactory.getLogger(StatsServlet.class).error("Statistics page failed; exceptionType={}",ex.getClass().getSimpleName());
            HttpResponses.error(request,response,500,"INTERNAL_ERROR","统计暂时不可用，请稍后重试");
        }
    }
}
