-- 图书借阅管理系统：数据导入后只读核验（MySQL 5.7.44）。
-- 不更新业务数据；所有检查在同一只读快照内；请在停止应用写入时验收种子基线。
-- 同一连接沿用导入时@seed_anchor_date；新连接/固定日期导入后请显式指定相同值。
SET NAMES utf8mb4 COLLATE utf8mb4_general_ci;
USE `library_db`;
SET @seed_anchor_date = COALESCE(@seed_anchor_date, DATE(DATE_ADD(UTC_TIMESTAMP(), INTERVAL 8 HOUR)));
START TRANSACTION WITH CONSISTENT SNAPSHOT, READ ONLY;

-- 1. 导入基线：1003 / 1000 / 24 / 480 / 25000 / 1。
SELECT 'sys_user' AS table_name, COUNT(*) AS row_count FROM sys_user
UNION ALL SELECT 'reader', COUNT(*) FROM reader
UNION ALL SELECT 'book_category', COUNT(*) FROM book_category
UNION ALL SELECT 'book', COUNT(*) FROM book
UNION ALL SELECT 'borrow_record', COUNT(*) FROM borrow_record
UNION ALL SELECT 'borrow_rule', COUNT(*) FROM borrow_rule;

-- 2. 状态和时间：基线未还989、当前逾期578、已还24011、已还归档13511。
SELECT @seed_anchor_date AS anchor_date,
       SUM(state='BORROWING') AS current_borrowed,
       SUM(state='BORROWING' AND due_date < DATE(@seed_anchor_date)) AS current_overdue,
       SUM(state='BORROWING' AND due_date = DATE(@seed_anchor_date)) AS due_today,
       SUM(state='RETURNED') AS returned,
       SUM(state='RETURNED' AND archived=1) AS returned_archived,
       MIN(borrow_time) AS earliest_borrow, MAX(borrow_time) AS latest_borrow,
       MIN(return_time) AS earliest_return, MAX(return_time) AS latest_return
FROM borrow_record;

-- 3. 以下异常清单应为零行；额度有且仅有后文单独标注的reader8例外。
SELECT b.id, b.total_stock, b.available_stock, COALESCE(x.n,0) AS borrowing_count
FROM book b LEFT JOIN (
    SELECT book_id, COUNT(*) AS n FROM borrow_record WHERE state='BORROWING' GROUP BY book_id
) x ON x.book_id=b.id
WHERE b.total_stock NOT BETWEEN 0 AND 10000 OR b.available_stock NOT BETWEEN 0 AND b.total_stock
   OR b.available_stock <> b.total_stock - COALESCE(x.n,0);

SELECT reader_id, book_id, COUNT(*) AS duplicate_count FROM borrow_record
WHERE state='BORROWING' GROUP BY reader_id,book_id HAVING COUNT(*) > 1;

SELECT br.id FROM borrow_record br
WHERE br.state NOT IN ('BORROWING','RETURNED')
   OR (br.state='BORROWING' AND (br.return_time IS NOT NULL OR br.return_operator_id IS NOT NULL OR br.archived<>0))
   OR (br.state='RETURNED' AND (br.return_time IS NULL OR br.return_operator_id IS NULL OR br.return_time<br.borrow_time))
   OR br.archived NOT IN (0,1) OR br.renew_count NOT BETWEEN 0 AND br.renew_limit_snapshot
   OR br.renew_days_snapshot NOT BETWEEN 1 AND 90 OR br.renew_limit_snapshot NOT BETWEEN 0 AND 5
   OR br.fine_enabled_snapshot NOT IN (0,1) OR br.fine_rate_snapshot NOT BETWEEN 0 AND 100
   OR br.due_date < DATE(br.borrow_time)
   OR br.borrow_time >= DATE_ADD(DATE(@seed_anchor_date), INTERVAL 1 DAY)
   OR br.return_time >= DATE_ADD(DATE(@seed_anchor_date), INTERVAL 1 DAY);

SELECT br.id FROM borrow_record br
LEFT JOIN reader r ON r.id=br.reader_id LEFT JOIN book b ON b.id=br.book_id
LEFT JOIN sys_user bo ON bo.id=br.borrow_operator_id LEFT JOIN sys_user ro ON ro.id=br.return_operator_id
WHERE r.id IS NULL OR b.id IS NULL OR bo.id IS NULL OR (br.return_operator_id IS NOT NULL AND ro.id IS NULL)
   OR br.borrow_time < r.created_at OR br.borrow_time < b.created_at OR br.borrow_time < bo.created_at
   OR br.return_time < ro.created_at
   OR (bo.role<>'ADMIN' AND bo.id<>r.user_id)
   OR (ro.role<>'ADMIN' AND ro.id<>r.user_id)
   OR (br.state='BORROWING' AND (r.approval_status<>'APPROVED' OR r.deleted<>0 OR b.deleted<>0));

SELECT r.id FROM reader r LEFT JOIN sys_user u ON u.id=r.user_id
WHERE u.id IS NULL OR u.role<>'READER' OR r.reader_no<>CONCAT('R',r.user_id)
   OR r.deleted<>u.deleted OR r.created_at < u.created_at
   OR (r.max_borrow_override IS NOT NULL AND r.max_borrow_override NOT BETWEEN 1 AND 50)
   OR r.approval_status NOT IN ('PENDING','APPROVED','REJECTED')
   OR (r.approval_status='REJECTED' AND CHAR_LENGTH(TRIM(r.approval_note))=0);

