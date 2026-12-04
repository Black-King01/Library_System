package com.course.library.service;

import com.course.library.dto.*;
import com.course.library.entity.*;
import java.util.List;
/** 业务层协作契约；实现须校验身份、对象权限与事务，骨架阶段没有默认成功实现。 */
public interface BorrowService {
    /**
     * @param actor 已验证的当前操作者，业务实现仍须复核权限
     * @param targetReaderId 目标读者ID，读者自助时须与身份关联一致
     * @param bookId 目标图书ID
     * @return 新建记录的生成主键
     * @throws IllegalArgumentException 参数不满足契约；业务实现还须定义规则冲突处理
     */
    long borrow(SessionPrincipal actor, long targetReaderId, long bookId);
    /**
     * @param actor 已验证的当前操作者，业务实现仍须复核权限
     * @param borrowId 目标借阅ID
     * @throws IllegalArgumentException 参数不满足契约；业务实现还须定义规则冲突处理
     */
    void returnBook(SessionPrincipal actor, long borrowId);
    /**
     * @param actor 已验证的当前操作者，业务实现仍须复核权限
     * @param borrowId 目标借阅ID
     * @throws IllegalArgumentException 参数不满足契约；业务实现还须定义规则冲突处理
     */
    void renew(SessionPrincipal actor, long borrowId);
    /**
     * @param actor 已验证的当前操作者，业务实现仍须复核权限
     * @param borrowId 目标借阅ID
     * @throws IllegalArgumentException 参数不满足契约；业务实现还须定义规则冲突处理
     */
    void archive(SessionPrincipal actor, long borrowId);
    /**
     * @param actor 已验证的当前操作者，业务实现仍须复核权限
     * @param query 分页筛选，须由Service补齐角色及对象范围
     * @return 经过权限过滤的分页结果
     * @throws IllegalArgumentException 参数不满足契约；业务实现还须定义规则冲突处理
     */
    PageResult<BorrowView> search(SessionPrincipal actor, BorrowQuery query);

    /** 管理借阅列表的单条详情，管理员可查看归档历史。 */
    BorrowView detail(SessionPrincipal actor, long borrowId);

    /** 新建借阅表单只展示当前有资格借阅的读者。 */
    List<ReaderAccountView> eligibleReaders(SessionPrincipal actor);

    /** 新建借阅表单只展示当前上架且有可借库存的图书。 */
    List<BookView> borrowableBooks(SessionPrincipal actor);
}
