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
        JdbcBookService service=(JdbcBookService)getServletContext().getAttribute(JdbcBookService.class.getName());
        SessionPrincipal actor=(SessionPrincipal)request.getAttribute("principal");
        Map<String,String> form=null;
        try {
            if(service==null)throw new BusinessException(500,"图书服务暂时不可用");
            if("GET".equals(request.getMethod())){show(request,response,service,actor,path.equals("/admin/books"));return;}
            if(actor==null||actor.getRole()!=Role.ADMIN)throw new BusinessException(403,"仅管理员可维护图书");
            if(path.equals("/admin/book/cover")){uploadCover(request,response,service,actor);return;}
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
                case "/admin/book/cover/remove" -> {
                    FormParameters.allow(request,"id","csrfToken");long coverId=FormParameters.id(request,"id");
                    service.removeCover(actor,coverId);request.getSession().setAttribute("flash","封面已移除");
                    response.setStatus(303);
                    response.setHeader("Location",request.getContextPath()+"/admin/books?mode=edit&id="+coverId);
                    return;
                }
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
    /** 完整请求上限 3 MB，给 multipart 表单开销留余量（接口规范 7.4）。 */
    private static final long MAX_COVER_REQUEST = 3L*1024*1024;
    /**
     * BOOK-06 封面上传：multipart/form-data，字段 bookId、file、csrfToken。
     * 文件写入与数据库更新不是跨资源事务：失败时记录可能的孤立文件名，不虚构原子性。
     */
    private void uploadCover(HttpServletRequest request,HttpServletResponse response,JdbcBookService service,SessionPrincipal actor)
            throws ServletException,IOException {
        String type=request.getContentType();
        if(type==null||!type.toLowerCase(Locale.ROOT).startsWith("multipart/form-data"))throw new BusinessException(415,"请使用图片上传表单提交");
        if(request.getContentLengthLong()>MAX_COVER_REQUEST)throw new BusinessException(413,"上传内容过大，请压缩图片后重试");
        Collection<Part> parts;
        try{parts=request.getParts();}
        catch(IllegalStateException ex){throw new BusinessException(413,"上传内容过大，请压缩图片后重试");}
        catch(ServletException|IOException ex){throw new BusinessException(400,"上传内容不合法，请重新选择图片");}

        Part file=null;int files=0;
        for(Part part:parts){
            String name=part.getName();
            if("file".equals(name)){files++;file=part;continue;}
            if(!Set.of("bookId","csrfToken").contains(name))throw new BusinessException(400,"请求包含未声明的参数");
        }
        if(files!=1)throw new BusinessException(400,"必须且只能上传一张封面图片");
        FormParameters.allow(request,"bookId","csrfToken");
        FormParameters.csrf(request);
        long id=FormParameters.id(request,"bookId");

        String coverName=CoverStorage.from(getServletContext()).save(file);
        try{service.updateCover(actor,id,coverName);}
        catch(RuntimeException ex){
            // 图片已落盘但数据库未更新，按规范记录可能的孤立文件后原样抛给统一错误处理。
            org.slf4j.LoggerFactory.getLogger(BookServlet.class).error("Cover file may be orphaned; bookId={}, coverName={}",id,coverName);
            throw ex;
        }
        request.getSession().setAttribute("flash","封面已更新");
        response.setStatus(303);
        response.setHeader("Location",request.getContextPath()+"/admin/books?mode=edit&id="+id);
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
        // 编辑页需要回显当前封面；新增页没有编号，也就不展示封面上传区。
        String formId=form.get("id");
        if(formId!=null&&formId.matches("[0-9]{1,18}")){
            try{request.setAttribute("coverUrl",service.find(actor,Long.parseLong(formId),false).getCoverUrl());}
            catch(BusinessException ex){request.setAttribute("coverUrl",null);}
        }
        request.getRequestDispatcher("/WEB-INF/views/books/form.jsp").forward(request,response);
    }
}
