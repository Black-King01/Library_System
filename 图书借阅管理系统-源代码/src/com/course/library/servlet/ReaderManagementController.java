package com.course.library.servlet;

import com.course.library.dto.*;
import com.course.library.service.*;
import com.course.library.util.*;
import javax.servlet.*;
import javax.servlet.http.*;
import java.io.IOException;

/** 读者审核与账号状态管理共用入口编排；业务和事务仍在Service。 */
final class ReaderManagementController {
    private ReaderManagementController(){}
    static void handle(HttpServletRequest request,HttpServletResponse response)throws ServletException,IOException{
        if(!HttpResponses.validateMethod(request,response))return;
        String path=HttpResponses.path(request);
        ReaderAccountService service=(ReaderAccountService)request.getServletContext().getAttribute(ReaderAccountService.class.getName());
        SessionPrincipal actor=(SessionPrincipal)request.getAttribute("principal");
        try{
            if(service==null)throw new BusinessException(500,"服务暂时不可用");
            if("GET".equals(request.getMethod())){show(request,response,service,actor,path.equals("/admin/readers"));return;}
            String type=request.getContentType();
            if(type==null||!type.split(";",2)[0].trim().equalsIgnoreCase("application/x-www-form-urlencoded"))throw new BusinessException(415,"请使用页面表单提交");
            FormParameters.csrf(request);
            switch(path){
                case "/admin/reader/approve"->{
                    FormParameters.allow(request,"readerId","approvalStatus","approvalNote","csrfToken");
                    service.review(actor,FormParameters.id(request,"readerId"),FormParameters.text(request,"approvalStatus"),FormParameters.text(request,"approvalNote"));
                }
                case "/admin/user/status"->{
                    FormParameters.allow(request,"id","enabled","readerEnabled","deleted","approvalStatus","approvalNote","csrfToken");
                    service.updateStatus(actor,FormParameters.id(request,"id"),FormParameters.bool(request,"enabled"),FormParameters.bool(request,"readerEnabled"),FormParameters.bool(request,"deleted"),FormParameters.text(request,"approvalStatus"),FormParameters.text(request,"approvalNote"));
                }
                case "/admin/user/delete"->{FormParameters.allow(request,"id","csrfToken");service.delete(actor,FormParameters.id(request,"id"));}
                case "/admin/user/save"->{
                    FormParameters.allow(request,"id","enabled","csrfToken");
                    if(FormParameters.text(request,"id").isEmpty())throw new BusinessException(501,"请通过公开注册创建读者账号");
                    service.setEnabled(actor,FormParameters.id(request,"id"),FormParameters.bool(request,"enabled"));
                }
                case "/admin/reader/delete"->{
                    FormParameters.allow(request,"readerId","csrfToken");
                    // 删除入口沿用readerId；Service内部映射账号并重新锁定复核。
                    long readerId=FormParameters.id(request,"readerId");
                    service.deleteByReader(actor,readerId);
                }
                default->{HttpResponses.notImplemented(request,response);return;}
            }
            request.getSession().setAttribute("flash","操作成功");response.setStatus(303);
            response.setHeader("Location",request.getContextPath()+(path.startsWith("/admin/reader/")?"/admin/readers":"/admin/users?deleted=all"));
        }catch(BusinessException ex){
            if("POST".equals(request.getMethod())&&(ex.getStatus()==400||ex.getStatus()==409)){
                request.setAttribute("message",ex.getMessage());response.setStatus(ex.getStatus());
                if(path.equals("/admin/user/status")){
                    try{
                        var target=service.find(actor,FormParameters.id(request,"id"));request.setAttribute("target",target);request.setAttribute("statusForm",request.getParameterMap());
                        request.getRequestDispatcher("/WEB-INF/views/admin/account-status.jsp").forward(request,response);return;
                    }catch(BusinessException ignored){}
                }
                if(path.equals("/admin/reader/approve")){
                    request.setAttribute("reviewReaderId",FormParameters.text(request,"readerId"));
                    request.setAttribute("reviewNote",FormParameters.text(request,"approvalNote"));
                    request.getRequestDispatcher("/WEB-INF/views/admin/review-error.jsp").forward(request,response);return;
                }
            }
            HttpResponses.error(request,response,ex.getStatus(),ex.getCode(),ex.getMessage());
        }catch(RuntimeException ex){
            org.slf4j.LoggerFactory.getLogger(ReaderManagementController.class).error("Reader management failed; exceptionType={}",ex.getClass().getSimpleName());
            HttpResponses.error(request,response,500,"INTERNAL_ERROR","服务暂时不可用，请稍后核对操作结果");
        }
    }
    private static void show(HttpServletRequest request,HttpServletResponse response,ReaderAccountService service,SessionPrincipal actor,boolean review)
            throws ServletException,IOException{
        FormParameters.allow(request,"page","pageSize","mode","id","approvalStatus","deleted","keyword");
        String mode=FormParameters.text(request,"mode");
        if(mode.isEmpty())mode="list";
        if(!mode.equals("list")){
            if(!mode.equals("edit")&&!mode.equals("detail"))throw new BusinessException(400,"当前只支持列表或状态编辑");
            if(review)throw new BusinessException(400,"请使用读者账号管理入口编辑状态");
            request.setAttribute("target",service.find(actor,FormParameters.id(request,"id")));
            request.getRequestDispatcher("/WEB-INF/views/admin/account-status.jsp").forward(request,response);return;
        }
        String status=FormParameters.text(request,"approvalStatus"),deleted=FormParameters.text(request,"deleted"),keyword=FormParameters.text(request,"keyword");
        if(deleted.isEmpty())deleted="false";
        PageQuery page;
        try{page=new PageQuery(FormParameters.number(request,"page",1),FormParameters.number(request,"pageSize",10));}
        catch(IllegalArgumentException ex){throw new BusinessException(400,"分页参数不合法");}
        request.setAttribute("result",service.list(actor,page,status,deleted,keyword));
        request.setAttribute("reviewMode",review);request.setAttribute("approvalFilter",status);request.setAttribute("deletedFilter",deleted);request.setAttribute("keyword",keyword);
        request.setAttribute("listPath",review?"/admin/readers":"/admin/users");
        request.getRequestDispatcher("/WEB-INF/views/admin/accounts.jsp").forward(request,response);
    }
}
