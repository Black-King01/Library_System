package com.course.library.servlet;

import com.course.library.util.*;
import com.course.library.dto.*;
import com.course.library.entity.*;
import com.course.library.service.*;
import javax.servlet.ServletException;
import javax.servlet.http.*;
import java.io.IOException;
import java.util.*;

/** 分类JSP与原定POST表单入口；引用及停用规则由Service负责。 */
public final class CategoryServlet extends HttpServlet {
    @Override protected void service(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if(!HttpResponses.validateMethod(request,response))return;
        JdbcCategoryService service=(JdbcCategoryService)getServletContext().getAttribute(JdbcCategoryService.class.getName());
        SessionPrincipal actor=(SessionPrincipal)request.getAttribute("principal");Map<String,String> form=null;
        try {
            if(service==null)throw new BusinessException(500,"分类服务暂时不可用");
            if("GET".equals(request.getMethod())){show(request,response,service,actor);return;}
            if(actor==null||actor.getRole()!=Role.ADMIN)throw new BusinessException(403,"仅管理员可管理分类");
            String type=request.getContentType();if(type==null||!type.split(";",2)[0].trim().equalsIgnoreCase("application/x-www-form-urlencoded"))throw new BusinessException(415,"请使用页面表单提交");
            FormParameters.csrf(request);
            if(HttpResponses.path(request).equals("/admin/category/save")) {
                FormParameters.allow(request,"id","name","enabled","csrfToken");form=new LinkedHashMap<>();
                for(String name:List.of("id","name","enabled"))form.put(name,request.getParameter(name));
                var parsed=CategoryValidation.parse(form);
                if(!parsed.errors().isEmpty()){response.setStatus(400);showForm(request,response,form,parsed.errors());return;}
                service.save(actor,parsed.category());request.getSession().setAttribute("flash","保存成功");
            } else {
                FormParameters.allow(request,"id","csrfToken");service.delete(actor,FormParameters.id(request,"id"));request.getSession().setAttribute("flash","删除成功");
            }
            response.setStatus(303);response.setHeader("Location",request.getContextPath()+"/admin/categories");
        } catch(BusinessException ex) {
            if(form!=null&&(ex.getStatus()==400||ex.getStatus()==409)) {
                request.setAttribute("message",ex.getMessage());response.setStatus(ex.getStatus());
                String field=ex.getMessage().contains("名称")?"name":"enabled";showForm(request,response,form,Map.of(field,ex.getMessage()));return;
            }
            HttpResponses.error(request,response,ex.getStatus(),ex.getCode(),ex.getMessage());
        } catch(RuntimeException ex) {
            org.slf4j.LoggerFactory.getLogger(CategoryServlet.class).error("Category request failed; exceptionType={}",ex.getClass().getSimpleName());
            HttpResponses.error(request,response,500,"INTERNAL_ERROR","服务暂时不可用，请稍后核对操作结果");
        }
    }
    private void show(HttpServletRequest request,HttpServletResponse response,JdbcCategoryService service,SessionPrincipal actor)throws ServletException,IOException {
        FormParameters.allow(request,"page","pageSize","mode","id");String mode=FormParameters.text(request,"mode");if(mode.isEmpty())mode="list";
        switch(mode) {
            case "list" -> {
                if(request.getParameter("id")!=null)throw new BusinessException(400,"分类列表不接受记录编号");PageQuery page;
                try{page=new PageQuery(FormParameters.number(request,"page",1),FormParameters.number(request,"pageSize",10));}catch(IllegalArgumentException ex){throw new BusinessException(400,"分页参数不合法");}
                request.setAttribute("result",service.list(actor,page));request.getRequestDispatcher("/WEB-INF/views/categories/list.jsp").forward(request,response);
            }
            case "create" -> {if(request.getParameter("id")!=null)throw new BusinessException(400,"新增分类不接受记录编号");showForm(request,response,Map.of(),Map.of());}
            case "edit","detail" -> {
                var category=service.find(actor,FormParameters.id(request,"id"));
                if(mode.equals("detail")){request.setAttribute("category",category);request.getRequestDispatcher("/WEB-INF/views/categories/detail.jsp").forward(request,response);}
                else showForm(request,response,Map.of("id",category.getId().toString(),"name",category.getName(),"enabled",Boolean.toString(category.isEnabled())),Map.of());
            }
            default -> throw new BusinessException(400,"页面模式不合法");
        }
    }
    private void showForm(HttpServletRequest request,HttpServletResponse response,Map<String,String> form,Map<String,String> errors)throws ServletException,IOException {
        request.setAttribute("form",form);request.setAttribute("fieldErrors",errors);request.getRequestDispatcher("/WEB-INF/views/categories/form.jsp").forward(request,response);
    }
}
