package com.course.library.service;

import com.course.library.dto.*;
import com.course.library.entity.*;
import java.util.Optional;
/** 业务层协作契约；实现须校验身份、对象权限与事务，骨架阶段没有默认成功实现。 */
public interface ReaderService {
    /**
     * @param actor 已验证的当前操作者，业务实现仍须复核权限
     * @param username 登录名
     * @param password 明文口令，不得写日志或回显
     * @param name 姓名
     * @param enabled 该入口控制的启用状态
     * @return 新建记录的生成主键
     * @throws IllegalArgumentException 参数不满足契约；业务实现还须定义规则冲突处理
     */
    long createReader(SessionPrincipal actor, String username, String password, String name, boolean enabled);
    /**
     * @param actor 已验证的当前操作者，业务实现仍须复核权限
     * @param readerId 目标读者ID
     * @param name 姓名
     * @param enabled 该入口控制的启用状态
     * @throws IllegalArgumentException 参数不满足契约；业务实现还须定义规则冲突处理
     */
    void save(SessionPrincipal actor, long readerId, String name, boolean enabled);
    /**
     * @param actor 已验证的当前操作者，业务实现仍须复核权限
     * @param readerId 目标读者ID
     * @param status 目标业务状态
     * @param note 审核原因
     * @throws IllegalArgumentException 参数不满足契约；业务实现还须定义规则冲突处理
     */
    void review(SessionPrincipal actor, long readerId, ApprovalStatus status, String note);
    /**
     * @param actor 已验证的当前操作者，业务实现仍须复核权限
     * @param readerId 目标读者ID
     * @param maxBorrowOverride 单人额度；null沿用全局
     * @throws IllegalArgumentException 参数不满足契约；业务实现还须定义规则冲突处理
     */
    void updateQuota(SessionPrincipal actor, long readerId, Integer maxBorrowOverride);
    /**
     * @param actor 已验证的当前操作者，业务实现仍须复核权限
     * @param readerId 目标读者ID
     * @throws IllegalArgumentException 参数不满足契约；业务实现还须定义规则冲突处理
     */
    void delete(SessionPrincipal actor, long readerId);
}
