package com.course.library.util;

import java.util.*;

/** 注册及审核字段规则；不改变密码空白，字符串长度按Unicode码点计算。 */
public final class AccountValidation {
    private AccountValidation() { }
    public static Map<String,String> registrationErrors(String username,String password,String name) {
        Map<String,String> errors=new LinkedHashMap<>(LoginValidation.errors(username,password));
        if (password==null || !password.matches("[\\x20-\\x7E]{8,64}")) errors.put("password","密码须为8—64个可打印ASCII字符");
        if (name==null || name.isBlank() || length(name)>50) errors.put("name","姓名须为1—50个字符");
        return errors;
    }
    /** @return 非法状态或拒绝原因的错误提示；allStates仅供管理员完整状态管理。 */
    public static String reviewError(String status,String note,boolean allStates) {
        if (!Set.of("APPROVED","REJECTED").contains(status==null?"":status) && !(allStates && "PENDING".equals(status)))
            return "审核状态不合法";
        if (note!=null && length(note)>200) return "审核原因不能超过200个字符";
        if ("REJECTED".equals(status) && (note==null || note.isBlank())) return "拒绝时必须填写原因";
        return null;
    }
    public static int length(String text) { return text.codePointCount(0,text.length()); }
}
