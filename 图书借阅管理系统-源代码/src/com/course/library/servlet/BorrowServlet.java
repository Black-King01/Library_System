package com.course.library.servlet;

import com.course.library.util.HttpResponses;
import com.course.library.util.FormParameters;
import com.course.library.dto.SessionPrincipal;
import com.course.library.dto.*;
import com.course.library.entity.*;
import com.course.library.service.*;
import javax.servlet.ServletException;
import javax.servlet.http.*;
import java.io.IOException;
import java.util.*;

/** 借阅页面与表单控制器；借还续事务均由Service处理。 */
public final class BorrowServlet extends HttpServlet {
    @Override protected void service(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if(!HttpResponses.validateMethod(request,response))return;
        String path=HttpResponses.path(request);
        if(path.startsWith("/admin/")){admin(request,response,path);return;}
        if(path.startsWith("/reader/")){reader(request,response,path);return;}
        HttpResponses.notImplemented(request,response);
    }

    private void admin(HttpServletRequest request,HttpServletResponse response,String path)throws ServletException,IOException {
        BorrowService service=(BorrowService)getServletContext().getAttribute(BorrowService.class.getName());
        SessionPrincipal actor=(SessionPrincipal)request.getAttribute("principal");
        if(service==null){HttpResponses.error(request,response,500,"INTERNAL_ERROR","借阅服务暂时不可用");return;}
        if("GET".equals(request.getMethod())) {
            try{showAdmin(request,response,service,actor);}
            catch(BusinessException ex){HttpResponses.error(request,response,ex.getStatus(),ex.getCode(),ex.getMessage());}
            catch(RuntimeException ex){
                org.slf4j.LoggerFactory.getLogger(BorrowServlet.class).error("Admin borrow page failed; exceptionType={}",ex.getClass().getSimpleName());
                HttpResponses.error(request,response,500,"INTERNAL_ERROR","借阅页面暂时不可用，请稍后重试");
            }
            return;
        }
        Map<String,String> form=null;
        try {
            String contentType=request.getContentType();
            if(contentType==null||!contentType.split(";",2)[0].trim().equalsIgnoreCase("application/x-www-form-urlencoded"))throw new BusinessException(415,"请使用页面表单提交");
            FormParameters.csrf(request);
            switch(path) {
                case "/admin/borrow" -> {
                    FormParameters.allow(request,"readerId","bookId","csrfToken");
                    form=Map.of("readerId",FormParameters.text(request,"readerId"),"bookId",FormParameters.text(request,"bookId"));
                    service.borrow(actor,FormParameters.id(request,"readerId"),FormParameters.id(request,"bookId"));
                    request.getSession().setAttribute("flash","借书办理成功");
                }
                case "/admin/return" -> {
                    FormParameters.allow(request,"borrowId","action","csrfToken");
                    long borrowId=FormParameters.id(request,"borrowId");String action=FormParameters.text(request,"action");
                    if("reject".equals(action)){service.rejectReturn(actor,borrowId);request.getSession().setAttribute("flash","已拒绝归还申请");}
                    else {service.confirmReturn(actor,borrowId);request.getSession().setAttribute("flash","归还已确认，图书已入库");}
                }
                case "/admin/renew" -> {
                    FormParameters.allow(request,"borrowId","csrfToken");service.renew(actor,FormParameters.id(request,"borrowId"));
                    request.getSession().setAttribute("flash","续借办理成功");
                }
                case "/admin/borrow/archive" -> {
                    FormParameters.allow(request,"borrowId","csrfToken");service.archive(actor,FormParameters.id(request,"borrowId"));
                    request.getSession().setAttribute("flash","归档成功");
                }
                default -> {HttpResponses.notImplemented(request,response);return;}
            }
            response.setStatus(303);response.setHeader("Location",request.getContextPath()+"/admin/borrows");
        } catch(BusinessException ex) {
            if("/admin/borrow".equals(path)&&(ex.getStatus()==400||ex.getStatus()==409)) {
                response.setStatus(ex.getStatus());request.setAttribute("message",ex.getMessage());
                try{showCreate(request,response,service,actor,form==null?Map.of():form);}
                catch(BusinessException optionFailure){HttpResponses.error(request,response,optionFailure.getStatus(),optionFailure.getCode(),optionFailure.getMessage());}
                return;
            }
            HttpResponses.error(request,response,ex.getStatus(),ex.getCode(),ex.getMessage());
        } catch(RuntimeException ex) {
            org.slf4j.LoggerFactory.getLogger(BorrowServlet.class).error("Admin borrow action failed; exceptionType={}",ex.getClass().getSimpleName());
            HttpResponses.error(request,response,500,"INTERNAL_ERROR","操作暂时不可用，请稍后核对结果");
        }
    }

