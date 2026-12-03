package com.course.library.service;

import com.course.library.dto.*;
import com.course.library.entity.*;
import java.util.Optional;
/** 业务层协作契约；实现须校验身份、对象权限与事务，骨架阶段没有默认成功实现。 */
public interface CategoryService {
    /**
     * @param actor 已验证的当前操作者，业务实现仍须复核权限
     * @param category 分类业务数据
     * @return 新建记录的生成主键
     * @throws IllegalArgumentException 参数不满足契约；业务实现还须定义规则冲突处理
     */
    long save(SessionPrincipal actor, BookCategory category);
    /**
     * @param actor 已验证的当前操作者，业务实现仍须复核权限
     * @param categoryId 经过校验的业务参数
     * @throws IllegalArgumentException 参数不满足契约；业务实现还须定义规则冲突处理
     */
    void delete(SessionPrincipal actor, long categoryId);
}
