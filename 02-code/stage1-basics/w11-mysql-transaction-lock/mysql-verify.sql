-- ============================================================
--  W11 · MySQL 事务与锁 · 待验清单（两会话步骤）
--
--  为什么有这个文件：本机 MySQL 8.0.41（E:\MySQL\MySQL Server 8.0）3306 在听，
--  但 root 密码不知道（空密码 + root/123456/mysql/1234/password 全 1045），也没重置它。
--  W11 两天所有读数都取自 H2 2.2.224 内存库；下面每一条都是 [待验]。
--
--  怎么跑：开两个终端都进 mysql 客户端（建议加 --default-character-set=utf8mb4）：
--      "E:\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p
--    注释里的 [A] = 会话 A 执行，[B] = 会话 B 执行，没标号的用会话 A。
--    每段开始前先把两个会话都 ROLLBACK 干净；段与段之间不要带未提交事务。
--    两个会话都先执行一次：SET SESSION innodb_lock_wait_timeout = 1;（省得干等 50 秒）
--
--  读法约定：跑出来是多少就记多少，别为了对上预期去改结果；
--    超时类报错记「错误码 + 等了多久」，冲突类记「错误码 + 谁被回滚」。
--
--  H2 2.2.224 读数 与 InnoDB 预期对照（预期全部 [待验]）：
--    脏读：            H2 RU 发生 / RC 起挡住             → MySQL 预期一致
--    不可重复读：      H2 RU·RC 发生 / RR·SER 挡住        → MySQL 预期一致
--    幻读（快照计数）：H2 RU·RC 2→3 / RR·SER 2→2           → MySQL RR 快照读预期 2→2；当前读会看到 3
--    丢失更新：        H2 RC 成功 1100 / RR 报 40001 留 555 → MySQL RR 的 UPDATE 是当前读，预期成功 1100
--    当前读撞快照：    H2 RR 的 FOR UPDATE 报 40001        → MySQL RR 的 FOR UPDATE 预期读最新 555，不报错
--    同主键 INSERT：   H2 等锁 50200                       → MySQL 预期等锁 1205；前一个提交后 1062
--    间隙锁：          H2 范围锁挡不住 INSERT              → MySQL RR 预期挡住（1205），RC 预期不挡
--    互等死锁：        H2 40001 整笔回滚一条               → MySQL 预期 1213，回滚 undo 量小的一条
-- ============================================================

-- ============================================================
-- 0. 准备库与表（会话 A）
-- ============================================================
DROP DATABASE IF EXISTS w11lab;
CREATE DATABASE w11lab DEFAULT CHARACTER SET utf8mb4;
USE w11lab;

CREATE TABLE account (
  id INT NOT NULL PRIMARY KEY,
  owner VARCHAR(20) NOT NULL,
  balance INT NOT NULL,
  KEY ix_balance (balance),
  CONSTRAINT ck_balance CHECK (balance >= 0)
) ENGINE=InnoDB;

INSERT INTO account VALUES (1, 'alice', 1000), (2, 'bob', 1000);

SELECT VERSION();
SELECT @@transaction_isolation;
--  [待验] 8.0 默认预期 REPEATABLE-READ
SET SESSION innodb_lock_wait_timeout = 1;   -- [A] 和 [B] 都执行一次

-- 复位用小工具（每段开头在 [A] 执行，[B] 先 ROLLBACK）
-- UPDATE account SET balance = 1000 WHERE id IN (1, 2);
-- DELETE FROM account WHERE id = 3;
-- COMMIT;

-- ============================================================
-- 1. 脏读：RU 能读到未提交，RC 起挡住
-- ============================================================
-- [A] 复位后：
UPDATE account SET balance = 1000 WHERE id IN (1, 2);
COMMIT;

-- [A] 设 RU、开事务、改 999 不提交
SET SESSION TRANSACTION ISOLATION LEVEL READ UNCOMMITTED;
START TRANSACTION;
UPDATE account SET balance = 999 WHERE id = 1;

-- [B] 也设 RU、开事务、读
SET SESSION TRANSACTION ISOLATION LEVEL READ UNCOMMITTED;
START TRANSACTION;
SELECT balance FROM account WHERE id = 1;
--  [待验] 预期读 999（脏读发生，与 H2 一致）

-- [A] 回滚
ROLLBACK;

-- [B] 再读
SELECT balance FROM account WHERE id = 1;
--  [待验] 预期 1000
ROLLBACK;

-- 对照 RC：重复上面，[B] 的级别改成 READ COMMITTED
-- [A] START TRANSACTION; UPDATE account SET balance = 999 WHERE id = 1;
-- [B] SET SESSION TRANSACTION ISOLATION LEVEL READ COMMITTED; START TRANSACTION;
--     SELECT balance FROM account WHERE id = 1;  -- [待验] 预期 1000（挡住）
-- [A] ROLLBACK; [B] ROLLBACK;

