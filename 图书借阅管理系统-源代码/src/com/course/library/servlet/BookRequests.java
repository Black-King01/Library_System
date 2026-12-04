package com.course.library.servlet;

import com.course.library.dto.*;
import com.course.library.entity.BookStatus;
import com.course.library.service.BusinessException;
import com.course.library.util.FormParameters;
import javax.servlet.http.HttpServletRequest;

/** 图书HTML与JSON共用同一筛选解析，不能接收客户端可见性/排序字段。 */
final class BookRequests {
    private BookRequests() { }
    static BookQuery query(HttpServletRequest request,boolean catalogOnly) {
        BookQuery query=new BookQuery();query.setOnShelfOnly(catalogOnly);
        try {query.setPage(new PageQuery(FormParameters.number(request,"page",1),FormParameters.number(request,"pageSize",10)));}
        catch(IllegalArgumentException ex){throw new BusinessException(400,"分页参数不合法");}
        query.setKeyword(FormParameters.text(request,"keyword"));
        if(!FormParameters.text(request,"categoryId").isEmpty())query.setCategoryId(FormParameters.id(request,"categoryId"));
        String status=FormParameters.text(request,"status");
        if(!status.isEmpty())try {query.setStatus(BookStatus.valueOf(status));}
        catch(IllegalArgumentException ex){throw new BusinessException(400,"图书状态不合法");}
        return query;
    }
}
