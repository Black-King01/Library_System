package com.course.library.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import com.course.library.entity.*;
import com.course.library.dto.*;
/** borrow_rule的数据访问契约；实现时仅关闭自己创建的Statement和ResultSet，不能提交或关闭传入连接。 */
public interface RuleDao {
    /**
     * @param connection Service拥有的事务连接；DAO不得提交或关闭
     * @param id 目标记录主键
     * @param forUpdate 是否进行锁定当前读；实现须遵循全局锁顺序
     * @return 匹配记录；未找到为Optional.empty()
     * @throws SQLException 数据访问失败，事务由Service回滚
     */
    Optional<BorrowRule> findById(Connection connection, long id, boolean forUpdate) throws SQLException;
    /**
     * @param connection Service拥有的事务连接；DAO不得提交或关闭
     * @param sharedLock 是否使用MySQL5.7共享锁读取规则
     * @return 匹配记录；未找到为Optional.empty()
     * @throws SQLException 数据访问失败，事务由Service回滚
     */
    Optional<BorrowRule> findCurrent(Connection connection, boolean sharedLock) throws SQLException;
    /**
     * @param connection Service拥有的事务连接；DAO不得提交或关闭
     * @param rule 规则业务数据，默认行固定id为1
     * @param expectedVersion 期望配置版本，过期必须拒绝覆盖
     * @return 更新影响行数，调用方必须检查
     * @throws SQLException 数据访问失败，事务由Service回滚
     */
    int updateIfVersionMatches(Connection connection, BorrowRule rule, int expectedVersion) throws SQLException;
}
