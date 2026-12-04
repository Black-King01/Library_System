package com.course.library.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import com.course.library.entity.*;
import com.course.library.dto.*;
/** borrow_record的数据访问契约；实现时仅关闭自己创建的Statement和ResultSet，不能提交或关闭传入连接。 */
public interface BorrowDao {
    /**
     * @param connection Service拥有的事务连接；DAO不得提交或关闭
     * @param id 目标记录主键
     * @param forUpdate 是否进行锁定当前读；实现须遵循全局锁顺序
     * @return 匹配记录；未找到为Optional.empty()
     * @throws SQLException 数据访问失败，事务由Service回滚
     */
    Optional<BorrowRecord> findById(Connection connection, long id, boolean forUpdate) throws SQLException;
    /** 查询借阅记录中不可变的读者ID和图书ID，用于按固定顺序加锁。 */
    Optional<BorrowRecord> findLockTargets(Connection connection, long id) throws SQLException;
    Optional<BorrowView> findViewById(Connection connection, long id, java.time.LocalDate today) throws SQLException;
    /** 查询读者关联的账号ID；只用于后续按用户ID升序加锁。 */
    Optional<Long> findReaderUserId(Connection connection, long readerId) throws SQLException;
    Optional<Long> findReaderIdByUserId(Connection connection, long userId) throws SQLException;
    /**
     * @param connection Service拥有的事务连接；DAO不得提交或关闭
     * @param entity 经过Service校验的持久化实体
     * @return 新建记录的生成主键
     * @throws SQLException 数据访问失败，事务由Service回滚
     */
    long insert(Connection connection, BorrowRecord entity) throws SQLException;
    /**
     * @param connection Service拥有的事务连接；DAO不得提交或关闭
     * @param entity 经过Service校验的持久化实体
     * @return 更新影响行数，调用方必须检查
     * @throws SQLException 数据访问失败，事务由Service回滚
     */
    int update(Connection connection, BorrowRecord entity) throws SQLException;
    /**
     * @param connection Service拥有的事务连接；DAO不得提交或关闭
     * @param readerId 目标读者ID
     * @param forUpdate 是否进行锁定当前读；实现须遵循全局锁顺序
     * @return 当前数据库业务结果
     * @throws SQLException 数据访问失败，事务由Service回滚
     */
    List<BorrowRecord> findCurrentByReader(Connection connection, long readerId, boolean forUpdate) throws SQLException;
    /**
     * @param connection Service拥有的事务连接；DAO不得提交或关闭
     * @param query 分页筛选，须由Service补齐角色及对象范围
     * @return 经过权限过滤的分页结果
     * @throws SQLException 数据访问失败，事务由Service回滚
     */
    PageResult<BorrowView> search(Connection connection, BorrowQuery query) throws SQLException;
    List<ReaderAccountView> eligibleReaders(Connection connection) throws SQLException;
    List<BookView> borrowableBooks(Connection connection) throws SQLException;
}
