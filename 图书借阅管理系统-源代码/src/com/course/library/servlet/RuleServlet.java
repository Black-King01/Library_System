package com.course.library.servlet;

import com.course.library.dto.SessionPrincipal;
import com.course.library.entity.BorrowRule;
import com.course.library.entity.Role;
import com.course.library.service.*;
import com.course.library.util.*;
import javax.servlet.ServletException;
import javax.servlet.http.*;
import java.io.IOException;
import java.util.*;

/** 全局借阅规则页面与表单入口；持久化和版本比较由Service处理。 */
public final class RuleServlet extends HttpServlet {
    @Override protected void service(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if(!HttpResponses.validateMethod(request,response))return;
        RuleService service=(RuleService)getServletContext().getAttribute(RuleService.class.getName());
        SessionPrincipal actor=(SessionPrincipal)request.getAttribute("principal");
        if(service==null){HttpResponses.error(request,response,500,"INTERNAL_ERROR","规则服务暂时不可用");return;}
        if("GET".equals(request.getMethod())) {
            try {
                FormParameters.allow(request);
                show(request,response,service,actor,service.findCurrent(actor));
            } catch(BusinessException ex){HttpResponses.error(request,response,ex.getStatus(),ex.getCode(),ex.getMessage());}
            catch(RuntimeException ex){
                org.slf4j.LoggerFactory.getLogger(RuleServlet.class).error("Borrow rule page failed; exceptionType={}",ex.getClass().getSimpleName());
                HttpResponses.error(request,response,500,"INTERNAL_ERROR","规则页面暂时不可用，请稍后重试");
            }
            return;
        }
        if(actor==null||actor.getRole()!=Role.ADMIN){HttpResponses.error(request,response,403,"FORBIDDEN","仅管理员可管理借阅规则");return;}
        String contentType=request.getContentType();
        if(contentType==null||!contentType.split(";",2)[0].trim().equalsIgnoreCase("application/x-www-form-urlencoded")) {
            HttpResponses.error(request,response,415,"VALIDATION_ERROR","请使用页面表单提交");return;
        }
        try {
            FormParameters.csrf(request);
            switch(HttpResponses.path(request)) {
                case "/admin/rules/save" -> save(request,response,service,actor);
                case "/admin/rules/reset" -> reset(request,response,service,actor);
                default -> HttpResponses.notImplemented(request,response);
            }
        } catch(BusinessException ex){HttpResponses.error(request,response,ex.getStatus(),ex.getCode(),ex.getMessage());}
        catch(RuntimeException ex){
            org.slf4j.LoggerFactory.getLogger(RuleServlet.class).error("Borrow rule action failed; exceptionType={}",ex.getClass().getSimpleName());
            HttpResponses.error(request,response,500,"INTERNAL_ERROR","规则操作暂时不可用，请稍后核对结果");
        }
    }

    private void save(HttpServletRequest request,HttpServletResponse response,RuleService service,SessionPrincipal actor)throws ServletException,IOException {
        FormParameters.allow(request,"maxBorrow","borrowDays","renewDays","maxRenewCount","blockBorrowWhenOverdue","allowRenewWhenOverdue","fineEnabled","dailyFine","version","csrfToken");
        Map<String,String> form=new LinkedHashMap<>();
        for(String name:List.of("maxBorrow","borrowDays","renewDays","maxRenewCount","blockBorrowWhenOverdue","allowRenewWhenOverdue","fineEnabled","dailyFine","version"))form.put(name,request.getParameter(name));
        RuleValidation.Result parsed=RuleValidation.parse(form);
        if(!parsed.errors().isEmpty()){response.setStatus(400);request.setAttribute("message","请检查规则字段及版本号。");show(request,response,parsed.rule(),form,parsed.errors(),false);return;}
        try {
            service.save(actor,parsed.rule(),parsed.rule().getVersion());request.getSession().setAttribute("flash","借阅规则保存成功");redirect(request,response);
        } catch(BusinessException ex) {
            if(ex.getStatus()==409){
                BorrowRule latest=service.findCurrent(actor);response.setStatus(409);
                show(request,response,latest,Map.of(),Map.of(),true);return;
            }
            if(ex.getStatus()==400){response.setStatus(400);request.setAttribute("message",ex.getMessage());show(request,response,parsed.rule(),form,Map.of(),false);return;}
            throw ex;
        }
    }

    private void reset(HttpServletRequest request,HttpServletResponse response,RuleService service,SessionPrincipal actor)throws ServletException,IOException {
        FormParameters.allow(request,"version","csrfToken");String raw=FormParameters.text(request,"version");int version;
        try{if(!raw.matches("[0-9]+"))throw new NumberFormatException();version=Integer.parseInt(raw);}
        catch(NumberFormatException ex){throw new BusinessException(400,"规则版本不合法，请刷新页面");}
        try {
            service.reset(actor,version);request.getSession().setAttribute("flash","已恢复默认借阅规则");redirect(request,response);
        } catch(BusinessException ex) {
            if(ex.getStatus()==409){
                BorrowRule latest=service.findCurrent(actor);response.setStatus(409);
                show(request,response,latest,Map.of(),Map.of(),true);return;
            }
            throw ex;
        }
    }

    private void show(HttpServletRequest request,HttpServletResponse response,RuleService service,SessionPrincipal actor,BorrowRule rule)throws ServletException,IOException {
        show(request,response,rule,Map.of(),Map.of(),false);
    }
    private void show(HttpServletRequest request,HttpServletResponse response,BorrowRule rule,Map<String,String> form,Map<String,String> errors,boolean versionConflict)throws ServletException,IOException {
        request.setAttribute("homeTitle","借阅规则");request.setAttribute("workspaceSection","rules");request.setAttribute("rule",rule);
        request.setAttribute("form",form);request.setAttribute("fieldErrors",errors);request.setAttribute("versionConflict",versionConflict);
        request.getRequestDispatcher("/WEB-INF/views/admin/rules.jsp").forward(request,response);
    }
    private void redirect(HttpServletRequest request,HttpServletResponse response) {
        response.setStatus(303);response.setHeader("Location",request.getContextPath()+"/admin/rules");
    }
}
