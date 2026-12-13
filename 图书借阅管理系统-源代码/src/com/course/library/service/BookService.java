package com.course.library.service;

import com.course.library.dto.*;
import com.course.library.entity.*;
import java.util.Optional;
/** 业务层协作契约；实现须校验身份、对象权限与事务，骨架阶段没有默认成功实现。 */
public interface BookService {
    /**
     * @param actor 已验证的当前操作者，业务实现仍须复核权限
     * @param book 图书业务数据；库存等服务端字段不能信任客户端
     * @return 新建记录的生成主键
     * @throws IllegalArgumentException 参数不满足契约；业务实现还须定义规则冲突处理
     */
    long save(SessionPrincipal actor, Book book);
    /**
     * @param actor 已验证的当前操作者，业务实现仍须复核权限
     * @param bookId 目标图书ID
     * @param status 目标业务状态
     * @throws IllegalArgumentException 参数不满足契约；业务实现还须定义规则冲突处理
     */
    void changeStatus(SessionPrincipal actor, long bookId, BookStatus status);
    /**
     * @param actor 已验证的当前操作者，业务实现仍须复核权限
     * @param bookId 目标图书ID
     * @throws IllegalArgumentException 参数不满足契约；业务实现还须定义规则冲突处理
     */
    void delete(SessionPrincipal actor, long bookId);
    /**
     * @param actor 已验证的当前操作者，业务实现仍须复核权限
     * @param bookId 目标图书ID
     * @param coverName 服务端生成的32位十六进制文件名；不接受客户端构造的路径
     * @throws IllegalArgumentException 参数不满足契约；业务实现还须定义规则冲突处理
     */
    void updateCover(SessionPrincipal actor, long bookId, String coverName);
    /**
     * 移除封面：只清空数据库字段，磁盘文件按约定保留，便于回溯与排错。
     * @param actor 已验证的当前操作者，业务实现仍须复核权限
     * @param bookId 目标图书ID
     * @throws IllegalArgumentException 参数不满足契约；业务实现还须定义规则冲突处理
     */
    void removeCover(SessionPrincipal actor, long bookId);
    /**
     * @param actor 已验证的当前操作者，业务实现仍须复核权限
     * @param query 分页筛选，须由Service补齐角色及对象范围
     * @return 经过权限过滤的分页结果
     * @throws IllegalArgumentException 参数不满足契约；业务实现还须定义规则冲突处理
     */
    PageResult<BookView> search(SessionPrincipal actor, BookQuery query);
}