-- ============================================================
-- 2. 不可重复读：RC 两次不一样，RR 两次一样
-- ============================================================
-- [A] 复位后，[B] 设 RC：
SET SESSION TRANSACTION ISOLATION LEVEL READ COMMITTED;
START TRANSACTION;
SELECT balance FROM account WHERE id = 1;
--  [待验] 预期 1000

-- [A]
UPDATE account SET balance = 555 WHERE id = 1;
COMMIT;

-- [B]
SELECT balance FROM account WHERE id = 1;
--  [待验] 预期 555（RC 不可重复读发生，与 H2 一致）
ROLLBACK;

-- 对照 RR：
UPDATE account SET balance = 1000 WHERE id = 1;
COMMIT;
-- [B] SET SESSION TRANSACTION ISOLATION LEVEL REPEATABLE READ; START TRANSACTION;
--     SELECT balance FROM account WHERE id = 1;  -- 预期 1000
-- [A] UPDATE account SET balance = 555 WHERE id = 1; COMMIT;
-- [B] SELECT balance FROM account WHERE id = 1;  -- [待验] 预期仍是 1000（RR 挡住）
--     ROLLBACK;

-- ============================================================
-- 3. 幻读：RR 的快照读看不到新行，当前读会看到
-- ============================================================
-- [A] 复位后，[B]（RR）：
START TRANSACTION;
SELECT COUNT(*) FROM account WHERE balance >= 100;
--  [待验] 预期 2

-- [A] 插一行并提交
INSERT INTO account VALUES (3, 'carol', 500);
COMMIT;

-- [B] 快照读（普通 SELECT）
SELECT COUNT(*) FROM account WHERE balance >= 100;
--  [待验] 预期仍是 2（RR 整事务同一份 ReadView，与 H2 的 2→2 一致）

-- [B] 当前读（FOR UPDATE）：会读最新已提交版本，并给区间加 next-key lock
SELECT COUNT(*) FROM account WHERE balance >= 100 FOR UPDATE;
--  [待验] 预期 3（当前读看见新行；H2 上这一句会报 40001，见第 5 段）
ROLLBACK;

-- ============================================================
-- 4. 丢失更新：H2 的 RR 报 40001，InnoDB 的 RR 下 UPDATE 是当前读
-- ============================================================
-- [A] 复位后（balance 回 1000、删 id=3），[B]（RR）：
START TRANSACTION;
SELECT balance FROM account WHERE id = 1;
--  预期 1000

-- [A] 改 555 并提交
UPDATE account SET balance = 555 WHERE id = 1;
COMMIT;

-- [B] 按自己读到的 1000 算 1100 写回
UPDATE account SET balance = 1100 WHERE id = 1;
--  [待验] InnoDB 的 UPDATE 是当前读、读最新已提交 555 再按 SET 表达式写 1100 → 预期成功（不是 H2 的 40001）
COMMIT;
SELECT balance FROM account WHERE id = 1;
--  [待验] 预期 1100（c2 的 555 被覆盖 —— 丢失更新在 InnoDB RR 下照样发生，要靠 FOR UPDATE / 版本号 / 原子更新防）

-- 对照「先锁再算」：
-- [B] START TRANSACTION; SELECT balance FROM account WHERE id = 1 FOR UPDATE;  -- 拿到锁再算
-- [A] UPDATE ... / UPDATE ...（会被挡到 B 提交）
-- [B] UPDATE account SET balance = <读到的新值 + 100> WHERE id = 1; COMMIT;

-- ============================================================
-- 5. 快照什么时候定：第一条一致性读？第一条写也算？
-- ============================================================
-- 5.1 [B]（RR）只 START TRANSACTION 不读；[A] 先提交 444、再提交 333
UPDATE account SET balance = 1000 WHERE id = 1;
COMMIT;
-- [B] SET SESSION TRANSACTION ISOLATION LEVEL REPEATABLE READ; START TRANSACTION;
-- [A] UPDATE account SET balance = 444 WHERE id = 1; COMMIT;
-- [B] SELECT balance FROM account WHERE id = 1;   -- [待验] 预期 444（ReadView 在第一次快照读时创建）
-- [A] UPDATE account SET balance = 333 WHERE id = 1; COMMIT;
-- [B] SELECT balance FROM account WHERE id = 1;   -- [待验] 预期 444
-- [B] COMMIT; SELECT balance FROM account WHERE id = 1;  -- [待验] 预期 333

