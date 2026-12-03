package com.course.library.service;

import com.course.library.dto.*;
import com.course.library.entity.*;
import java.util.Optional;
/** 业务层协作契约；实现须校验身份、对象权限与事务，骨架阶段没有默认成功实现。 */
public interface RuleService {
    /**
     * @param actor 已验证的当前操作者，业务实现仍须复核权限
     * @return 当前数据库业务结果
     * @throws IllegalArgumentException 参数不满足契约；业务实现还须定义规则冲突处理
     */
    BorrowRule findCurrent(SessionPrincipal actor);
    /**
     * @param actor 已验证的当前操作者，业务实现仍须复核权限
     * @param rule 规则业务数据，默认行固定id为1
     * @param expectedVersion 期望配置版本，过期必须拒绝覆盖
     * @return 当前数据库业务结果
     * @throws IllegalArgumentException 参数不满足契约；业务实现还须定义规则冲突处理
     */
    int save(SessionPrincipal actor, BorrowRule rule, int expectedVersion);
    /**
     * @param actor 已验证的当前操作者，业务实现仍须复核权限
     * @param expectedVersion 期望配置版本，过期必须拒绝覆盖
     * @return 当前数据库业务结果
     * @throws IllegalArgumentException 参数不满足契约；业务实现还须定义规则冲突处理
     */
    int reset(SessionPrincipal actor, int expectedVersion);
}
