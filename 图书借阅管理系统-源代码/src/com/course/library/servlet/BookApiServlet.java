package com.course.library.servlet;

import com.course.library.util.HttpResponses;
import com.course.library.util.FormParameters;
import com.course.library.dto.*;
import com.course.library.service.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import javax.servlet.ServletException;
import javax.servlet.http.*;
import java.io.IOException;

/** 既定只读图书分页JSON契约，与JSP使用相同Service和可见性规则。 */
public final class BookApiServlet extends HttpServlet {
    @Override protected void service(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if(!HttpResponses.validateMethod(request,response))return;
        try {
            FormParameters.allow(request,"keyword","categoryId","status","page","pageSize");
            JdbcBookService service=(JdbcBookService)getServletContext().getAttribute(JdbcBookService.class.getName());
            if(service==null)throw new BusinessException(500,"图书服务暂时不可用");
            var result=service.search((SessionPrincipal)request.getAttribute("principal"),BookRequests.query(request,false));
            for(var book:result.getItems())if(book.getCoverUrl()!=null)book.setCoverUrl(request.getContextPath()+book.getCoverUrl());
            response.setContentType("application/json;charset=UTF-8");response.setHeader("Cache-Control","no-store");
            new ObjectMapper().writeValue(response.getWriter(),ApiResponse.success(result));
        } catch(BusinessException ex) {HttpResponses.error(request,response,ex.getStatus(),ex.getCode(),ex.getMessage());}
        catch(RuntimeException ex) {
            org.slf4j.LoggerFactory.getLogger(BookApiServlet.class).error("Book query failed; exceptionType={}",ex.getClass().getSimpleName());
            HttpResponses.error(request,response,500,"INTERNAL_ERROR","图书查询暂时不可用");
        }
    }
}
