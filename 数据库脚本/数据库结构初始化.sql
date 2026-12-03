-- 图书借阅管理系统：数据库结构初始化脚本
-- 版本：1.0
-- 日期：2026-12-03
-- 依据：项目文档参考/图书借阅管理系统_系统设计说明文档.md，第4章
-- 目标：MySQL 5.7.44；数据库 library_db；6张空表及其索引、外键。
--
-- 使用说明：
-- 1. 仅用于新建教学库或尚无本项目同名表的空库；执行前核对连接实例与库名。
-- 2. 使用支持UTF-8的MySQL客户端执行；不要启用忽略错误继续执行的force选项。
-- 3. 不删除、不清空已有表；表已存在时报错，不使用IF NOT EXISTS掩盖结构差异。
-- 4. 本脚本不是迁移或重建脚本；MySQL 5.7的DDL隐式提交，失败不能整体回滚。
-- 5. 不包含业务数据和账号凭据。后续02_seed.sql需初始化borrow_rule的id=1行，
--    并按实际需要建立虚构演示账号、分类、图书和借阅数据，之后应用才可运行。
-- 6. 不修改全局配置、sql_mode、时区或外键检查开关；不创建数据库用户或授权。
-- 7. 表字段有COMMENT说明。created_at、updated_at、借阅时间和规则快照由Service写入。
--
-- 应用层约束（MySQL 5.7不依赖CHECK，故不以无效约束伪装数据库校验）：
--   a. role、approval_status、status、state及布尔值须按设计白名单校验。
--   b. 0 <= available_stock <= total_stock <= 10000，库存与未归还记录保持一致。
--   c. 同一读者同一ISBN最多一条BORROWING记录；通过事务及锁定当前读保证。
--   d. 归还状态、归还时间、归还操作人及归档标记须一致，不可重复增加库存。
--   e. borrow_rule仅允许id=1，规则范围、version及快照语义由Service保证。
--   f. 用户与读者采用逻辑删除；用户名唯一占位和历史引用保留。

SET NAMES utf8mb4 COLLATE utf8mb4_general_ci;

CREATE DATABASE IF NOT EXISTS `library_db`
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_general_ci;

USE `library_db`;

-- 1. 系统账号：不保存明文密码，不单独保存盐。
CREATE TABLE `sys_user` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    `username` VARCHAR(50) NOT NULL COMMENT '登录名；逻辑删除后仍保留唯一占位',
    `password_hash` VARCHAR(100) NOT NULL COMMENT '完整BCrypt密码哈希，包含盐',
    `role` VARCHAR(10) NOT NULL DEFAULT 'READER' COMMENT '角色：ADMIN管理员、READER读者',
    `enabled` TINYINT(1) NOT NULL DEFAULT 1 COMMENT '账号启用：1是、0否',
    `deleted` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '逻辑删除：1是、0否',
    `created_at` DATETIME NOT NULL COMMENT '账号创建时间，由Service写入',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_username` (`username`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_general_ci
  COMMENT='系统用户账号';

-- 2. 读者档案：管理员账号可以没有档案；公开注册默认为待审核。
CREATE TABLE `reader` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '读者ID',
    `user_id` BIGINT NOT NULL COMMENT '关联账号ID，一对一',
    `reader_no` VARCHAR(32) NOT NULL COMMENT '唯一读者号，由已生成的user_id派生',
    `name` VARCHAR(50) NOT NULL COMMENT '读者姓名',
    `approval_status` VARCHAR(10) NOT NULL DEFAULT 'PENDING' COMMENT '审核：PENDING待审、APPROVED通过、REJECTED拒绝',
    `approval_note` VARCHAR(200) NOT NULL DEFAULT '' COMMENT '审核说明，拒绝时须填写原因',
    `enabled` TINYINT(1) NOT NULL DEFAULT 1 COMMENT '档案启用：1是、0否，独立于账号启停',
    `max_borrow_override` INT NULL DEFAULT NULL COMMENT '读者额度覆盖：NULL沿用全局，否则1至50',
    `deleted` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '逻辑删除：1是、0否，与账号配套处理',
    `created_at` DATETIME NOT NULL COMMENT '档案创建时间，由Service写入',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_reader_user` (`user_id`),
    UNIQUE KEY `uk_reader_no` (`reader_no`),
    CONSTRAINT `fk_reader_user`
        FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_general_ci
  COMMENT='读者档案及审核资格';

-- 3. 图书分类：被图书引用时不允许物理删除。
CREATE TABLE `book_category` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '分类ID',
    `name` VARCHAR(50) NOT NULL COMMENT '唯一分类名称',
    `enabled` TINYINT(1) NOT NULL DEFAULT 1 COMMENT '分类启用：1是、0否，停用前处理上架图书',
    `deleted` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '逻辑删除：1是、0否',
    `created_at` DATETIME NOT NULL COMMENT '分类创建时间，由Service写入',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_category_name` (`name`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_general_ci
  COMMENT='图书分类';

-- 4. 图书：每个ISBN一行，数量管理不等于逐册条码管理。
CREATE TABLE `book` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '图书ID',
    `isbn` VARCHAR(13) NOT NULL COMMENT '规范化ISBN-10或ISBN-13，须验证校验位',
    `title` VARCHAR(150) NOT NULL COMMENT '书名',
    `author` VARCHAR(100) NOT NULL COMMENT '作者',
    `publisher` VARCHAR(100) NOT NULL COMMENT '出版社',
    `category_id` BIGINT NOT NULL COMMENT '图书分类ID',
    `total_stock` INT NOT NULL DEFAULT 0 COMMENT '总库存：0至10000，不得低于当前借出数',
    `available_stock` INT NOT NULL DEFAULT 0 COMMENT '可借库存，由借还事务及总量调整维护',
    `cover_name` VARCHAR(80) NULL DEFAULT NULL COMMENT '封面随机文件名，无封面为NULL，不保存绝对路径',
    `status` VARCHAR(10) NOT NULL DEFAULT 'OFF_SHELF' COMMENT '图书状态：ON_SHELF上架、OFF_SHELF下架',
    `deleted` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '逻辑删除：1是、0否，删除时同时下架',
    `created_at` DATETIME NOT NULL COMMENT '图书创建时间，由Service写入',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_book_isbn` (`isbn`),
    KEY `idx_book_category_status` (`category_id`, `status`, `deleted`),
    CONSTRAINT `fk_book_category`
        FOREIGN KEY (`category_id`) REFERENCES `book_category` (`id`)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_general_ci
  COMMENT='按ISBN管理的图书及库存';