    private void showAdmin(HttpServletRequest request,HttpServletResponse response,BorrowService service,SessionPrincipal actor)throws ServletException,IOException {
        String mode=FormParameters.text(request,"mode");if(mode.isEmpty())mode="list";
        request.setAttribute("homeTitle","借阅管理");request.setAttribute("workspaceSection","borrows");
        if("detail".equals(mode)) {
            FormParameters.allow(request,"mode","id");BorrowView detail=service.detail(actor,FormParameters.id(request,"id"));
            request.setAttribute("borrow",detail);request.getRequestDispatcher("/WEB-INF/views/admin/borrows.jsp").forward(request,response);return;
        }
        if("create".equals(mode)) {
            FormParameters.allow(request,"mode");showCreate(request,response,service,actor,Map.of());return;
        }
        if(!"list".equals(mode))throw new BusinessException(400,"借阅页面模式不合法");
        FormParameters.allow(request,"state","overdueOnly","readerId","archived","page","pageSize","mode","keyword");
        BorrowQuery query=new BorrowQuery();query.setPage(page(request));
        String state=FormParameters.text(request,"state");if(!state.isEmpty())try{query.setState(BorrowState.valueOf(state));}catch(IllegalArgumentException ex){throw new BusinessException(400,"借阅状态不合法");}
        if(!FormParameters.text(request,"readerId").isEmpty())query.setReaderId(FormParameters.id(request,"readerId"));
        if(request.getParameter("overdueOnly")!=null)query.setOverdueOnly(FormParameters.bool(request,"overdueOnly"));
        if(request.getParameter("archived")!=null)query.setArchived(FormParameters.bool(request,"archived"));
        query.setKeyword(FormParameters.text(request,"keyword"));
        request.setAttribute("query",query);request.setAttribute("result",service.search(actor,query));
        request.getRequestDispatcher("/WEB-INF/views/admin/borrows.jsp").forward(request,response);
    }

    private void showCreate(HttpServletRequest request,HttpServletResponse response,BorrowService service,SessionPrincipal actor,Map<String,String> form)throws ServletException,IOException {
        request.setAttribute("homeTitle","办理借书");request.setAttribute("workspaceSection","borrows");request.setAttribute("borrowCreate",Boolean.TRUE);request.setAttribute("form",form);
        request.setAttribute("readers",service.eligibleReaders(actor));request.setAttribute("books",service.borrowableBooks(actor));
        request.getRequestDispatcher("/WEB-INF/views/admin/borrows.jsp").forward(request,response);
    }
    private PageQuery page(HttpServletRequest request) {
        int page=FormParameters.number(request,"page",1),size=FormParameters.number(request,"pageSize",10);
        try{return new PageQuery(page,size);}catch(IllegalArgumentException ex){throw new BusinessException(400,"分页参数不合法");}
    }

