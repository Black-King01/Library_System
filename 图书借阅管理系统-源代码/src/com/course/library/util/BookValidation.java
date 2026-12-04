package com.course.library.util;

import com.course.library.entity.*;
import java.util.*;

/** 图书表单与Service共用校验；不信任浏览器的required/min等限制。 */
public final class BookValidation {
    private BookValidation() { }
    public record Result(Book book, Map<String,String> errors) { }

    /** @param form 原始文本字段 @return 已规范化实体和逐字段错误，库存服务端字段不接受输入 */
    public static Result parse(Map<String,String> form) {
        Book book=new Book(); Map<String,String> errors=new LinkedHashMap<>();
        String id=text(form,"id");
        if(!id.isEmpty())book.setId(positive(id,"id","图书编号不合法",errors));
        String isbn=text(form,"isbn").replaceAll("[\\s\\p{Z}\\-]","").toUpperCase(Locale.ROOT);
        book.setIsbn(isbn);
        if(!validIsbn(isbn))errors.put("isbn","请输入校验位正确的ISBN-10或ISBN-13");
        book.setTitle(required(form,"title","书名",150,errors));
        book.setAuthor(required(form,"author","作者",100,errors));
        book.setPublisher(required(form,"publisher","出版社",100,errors));
        book.setCategoryId(positive(text(form,"categoryId"),"categoryId","请选择有效分类",errors));
        try {
            String stock=text(form,"totalStock");
            if(!stock.matches("[0-9]+"))throw new NumberFormatException();
            int value=Integer.parseInt(stock);if(value>10000)throw new NumberFormatException();book.setTotalStock(value);
        } catch(NumberFormatException ex) {errors.put("totalStock","总库存必须是0—10000的整数");}
        try {book.setStatus(BookStatus.valueOf(text(form,"status")));}
        catch(IllegalArgumentException ex) {errors.put("status","请选择上架或下架");}
        return new Result(book,Collections.unmodifiableMap(errors));
    }
    /** 供业务层再次校验直接调用的实体，不能依赖Servlet已校验。 */
    public static Result validate(Book book) {
        if(book==null)return parse(Map.of());
        Map<String,String> values=new HashMap<>();
        values.put("id",book.getId()==null?"":book.getId().toString());
        values.put("isbn",book.getIsbn());values.put("title",book.getTitle());values.put("author",book.getAuthor());values.put("publisher",book.getPublisher());
        values.put("categoryId",book.getCategoryId()==null?"":book.getCategoryId().toString());values.put("totalStock",Integer.toString(book.getTotalStock()));
        values.put("status",book.getStatus()==null?"":book.getStatus().name());return parse(values);
    }
    public static boolean validIsbn(String isbn) {
        if(isbn.matches("[0-9]{9}[0-9X]")) {
            int sum=0;for(int i=0;i<10;i++)sum+=(10-i)*(isbn.charAt(i)=='X'?10:isbn.charAt(i)-'0');return sum%11==0;
        }
        if(isbn.matches("97[89][0-9]{10}")) {
            int sum=0;for(int i=0;i<13;i++)sum+=(i%2==0?1:3)*(isbn.charAt(i)-'0');return sum%10==0;
        }
        return false;
    }
    private static String text(Map<String,String> form,String key) {String value=form.get(key);return value==null?"":value.strip();}
    private static String required(Map<String,String> form,String key,String label,int limit,Map<String,String> errors) {
        String value=text(form,key);if(value.isEmpty())errors.put(key,label+"不能为空");
        else if(value.codePointCount(0,value.length())>limit)errors.put(key,label+"不能超过"+limit+"个字符");return value;
    }
    private static Long positive(String value,String key,String message,Map<String,String> errors) {
        try {if(!value.matches("[0-9]+"))throw new NumberFormatException();long id=Long.parseLong(value);if(id<1)throw new NumberFormatException();return id;}
        catch(NumberFormatException ex) {errors.put(key,message);return null;}
    }
}
