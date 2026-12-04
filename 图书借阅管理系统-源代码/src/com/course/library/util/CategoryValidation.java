package com.course.library.util;

import com.course.library.entity.BookCategory;
import java.util.*;

/** 分类名称/ID/显式布尔校验，供表单和Service共用。 */
public final class CategoryValidation {
    private CategoryValidation() { }
    public record Result(BookCategory category,Map<String,String> errors) { }
    /** @return 去两端空白后的分类及全部字段错误；未知/重复参数由Servlet先拒绝。 */
    public static Result parse(Map<String,String> form) {
        BookCategory category=new BookCategory();Map<String,String> errors=new LinkedHashMap<>();
        String name=form.get("name");name=name==null?"":name.strip();category.setName(name);
        if(name.isEmpty())errors.put("name","分类名称不能为空");
        else if(name.codePointCount(0,name.length())>50)errors.put("name","分类名称不能超过50个字符");
        String enabled=form.get("enabled");
        if("true".equals(enabled))category.setEnabled(true);
        else if("false".equals(enabled))category.setEnabled(false);
        else errors.put("enabled","启用状态必须明确选择true或false");
        String id=form.get("id");id=id==null?"":id.strip();
        if(!id.isEmpty())try {
            if(!id.matches("[0-9]+"))throw new NumberFormatException();long value=Long.parseLong(id);if(value<1)throw new NumberFormatException();category.setId(value);
        }catch(NumberFormatException ex){errors.put("id","分类编号不合法");}
        return new Result(category,Collections.unmodifiableMap(errors));
    }
    /** Service再次校验直接实体调用，忽略客户端时间和deleted等内部字段。 */
    public static Result validate(BookCategory category) {
        if(category==null)return parse(Map.of());Map<String,String> form=new HashMap<>();
        form.put("id",category.getId()==null?"":category.getId().toString());form.put("name",category.getName());form.put("enabled",Boolean.toString(category.isEnabled()));return parse(form);
    }
}