    private void reader(HttpServletRequest request,HttpServletResponse response,String path)throws ServletException,IOException {
        BorrowService service=(BorrowService)getServletContext().getAttribute(BorrowService.class.getName());
        ReaderAccountService profiles=(ReaderAccountService)getServletContext().getAttribute(ReaderAccountService.class.getName());
        SessionPrincipal actor=(SessionPrincipal)request.getAttribute("principal");
        if(service==null||profiles==null){HttpResponses.error(request,response,500,"INTERNAL_ERROR","借阅服务暂时不可用");return;}
        if("GET".equals(request.getMethod())) {
            try{showReader(request,response,service,profiles,actor);}
            catch(BusinessException ex){HttpResponses.error(request,response,ex.getStatus(),ex.getCode(),ex.getMessage());}
            catch(RuntimeException ex){
                org.slf4j.LoggerFactory.getLogger(BorrowServlet.class).error("Reader borrow page failed; exceptionType={}",ex.getClass().getSimpleName());
                HttpResponses.error(request,response,500,"INTERNAL_ERROR","我的借阅暂时不可用，请稍后重试");
            }
            return;
        }
        try {
            String contentType=request.getContentType();
            if(contentType==null||!contentType.split(";",2)[0].trim().equalsIgnoreCase("application/x-www-form-urlencoded"))throw new BusinessException(415,"请使用页面表单提交");
            FormParameters.csrf(request);
            switch(path) {
                case "/reader/borrow" -> {FormParameters.allow(request,"bookId","csrfToken");service.borrow(actor,0,FormParameters.id(request,"bookId"));request.getSession().setAttribute("flash","借书办理成功");}
                case "/reader/return" -> {FormParameters.allow(request,"borrowId","csrfToken");service.applyReturn(actor,FormParameters.id(request,"borrowId"));request.getSession().setAttribute("flash","已提交归还申请，请尽快到馆交还；管理员确认前逾期天数仍会累计。");}
                case "/reader/return/cancel" -> {FormParameters.allow(request,"borrowId","csrfToken");service.cancelReturn(actor,FormParameters.id(request,"borrowId"));request.getSession().setAttribute("flash","已取消归还申请");}
                case "/reader/renew" -> {FormParameters.allow(request,"borrowId","csrfToken");service.renew(actor,FormParameters.id(request,"borrowId"));request.getSession().setAttribute("flash","续借办理成功");}
                default -> {HttpResponses.notImplemented(request,response);return;}
            }
            response.setStatus(303);response.setHeader("Location",request.getContextPath()+"/reader/borrows");
        } catch(BusinessException ex){HttpResponses.error(request,response,ex.getStatus(),ex.getCode(),ex.getMessage());}
        catch(RuntimeException ex){
            org.slf4j.LoggerFactory.getLogger(BorrowServlet.class).error("Reader borrow action failed; exceptionType={}",ex.getClass().getSimpleName());
            HttpResponses.error(request,response,500,"INTERNAL_ERROR","操作暂时不可用，请稍后核对结果");
        }
    }

    private void showReader(HttpServletRequest request,HttpServletResponse response,BorrowService service,ReaderAccountService profiles,SessionPrincipal actor)throws ServletException,IOException {
        request.setAttribute("homeTitle","我的借阅");request.setAttribute("workspaceSection","borrows");
        ReaderAccountView profile=profiles.own(actor);request.setAttribute("readerAccount",profile);
        request.setAttribute("canRenew",profile.getApprovalStatus().equals("APPROVED")&&profile.isReaderEnabled());
        String mode=FormParameters.text(request,"mode");if(mode.isEmpty())mode="list";
        if("detail".equals(mode)) {
            FormParameters.allow(request,"mode","id");request.setAttribute("borrow",service.detail(actor,FormParameters.id(request,"id")));
            request.getRequestDispatcher("/WEB-INF/views/reader/borrows.jsp").forward(request,response);return;
        }
        if(!"list".equals(mode))throw new BusinessException(400,"借阅页面模式不合法");
        FormParameters.allow(request,"state","overdueOnly","page","pageSize","mode");
        BorrowQuery query=new BorrowQuery();query.setPage(page(request));String state=FormParameters.text(request,"state");
        if(!state.isEmpty())try{query.setState(BorrowState.valueOf(state));}catch(IllegalArgumentException ex){throw new BusinessException(400,"借阅状态不合法");}
        if(request.getParameter("overdueOnly")!=null)query.setOverdueOnly(FormParameters.bool(request,"overdueOnly"));
        request.setAttribute("query",query);request.setAttribute("result",service.search(actor,query));
        request.setAttribute("overdueSummary",service.overdueSummary(actor));
        request.getRequestDispatcher("/WEB-INF/views/reader/borrows.jsp").forward(request,response);
    }
}
