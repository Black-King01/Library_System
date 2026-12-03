package com.course.library.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import com.course.library.entity.*;
import com.course.library.dto.*;
/** sys_user的数据访问契约；实现时仅关闭自己创建的Statement和ResultSet，不能提交或关闭传入连接。 */
public interface UserDao {
    /**
     * @param connection Service拥有的事务连接；DAO不得提交或关闭
     * @param id 目标记录主键
     * @param forUpdate 是否进行锁定当前读；实现须遵循全局锁顺序
     * @return 匹配记录；未找到为Optional.empty()
     * @throws SQLException 数据访问失败，事务由Service回滚
     */
    Optional<User> findById(Connection connection, long id, boolean forUpdate) throws SQLException;
    /**
     * @param connection Service拥有的事务连接；DAO不得提交或关闭
     * @param entity 经过Service校验的持久化实体
     * @return 新建记录的生成主键
     * @throws SQLException 数据访问失败，事务由Service回滚
     */
    long insert(Connection connection, User entity) throws SQLException;
    /**
     * @param connection Service拥有的事务连接；DAO不得提交或关闭
     * @param entity 经过Service校验的持久化实体
     * @return 更新影响行数，调用方必须检查
     * @throws SQLException 数据访问失败，事务由Service回滚
     */
    int update(Connection connection, User entity) throws SQLException;
    /**
     * @param connection Service拥有的事务连接；DAO不得提交或关闭
     * @param username 登录名
     * @return 匹配记录；未找到为Optional.empty()
     * @throws SQLException 数据访问失败，事务由Service回滚
     */
    Optional<User> findByUsername(Connection connection, String username) throws SQLException;
}
