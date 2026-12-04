package com.course.library.util;

import com.course.library.entity.BorrowRule;
import java.math.BigDecimal;
import java.util.*;

/** 管理规则表单字段解析与业务范围校验。 */
public final class RuleValidation {
    private RuleValidation() { }
    public record Result(BorrowRule rule,Map<String,String> errors) { }

    /** 解析完整规则表单；DAO内部字段不从请求接收。 */
    public static Result parse(Map<String,String> form) {
        BorrowRule rule=new BorrowRule();Map<String,String> errors=new LinkedHashMap<>();
        rule.setMaxBorrow(integer(form,"maxBorrow",1,50,errors));
        rule.setBorrowDays(integer(form,"borrowDays",1,180,errors));
        rule.setRenewDays(integer(form,"renewDays",1,90,errors));
        rule.setMaxRenewCount(integer(form,"maxRenewCount",0,5,errors));
        rule.setBlockBorrowWhenOverdue(bool(form,"blockBorrowWhenOverdue",errors));
        rule.setAllowRenewWhenOverdue(bool(form,"allowRenewWhenOverdue",errors));
        rule.setFineEnabled(bool(form,"fineEnabled",errors));
        rule.setDailyFine(decimal(form,"dailyFine",errors));
        rule.setVersion(version(form.get("version"),errors));
        return new Result(rule,Collections.unmodifiableMap(errors));
    }

    /** Service再次校验实体调用方提供的每个字段。 */
    public static Map<String,String> validate(BorrowRule rule) {
        if(rule==null)return parse(Map.of()).errors();
        Map<String,String> values=new HashMap<>();values.put("maxBorrow",Integer.toString(rule.getMaxBorrow()));values.put("borrowDays",Integer.toString(rule.getBorrowDays()));
        values.put("renewDays",Integer.toString(rule.getRenewDays()));values.put("maxRenewCount",Integer.toString(rule.getMaxRenewCount()));
        values.put("blockBorrowWhenOverdue",Boolean.toString(rule.isBlockBorrowWhenOverdue()));values.put("allowRenewWhenOverdue",Boolean.toString(rule.isAllowRenewWhenOverdue()));
        values.put("fineEnabled",Boolean.toString(rule.isFineEnabled()));values.put("dailyFine",rule.getDailyFine()==null?"":rule.getDailyFine().toPlainString());
        values.put("version",Integer.toString(rule.getVersion()));return parse(values).errors();
    }

    private static int integer(Map<String,String> form,String name,int min,int max,Map<String,String> errors) {
        String value=clean(form.get(name));
        try {if(!value.matches("[0-9]+"))throw new NumberFormatException();int parsed=Integer.parseInt(value);if(parsed<min||parsed>max)throw new NumberFormatException();return parsed;}
        catch(NumberFormatException ex){errors.put(name,"数值范围必须为"+min+"—"+max);return min;}
    }
    private static boolean bool(Map<String,String> form,String name,Map<String,String> errors) {
        String value=form.get(name);if("true".equals(value))return true;if("false".equals(value))return false;
        errors.put(name,"请选择明确的启用或停用状态");return false;
    }
    private static BigDecimal decimal(Map<String,String> form,String name,Map<String,String> errors) {
        String value=clean(form.get(name));
        try {
            if(!value.matches("[0-9]{1,3}(?:\\.[0-9]{1,2})?"))throw new NumberFormatException();
            BigDecimal parsed=new BigDecimal(value);if(parsed.compareTo(BigDecimal.ZERO)<0||parsed.compareTo(new BigDecimal("100.00"))>0)throw new NumberFormatException();
            return parsed.setScale(2);
        } catch(NumberFormatException ex){errors.put(name,"金额范围为0.00—100.00，最多两位小数");return new BigDecimal("0.00");}
    }
    private static int version(String value,Map<String,String> errors) {
        String text=clean(value);
        try {if(!text.matches("[0-9]+"))throw new NumberFormatException();return Integer.parseInt(text);}
        catch(NumberFormatException ex){errors.put("version","规则版本不合法，请刷新页面");return 0;}
    }
    private static String clean(String value){return value==null?"":value.strip();}
}