-- 5.2 先写后读（H2 Day 2 D 段：首读仍是 1000，说明写也定了快照）
UPDATE account SET balance = 1000 WHERE id IN (1, 2);
COMMIT;
-- [B]（RR）START TRANSACTION;
-- [B] UPDATE account SET balance = 800 WHERE id = 2;
-- [A] UPDATE account SET balance = 555 WHERE id = 1; COMMIT;
-- [B] SELECT balance FROM account WHERE id = 1;   -- 记这一行的读数
-- [B] SELECT balance FROM account WHERE id = 2;
--  [待验] id1 预期 555 或 1000 二选一，照实记：
--        555 → InnoDB 的 ReadView 到第一条 SELECT 才建（与 H2 的 1000 不同）
--        1000 → 第一条 UPDATE 就把快照钉住了（与 H2 一致）
--        这正是第 5 段要回答的问题，别猜。
-- [B] COMMIT;

-- 5.3 当前读撞上快照（H2 Day 2 B 段：RR 的 FOR UPDATE 报 40001）
UPDATE account SET balance = 1000 WHERE id = 1;
COMMIT;
-- [B]（RR）START TRANSACTION; SELECT balance FROM account WHERE id = 1;  -- 1000
-- [A] UPDATE account SET balance = 555 WHERE id = 1; COMMIT;
-- [B] SELECT balance FROM account WHERE id = 1;           -- 预期 1000（快照）
-- [B] SELECT balance FROM account WHERE id = 1 FOR UPDATE;
--  [待验] 预期 555、不报错（InnoDB 当前读读最新已提交；H2 在这里报 40001）
-- [B] SELECT balance FROM account WHERE id = 1;           -- [待验] 预期仍是 1000（快照没被当前读改掉）
-- [B] COMMIT;

-- ============================================================
-- 6. 行锁：锁的是行，不是列；不同行互不挡
-- ============================================================
-- [A] 复位后：
START TRANSACTION;
UPDATE account SET balance = 777 WHERE id = 1;

-- [B]
START TRANSACTION;
UPDATE account SET owner = 'alice2' WHERE id = 1;
--  [待验] 同一行、另一列 → 预期等锁 1 秒后 1205 Lock wait timeout exceeded（与 H2 的 50200 对应）

-- [B] 换一行
ROLLBACK;
START TRANSACTION;
UPDATE account SET balance = 666 WHERE id = 2;
--  [待验] 预期成功（不同行不互斥，与 H2 一致）
ROLLBACK;

-- [A] 看此刻的锁（可另开会话 C）
SELECT ENGINE_TRANSACTION_ID, OBJECT_NAME, INDEX_NAME, LOCK_TYPE, LOCK_MODE, LOCK_STATUS, LOCK_DATA
FROM performance_schema.data_locks WHERE OBJECT_NAME = 'account';
--  [待验] 预期看到 PRIMARY 上的 X,REC_NOT_GAP 记录锁（LOCK_DATA=1）；具体列值照实记

-- [A]
ROLLBACK;

-- ============================================================
-- 7. 间隙锁：RR 范围当前读挡住 INSERT；RC 不挡
-- ============================================================
-- 7.1 RR（默认）
UPDATE account SET balance = 1000 WHERE id IN (1, 2);
DELETE FROM account WHERE id = 3;
COMMIT;

-- [A] 范围当前读，不提交
START TRANSACTION;
SELECT * FROM account WHERE balance >= 100 FOR UPDATE;
--  命中 id=1、2；ix_balance 上取 next-key lock

-- [B] 往同一范围 INSERT 新行
START TRANSACTION;
INSERT INTO account VALUES (3, 'carol', 500);
--  [待验] 预期等锁 1 秒后报 1205（被间隙锁挡住；H2 上这一步是「成功」，因为 H2 没有间隙锁）
--  若成功 → 说明当前数据/索引下没锁住，记下来并在 B 端 ROLLBACK 后重看 data_locks 的 LOCK_MODE

-- [A] 观察锁模式（会话 C）：
SELECT OBJECT_NAME, INDEX_NAME, LOCK_TYPE, LOCK_MODE, LOCK_STATUS, LOCK_DATA
FROM performance_schema.data_locks WHERE OBJECT_NAME = 'account';
--  [待验] 预期出现 LOCK_MODE = X / X,REC_NOT_GAP / X,GAP 之类的组合，LOCK_DATA 会带区间端点

-- [A]
ROLLBACK;
-- [B]（如果上面被挡，这里 ROLLBACK 后重试）
ROLLBACK;
START TRANSACTION;
INSERT INTO account VALUES (3, 'carol', 500);
--  [待验] 预期成功（锁释放后）
COMMIT;

