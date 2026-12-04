package com.course.library.servlet;

import com.course.library.util.*;
import com.course.library.dto.*;
import com.course.library.entity.*;
import com.course.library.service.*;
import javax.servlet.ServletException;
import javax.servlet.http.*;
import java.io.IOException;
import java.util.*;

/** 图书页面及写表单控制器；权限/库存/引用判断由Service承担。 */
public final class BookServlet extends HttpServlet {
    @Override protected void service(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if(!HttpResponses.validateMethod(request,response))return;
        String path=HttpResponses.path(request);
        if(path.equals("/admin/book/cover")){HttpResponses.notImplemented(request,response);return;}
        JdbcBookService service=(JdbcBookService)getServletContext().getAttribute(JdbcBookService.class.getName());
        SessionPrincipal actor=(SessionPrincipal)request.getAttribute("principal");
        Map<String,String> form=null;
        try {
            if(service==null)throw new BusinessException(500,"图书服务暂时不可用");
            if("GET".equals(request.getMethod())){show(request,response,service,actor,path.equals("/admin/books"));return;}
            if(actor==null||actor.getRole()!=Role.ADMIN)throw new BusinessException(403,"仅管理员可维护图书");
            String type=request.getContentType();
            if(type==null||!type.split(";",2)[0].trim().equalsIgnoreCase("application/x-www-form-urlencoded"))throw new BusinessException(415,"请使用页面表单提交");
            FormParameters.csrf(request);
            switch(path) {
                case "/admin/book/save" -> {
                    FormParameters.allow(request,"id","isbn","title","author","publisher","categoryId","totalStock","status","csrfToken");
                    form=new LinkedHashMap<>();for(String name:List.of("id","isbn","title","author","publisher","categoryId","totalStock","status"))form.put(name,FormParameters.text(request,name));
                    var result=BookValidation.parse(form);
                    if(!result.errors().isEmpty()){response.setStatus(400);showForm(request,response,service,actor,form,result.errors());return;}
                    service.save(actor,result.book());request.getSession().setAttribute("flash","保存成功");
                }
                case "/admin/book/status" -> {
                    FormParameters.allow(request,"id","status","csrfToken");BookStatus status;
                    try{status=BookStatus.valueOf(FormParameters.text(request,"status"));}catch(IllegalArgumentException ex){throw new BusinessException(400,"图书状态不合法");}
                    service.changeStatus(actor,FormParameters.id(request,"id"),status);request.getSession().setAttribute("flash",status==BookStatus.ON_SHELF?"上架成功":"下架成功");
                }
                case "/admin/book/delete" -> {FormParameters.allow(request,"id","csrfToken");service.delete(actor,FormParameters.id(request,"id"));request.getSession().setAttribute("flash","删除成功");}
                default -> {HttpResponses.notImplemented(request,response);return;}
            }
            response.setStatus(303);response.setHeader("Location",request.getContextPath()+"/admin/books");
        } catch(BusinessException ex) {
            if(form!=null&&(ex.getStatus()==400||ex.getStatus()==409)) {
                request.setAttribute("message",ex.getMessage());response.setStatus(ex.getStatus());
                String field=ex.getMessage().startsWith("ISBN")?"isbn":ex.getMessage().contains("库存")?"totalStock":ex.getMessage().contains("分类")?"categoryId":"id";
                showForm(request,response,service,actor,form,Map.of(field,ex.getMessage()));return;
            }
            HttpResponses.error(request,response,ex.getStatus(),ex.getCode(),ex.getMessage());
        } catch(RuntimeException ex) {
            org.slf4j.LoggerFactory.getLogger(BookServlet.class).error("Book request failed; exceptionType={}",ex.getClass().getSimpleName());
            HttpResponses.error(request,response,500,"INTERNAL_ERROR","服务暂时不可用，请稍后核对操作结果");
        }
    }
    private void show(HttpServletRequest request,HttpServletResponse response,JdbcBookService service,SessionPrincipal actor,boolean admin)throws ServletException,IOException {
        FormParameters.allow(request,"keyword","categoryId","status","page","pageSize","mode","id");
        String mode=FormParameters.text(request,"mode");if(mode.isEmpty())mode="list";
        if(mode.equals("list")) {
            if(request.getParameter("id")!=null)throw new BusinessException(400,"列表不接受图书编号");
            BookQuery query=BookRequests.query(request,!admin);request.setAttribute("query",query);request.setAttribute("result",service.search(actor,query));
            request.setAttribute("categories",service.categories(actor,false));request.setAttribute("adminBooks",admin);request.setAttribute("basePath",admin?"/admin/books":"/books");
            request.getRequestDispatcher("/WEB-INF/views/books/list.jsp").forward(request,response);return;
        }
        if(admin&&mode.equals("create")) {
            if(request.getParameter("id")!=null)throw new BusinessException(400,"新增表单不接受图书编号");
            showForm(request,response,service,actor,Map.of(),Map.of());return;
        }
        if(mode.equals("detail")||(admin&&mode.equals("edit"))) {
            BookView book=service.find(actor,FormParameters.id(request,"id"),!admin);
            if(mode.equals("edit")) {showForm(request,response,service,actor,Map.of("id",Long.toString(book.getId()),"isbn",book.getIsbn(),"title",book.getTitle(),"author",book.getAuthor(),"publisher",book.getPublisher(),"categoryId",Long.toString(book.getCategoryId()),"totalStock",Integer.toString(book.getTotalStock()),"status",book.getStatus().name()),Map.of());return;}
            if(!admin&&actor.getRole()==Role.READER) {
                ReaderAccountService profiles=(ReaderAccountService)getServletContext().getAttribute(ReaderAccountService.class.getName());
                request.setAttribute("readerAccount",profiles.own(actor));
            }
            request.setAttribute("book",book);request.setAttribute("adminBooks",admin);request.getRequestDispatcher("/WEB-INF/views/books/detail.jsp").forward(request,response);return;
        }
        throw new BusinessException(400,"页面模式不合法");
    }
    private void showForm(HttpServletRequest request,HttpServletResponse response,JdbcBookService service,SessionPrincipal actor,Map<String,String> form,Map<String,String> errors)throws ServletException,IOException {
        request.setAttribute("form",form);request.setAttribute("fieldErrors",errors);request.setAttribute("categories",service.categories(actor,true));
        request.getRequestDispatcher("/WEB-INF/views/books/form.jsp").forward(request,response);
    }
}
