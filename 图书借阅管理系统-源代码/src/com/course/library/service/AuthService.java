package com.course.library.service;

import com.course.library.dto.*;
import com.course.library.entity.*;
import java.util.Optional;
/** 业务层协作契约；实现须校验身份、对象权限与事务，骨架阶段没有默认成功实现。 */
public interface AuthService {
    /**
     * @param username 登录名
     * @param password 明文口令，不得写日志或回显
     * @param name 姓名
     * @return 新建记录的生成主键
     * @throws IllegalArgumentException 参数不满足契约；业务实现还须定义规则冲突处理
     */
    long register(String username, String password, String name);
    /**
     * @param username 登录名
     * @param password 明文口令，不得写日志或回显
     * @return 当前数据库业务结果
     * @throws IllegalArgumentException 参数不满足契约；业务实现还须定义规则冲突处理
     */
    SessionPrincipal login(String username, String password);
}