-- 7.2 对照 RC：RC 下 InnoDB 对范围扫描基本不加间隙锁
-- [A] SET SESSION TRANSACTION ISOLATION LEVEL READ COMMITTED;
-- [B] SET SESSION TRANSACTION ISOLATION LEVEL READ COMMITTED;
-- [A] START TRANSACTION; SELECT * FROM account WHERE balance >= 100 FOR UPDATE;
-- [B] START TRANSACTION; INSERT INTO account VALUES (4, 'dave', 400);
--  [待验] 预期成功（RC 不挡插入；对比 RR 的 1205）
-- [A] ROLLBACK; [B] ROLLBACK;

-- 7.3 没索引的列做范围条件（反例，可选）：
-- [A] UPDATE account SET balance = balance + 0 WHERE owner = 'alice';  -- owner 没索引
--  [待验] 预期扫全表、锁住所有行/间隙（效果接近锁表）；有索引的 balance 范围只锁那一段
--  这一段用来回答「间隙锁锁多少，看的是走哪条索引」，跑完 ROLLBACK。

-- ============================================================
-- 8. 同一个主键并发 INSERT：等锁 → 前一个提交才 1062
-- ============================================================
-- [A] 复位后：
START TRANSACTION;
INSERT INTO account VALUES (5, 'eve', 500);

-- [B]
START TRANSACTION;
INSERT INTO account VALUES (5, 'eve2', 600);
--  [待验] 预期等锁 1 秒后 1205（重复键检查等 S 锁；H2 对应 50200，当时不是 23505）

-- [A] 回滚
ROLLBACK;

-- [B] 再插同一条
ROLLBACK;
START TRANSACTION;
INSERT INTO account VALUES (5, 'eve2', 600);
--  [待验] 预期成功
COMMIT;

-- 对照「前一个提交」：
-- [A] START TRANSACTION; INSERT INTO account VALUES (6, 'frank', 600); COMMIT;
-- [B] INSERT INTO account VALUES (6, 'frank2', 600);
--  [待验] 预期 1062 Duplicate entry '6' for key 'account.PRIMARY'

-- ============================================================
-- 9. 交叉更新死锁：1213，谁被回滚看 undo 量
-- ============================================================
-- [A] 复位后（清掉 id=5、6，balance 回 1000）：
UPDATE account SET balance = 1000 WHERE id IN (1, 2);
DELETE FROM account WHERE id IN (3, 4, 5, 6);
COMMIT;

-- 两个会话都先把等锁超时改回来（等超时太短会先 1205 而不是 1213）
SET SESSION innodb_lock_wait_timeout = 50;   -- [A] 和 [B] 都执行

-- [A]
START TRANSACTION;
UPDATE account SET balance = 700 WHERE id = 1;

-- [B]
START TRANSACTION;
UPDATE account SET balance = 800 WHERE id = 2;

-- [A] 要 B 手里的 id2 → 等
UPDATE account SET balance = 701 WHERE id = 2;

-- [B] 要 A 手里的 id1 → 撞上环
UPDATE account SET balance = 801 WHERE id = 1;
--  [待验] 预期立刻报 1213 Deadlock found when trying to get lock; try restarting transaction
--        被回滚的是「undo 量小的那条」，不一定是后发起的 B（H2 里固定是后发起的那条）；
--        两边的输出都记下来：谁报 1213、谁随后成功。

-- [A] 若没被回滚：
COMMIT;

-- 观察（会话 C，死锁发生后）：
SHOW ENGINE INNODB STATUS\G
--  [待验] 找 LATEST DETECTED DEADLOCK 段落：两个事务各持什么锁、在等什么锁、谁被回滚
SELECT balance FROM account WHERE id IN (1, 2);
--  [待验] 被回滚那笔的修改全没了；成功那笔的修改留下

-- ============================================================
-- 10. 常用观察视图（排查时贴哪几条）
-- ============================================================
-- 当前事务
SELECT trx_id, trx_state, trx_mysql_thread_id, trx_started, trx_query
FROM information_schema.innodb_trx;

-- 当前持有 / 等待的锁
SELECT ENGINE_TRANSACTION_ID, OBJECT_NAME, INDEX_NAME, LOCK_TYPE, LOCK_MODE, LOCK_STATUS, LOCK_DATA
FROM performance_schema.data_locks;

-- 谁在等谁
SELECT REQUESTING_ENGINE_TRANSACTION_ID, BLOCKING_ENGINE_TRANSACTION_ID,
       REQUESTING_ENGINE_LOCK_ID, BLOCKING_ENGINE_LOCK_ID
FROM performance_schema.data_lock_waits;

-- 注：5.7 用 information_schema.innodb_locks / innodb_lock_waits，8.0 已移除。

-- ============================================================
-- 收尾
-- ============================================================
-- [A] [B] 都 ROLLBACK;
-- DROP DATABASE w11lab;