-- 5. 借阅记录：不保存第三种逾期状态，逾期由应还日派生。
CREATE TABLE `borrow_record` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '借阅记录ID',
    `book_id` BIGINT NOT NULL COMMENT '借阅图书ID，创建后不可任意改写',
    `reader_id` BIGINT NOT NULL COMMENT '借阅读者ID，创建后不可任意改写',
    `borrow_operator_id` BIGINT NOT NULL COMMENT '实际借出操作账号ID，可为管理员或读者',
    `return_operator_id` BIGINT NULL DEFAULT NULL COMMENT '实际归还操作账号ID，未归还为NULL',
    `borrow_time` DATETIME NOT NULL COMMENT '借出时间，由Service写入',
    `due_date` DATE NOT NULL COMMENT '应还日期，应还当天不逾期，合规续借时延长',
    `return_time` DATETIME NULL DEFAULT NULL COMMENT '首次归还时间，未归还为NULL',
    `state` VARCHAR(10) NOT NULL DEFAULT 'BORROWING' COMMENT '借阅状态：BORROWING借出、RETURNED已还',
    `renew_count` INT NOT NULL DEFAULT 0 COMMENT '已续借次数，不得超过快照上限',
    `renew_days_snapshot` INT NOT NULL COMMENT '借出时单次续借天数快照：1至90',
    `renew_limit_snapshot` INT NOT NULL COMMENT '借出时续借次数上限快照：0至5',
    `fine_enabled_snapshot` TINYINT(1) NOT NULL COMMENT '借出时是否启用金额估算：1是、0否',
    `fine_rate_snapshot` DECIMAL(10,2) NOT NULL COMMENT '借出时每日估算费率快照：0.00至100.00',
    `archived` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '已还记录归档：1是、0否；不删除历史或改变库存',
    PRIMARY KEY (`id`),
    KEY `idx_borrow_reader_state` (`reader_id`, `state`),
    KEY `idx_borrow_book_state` (`book_id`, `state`),
    KEY `idx_borrow_state_due` (`state`, `due_date`),
    KEY `idx_borrow_operator` (`borrow_operator_id`),
    KEY `idx_return_operator` (`return_operator_id`),
    CONSTRAINT `fk_borrow_book`
        FOREIGN KEY (`book_id`) REFERENCES `book` (`id`)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT `fk_borrow_reader`
        FOREIGN KEY (`reader_id`) REFERENCES `reader` (`id`)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT `fk_borrow_operator`
        FOREIGN KEY (`borrow_operator_id`) REFERENCES `sys_user` (`id`)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT `fk_return_operator`
        FOREIGN KEY (`return_operator_id`) REFERENCES `sys_user` (`id`)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_general_ci
  COMMENT='借阅归还历史及规则快照';

-- 6. 全局借阅规则：id固定为1，不自增；默认行由后续数据初始化脚本插入。
CREATE TABLE `borrow_rule` (
    `id` INT NOT NULL COMMENT '唯一规则主键，应用层限定为1',
    `max_borrow` INT NOT NULL DEFAULT 5 COMMENT '全局借阅额度：1至50',
    `borrow_days` INT NOT NULL DEFAULT 30 COMMENT '初始借期天数：1至180',
    `renew_days` INT NOT NULL DEFAULT 15 COMMENT '单次续借天数：1至90',
    `max_renew_count` INT NOT NULL DEFAULT 1 COMMENT '最大续借次数：0至5，0禁止续借',
    `block_borrow_when_overdue` TINYINT(1) NOT NULL DEFAULT 1 COMMENT '存在当前逾期时禁止新借：1是、0否',
    `allow_renew_when_overdue` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '允许逾期续借：1是、0否',
    `fine_enabled` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '对新借阅启用罚金估算：1是、0否，不涉及支付',
    `daily_fine` DECIMAL(10,2) NOT NULL DEFAULT 0.20 COMMENT '每日估算费率：0.00至100.00',
    `version` INT NOT NULL DEFAULT 0 COMMENT '配置版本，比较更新成功后加1',
    `updated_by` BIGINT NULL DEFAULT NULL COMMENT '最近修改账号ID，初始化可为NULL',
    `updated_at` DATETIME NOT NULL COMMENT '创建或最近修改时间，由Service写入',
    PRIMARY KEY (`id`),
    KEY `idx_rule_updated_by` (`updated_by`),
    CONSTRAINT `fk_rule_updated_by`
        FOREIGN KEY (`updated_by`) REFERENCES `sys_user` (`id`)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_general_ci
  COMMENT='固定单行的全局借阅规则';