SELECT b.id FROM book b LEFT JOIN book_category c ON c.id=b.category_id
WHERE c.id IS NULL OR (b.status='ON_SHELF' AND (c.enabled<>1 OR c.deleted<>0))
   OR (b.deleted=1 AND b.status<>'OFF_SHELF');

SELECT rule.id FROM borrow_rule rule LEFT JOIN sys_user u ON u.id=rule.updated_by
WHERE rule.id<>1 OR (rule.updated_by IS NOT NULL AND (u.id IS NULL OR u.role<>'ADMIN'))
   OR rule.max_borrow NOT BETWEEN 1 AND 50 OR rule.borrow_days NOT BETWEEN 1 AND 180
   OR rule.renew_days NOT BETWEEN 1 AND 90 OR rule.max_renew_count NOT BETWEEN 0 AND 5
   OR rule.block_borrow_when_overdue NOT IN (0,1) OR rule.allow_renew_when_overdue NOT IN (0,1)
   OR rule.fine_enabled NOT IN (0,1) OR rule.daily_fine NOT BETWEEN 0 AND 100 OR rule.version<0;

-- reader8的3>1是额度下调后的遗留借阅；本查询排除该唯一明确例外，应为零行。
SELECT r.id, u.username, x.n AS borrowed, COALESCE(r.max_borrow_override,rule.max_borrow) AS quota
FROM reader r JOIN sys_user u ON u.id=r.user_id JOIN borrow_rule rule ON rule.id=1
JOIN (SELECT reader_id, COUNT(*) AS n FROM borrow_record WHERE state='BORROWING' GROUP BY reader_id) x ON x.reader_id=r.id
WHERE x.n>COALESCE(r.max_borrow_override,rule.max_borrow)
  AND NOT (r.id=8 AND r.max_borrow_override=1 AND x.n=3);

-- 历史同一读者同一ISBN时间区间不能重叠；归还瞬间后可再借。
SELECT a.id AS first_borrow_id,b.id AS second_borrow_id,a.reader_id,a.book_id
FROM borrow_record a JOIN borrow_record b
  ON a.reader_id=b.reader_id AND a.book_id=b.book_id AND a.id<b.id
 AND a.borrow_time<COALESCE(b.return_time,'9999-12-31 23:59:59')
 AND b.borrow_time<COALESCE(a.return_time,'9999-12-31 23:59:59');

-- 4. 分布结果用于分页、筛选、统计、空数据及多年份演示。
SELECT role,enabled,deleted,COUNT(*) AS n FROM sys_user GROUP BY role,enabled,deleted;
SELECT approval_status,enabled,deleted,COUNT(*) AS n FROM reader GROUP BY approval_status,enabled,deleted;
SELECT c.id,c.name,c.enabled,c.deleted,COUNT(b.id) AS title_count,COALESCE(SUM(b.total_stock),0) AS copies
FROM book_category c LEFT JOIN book b ON b.category_id=c.id GROUP BY c.id,c.name,c.enabled,c.deleted ORDER BY c.id;
SELECT DATE_FORMAT(borrow_time,'%Y-%m') AS borrow_month,COUNT(*) AS n,
       SUM(state='BORROWING') AS still_borrowing FROM borrow_record GROUP BY DATE_FORMAT(borrow_time,'%Y-%m') ORDER BY borrow_month;
SELECT renew_limit_snapshot,renew_days_snapshot,fine_enabled_snapshot,fine_rate_snapshot,COUNT(*) AS n
FROM borrow_record GROUP BY renew_limit_snapshot,renew_days_snapshot,fine_enabled_snapshot,fine_rate_snapshot;

-- 5. 指定账号及当前状态；不查询或展示password_hash。
SELECT r.id,u.username,r.reader_no,r.name,r.approval_status,u.enabled AS user_enabled,r.enabled AS reader_enabled,
       r.deleted,COALESCE(r.max_borrow_override,rule.max_borrow) AS quota,COUNT(br.id) AS current_borrowed
FROM reader r JOIN sys_user u ON u.id=r.user_id JOIN borrow_rule rule ON rule.id=1
LEFT JOIN borrow_record br ON br.reader_id=r.id AND br.state='BORROWING'
WHERE r.id<=30 GROUP BY r.id,u.username,r.reader_no,r.name,r.approval_status,u.enabled,r.enabled,r.deleted,
COALESCE(r.max_borrow_override,rule.max_borrow) ORDER BY r.id;

-- 金额为估算，无支付业务；已还以归还日期为终点，不使用当前费率回算历史。
SELECT br.id,br.reader_id,br.book_id,br.state,br.due_date,br.return_time,
       GREATEST(DATEDIFF(COALESCE(DATE(br.return_time),DATE(@seed_anchor_date)),br.due_date),0) AS overdue_days,
       CAST(IF(br.fine_enabled_snapshot=1,
           GREATEST(DATEDIFF(COALESCE(DATE(br.return_time),DATE(@seed_anchor_date)),br.due_date),0)*br.fine_rate_snapshot,0)
           AS DECIMAL(14,2)) AS estimated_fine
FROM borrow_record br WHERE br.reader_id IN (3,4,18,19,23,28,29) ORDER BY br.reader_id,br.id;

COMMIT;
