package com.course.library.util;

import com.course.library.service.BusinessException;
import javax.servlet.http.*;
import java.util.Set;

/** 管理表单严格解析；禁止未声明字段、重复字段和隐式布尔值。 */
public final class FormParameters {
    private FormParameters(){}
    public static void allow(HttpServletRequest request,String... names){
        Set<String> allowed=Set.of(names);
        for(var entry:request.getParameterMap().entrySet())if(!allowed.contains(entry.getKey())||entry.getValue().length!=1)
            throw new BusinessException(400,"请求包含重复或未声明的参数");
    }
    public static String text(HttpServletRequest request,String name){String value=request.getParameter(name);return value==null?"":value.strip();}
    public static long id(HttpServletRequest request,String name){
        String value=text(request,name);
        try{if(!value.matches("[0-9]+"))throw new NumberFormatException();long result=Long.parseLong(value);if(result<=0)throw new NumberFormatException();return result;}
        catch(NumberFormatException ex){throw new BusinessException(400,"记录编号不合法");}
    }
    public static boolean bool(HttpServletRequest request,String name){
        String value=request.getParameter(name);
        if("true".equals(value))return true;if("false".equals(value))return false;
        throw new BusinessException(400,"状态字段必须为true或false");
    }
    public static int number(HttpServletRequest request,String name,int fallback){
        if(request.getParameter(name)==null)return fallback;
        try{String value=request.getParameter(name);if(!value.matches("[0-9]+"))throw new NumberFormatException();return Integer.parseInt(value);}
        catch(NumberFormatException ex){throw new BusinessException(400,"分页参数不合法");}
    }
    public static void csrf(HttpServletRequest request){
        HttpSession session=request.getSession(false);String expected=session==null?null:(String)session.getAttribute("csrfToken");
        String[] supplied=request.getParameterValues("csrfToken");
        if(supplied==null||supplied.length!=1||!CsrfUtil.matches(expected,supplied[0]))throw new BusinessException(403,"页面已过期，请刷新后重试");
    }
}
