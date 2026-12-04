package com.course.library.servlet;

import com.course.library.util.HttpResponses;
import com.course.library.util.FormParameters;
import com.course.library.dto.*;
import com.course.library.service.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import javax.servlet.ServletException;
import javax.servlet.http.*;
import java.io.IOException;

/** 原定管理员只读统计JSON；无筛选参数，不输出实体或个人资料。 */
public final class StatsApiServlet extends HttpServlet {
    private static final ObjectMapper JSON=new ObjectMapper();
    @Override protected void service(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if(!HttpResponses.validateMethod(request,response))return;
        try {
            FormParameters.allow(request);
            StatsService service=(StatsService)getServletContext().getAttribute(StatsService.class.getName());
            if(service==null)throw new BusinessException(500,"统计服务暂时不可用");
            var summary=service.summary((SessionPrincipal)request.getAttribute("principal"));
            response.setContentType("application/json;charset=UTF-8");response.setHeader("Cache-Control","no-store");
            JSON.writeValue(response.getWriter(),ApiResponse.success(summary));
        }catch(BusinessException ex){HttpResponses.error(request,response,ex.getStatus(),ex.getCode(),ex.getMessage());}
        catch(RuntimeException ex) {
            org.slf4j.LoggerFactory.getLogger(StatsApiServlet.class).error("Statistics API failed; exceptionType={}",ex.getClass().getSimpleName());
            HttpResponses.error(request,response,500,"INTERNAL_ERROR","统计暂时不可用，请稍后重试");
        }
    }
}
