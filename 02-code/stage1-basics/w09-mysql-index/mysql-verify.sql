-- ============================================================
--  W09 Day 1 · MySQL 版验证脚本（本机暂时跑不了，留着等账号）
--
--  背景：本机装了 MySQL 8.0，3306 在听，但 root 密码不知道，
--        所以 Day 1 的读数是在 H2 上取的（见 day1-result.txt）。
--        H2 的 scanCount 能回答「扫了多少行」，但回答不了
--        「有没有回表」「优化器放没放弃索引」—— 这两件事只能在这里验。
--  Day 2 追加第 9 段：回表（覆盖索引与 SELECT * 的 Handler 增量对比）。
--
--  用法：mysql -u <user> -p < mysql-verify.sql > mysql-result.txt
--        然后跟 day1-result.txt 逐行对照，差异写进笔记「待验点」。
--
--  ⚠️ 只读脚本：只建库 w09lab 和一张表，不碰任何已有库。
-- ============================================================

DROP DATABASE IF EXISTS w09lab;
CREATE DATABASE w09lab DEFAULT CHARACTER SET utf8mb4;
USE w09lab;

-- ---------- 建表：故意先不建二级索引 ----------
CREATE TABLE t (
  id    INT PRIMARY KEY AUTO_INCREMENT,
  uid   INT,
  stat  INT,
  code  VARCHAR(20),
  a     INT,
  b     INT,
  cc    INT
) ENGINE = InnoDB;

-- ---------- 灌 10 万行 ----------
-- 用递归 CTE 生成序号（MySQL 8 支持；5.7 请改用存储过程）
SET SESSION cte_max_recursion_depth = 100001;
INSERT INTO t (uid, stat, code, a, b, cc)
WITH RECURSIVE seq (n) AS (
  SELECT 1 UNION ALL SELECT n + 1 FROM seq WHERE n < 100000
)
SELECT n % 1000, n % 3, CAST(n AS CHAR), n % 100, (n DIV 100) % 10, (n DIV 1000) % 100
FROM seq;

ANALYZE TABLE t;

-- ============================================================
--  读数口径
--
--  H2 的 scanCount   ≈  MySQL 的 Handler_read_next + Handler_read_rnd_next
--     Handler_read_next      按索引顺序读下一行（索引扫 + 范围扫都算它）
--     Handler_read_rnd_next  按数据顺序读下一行（全表扫算它）
--     Handler_read_key       按索引定位一次（等值查询会有几次）
--
--  每次查询前先清零，查完立刻读，中间不许插别的语句 ——
--  这几个是 SESSION 级累加值，不归零就替上一段付账。
-- ============================================================

-- ---------- 1 基线：无索引全表扫 ----------
FLUSH STATUS;
EXPLAIN ANALYZE SELECT * FROM t WHERE uid = 42;
SHOW SESSION STATUS WHERE Variable_name IN
  ('Handler_read_key','Handler_read_next','Handler_read_rnd_next');

-- ---------- 2 建索引后同一个查询 ----------
CREATE INDEX ix_uid ON t (uid);
ANALYZE TABLE t;

FLUSH STATUS;
EXPLAIN ANALYZE SELECT * FROM t WHERE uid = 42;
SHOW SESSION STATUS WHERE Variable_name IN
  ('Handler_read_key','Handler_read_next','Handler_read_rnd_next');

-- ---------- 3 范围 ----------
FLUSH STATUS;
EXPLAIN ANALYZE SELECT * FROM t WHERE uid BETWEEN 40 AND 45;

-- ---------- 4 排序：看 Extra 里有没有 Using filesort ----------
EXPLAIN SELECT * FROM t ORDER BY uid LIMIT 10;
EXPLAIN SELECT * FROM t ORDER BY stat LIMIT 10;

-- ---------- 5 覆盖索引：看 Extra 里有没有 Using index ----------
EXPLAIN SELECT uid FROM t WHERE uid = 42;      -- 期望 Using index
EXPLAIN SELECT *   FROM t WHERE uid = 42;      -- 期望没有 Using index（要回表）
-- 这一组是 H2 量不出来、必须在这里看的地方

-- ---------- 6 低选择性：优化器会不会放弃索引 ----------
CREATE INDEX ix_stat ON t (stat);
ANALYZE TABLE t;
EXPLAIN SELECT * FROM t WHERE stat = 1;
-- 期望 type=ALL（放弃索引）；如果还是 ref，说明这里的选择性还不够低

-- ---------- 7 三种失效 ----------
CREATE INDEX ix_code ON t (code);
ANALYZE TABLE t;

EXPLAIN SELECT * FROM t WHERE UPPER(code) = '42';   -- 函数包列 -> ALL
EXPLAIN SELECT * FROM t WHERE uid + 1 = 43;         -- 运算包列 -> ALL
EXPLAIN SELECT * FROM t WHERE code = 42;            -- 隐式转换 -> ALL（注意警告）
SHOW WARNINGS;
EXPLAIN SELECT * FROM t WHERE code = '42';          -- 对照 -> ref
EXPLAIN SELECT * FROM t WHERE code LIKE '42%';      -- range
EXPLAIN SELECT * FROM t WHERE code LIKE '%42';      -- ALL

-- ---------- 8 最左前缀 ----------
CREATE INDEX ix_abc ON t (a, b, cc);
ANALYZE TABLE t;

EXPLAIN SELECT * FROM t WHERE a = 1 AND b = 1 AND cc = 1;  -- ref, key_len 最大
EXPLAIN SELECT * FROM t WHERE a = 1 AND b = 1;             -- ref, key_len 少 4
EXPLAIN SELECT * FROM t WHERE a = 1;                       -- ref, key_len 再少 4
EXPLAIN SELECT * FROM t WHERE a = 1 AND cc = 1;            -- ref, 但 key_len 只算 a
EXPLAIN SELECT * FROM t WHERE b = 1;                       -- ALL（起点缺失）
EXPLAIN SELECT * FROM t WHERE cc = 1;                      -- ALL
EXPLAIN SELECT * FROM t WHERE b = 1 AND a = 1;             -- 与 a+b 完全同一条计划

-- key_len 就是「用到了几个字节的索引」，是最左前缀最直接的证据：
--   INT 允许 NULL 占 5 字节（4 + 1 标记位），三列全用上应当是 15。
--   这一栏比「扫了多少行」更细 —— 它能告诉你「跳过的列到底有没有参与定位」。

-- ---------- 9 回表：覆盖索引 vs SELECT *，比 Handler 增量（Day 2 追加） ----------
--  H2 上这两条读数一样（Day 1 F 段：都是 101）；MySQL 上应当看得出差别 ——
--  SELECT * 要拿 rowid 回主表取其余列，每次回表都是一次按主键定位。
--  期望：SELECT * 的 Handler_read_key 增量明显更大（每行一次回表）。
FLUSH STATUS;
EXPLAIN ANALYZE SELECT uid FROM t WHERE uid = 42;   -- 覆盖：Extra 有 Using index
SHOW SESSION STATUS WHERE Variable_name IN
  ('Handler_read_key','Handler_read_next','Handler_read_rnd_next');

FLUSH STATUS;
EXPLAIN ANALYZE SELECT * FROM t WHERE uid = 42;     -- 不覆盖：要回表
SHOW SESSION STATUS WHERE Variable_name IN
  ('Handler_read_key','Handler_read_next','Handler_read_rnd_next');

--  对照 H2 Day 2 D 段的推算：命中 100 行 × 树高 4 层 = 400 次页访问（0 次回表为覆盖）。
--  MySQL 上 Handler_read_key 的增量就是「回表次数」的实测版本，拿来替换那个推算值。

-- ---------- 10 W10 Day 1：EXPLAIN 十列对号（10 条案例，2026-12-21 追加） ----------
--  期望值都写在行尾 [待验]；对照 w10-explain/day1-result.txt 的 H2 实测读数。
--  先看列：id / select_type / table / partitions / type / possible_keys / key /
--          key_len / ref / rows / filtered / Extra（8.0 是 12 列，老十列没有 partitions/filtered）。
--  rows 是估算值，要实测另跑 EXPLAIN ANALYZE。

-- C1 全表：cc 只是 ix_abc 第三列，缺 a、b 起点
EXPLAIN SELECT * FROM t WHERE cc = 7;
--  [待验] type=ALL, key=NULL, possible_keys=NULL, Extra=Using where

-- C2 主键等值
EXPLAIN SELECT * FROM t WHERE id = 42;
--  [待验] type=const, key=PRIMARY, key_len=4, ref=const, rows=1

-- C3 二级索引等值（可空 INT：key_len 应为 4+1=5）
EXPLAIN SELECT * FROM t WHERE uid = 42;
--  [待验] type=ref, possible_keys=ix_uid, key=ix_uid, key_len=5, ref=const

-- C4 范围
EXPLAIN SELECT * FROM t WHERE uid BETWEEN 40 AND 45;
--  [待验] type=range, key=ix_uid, key_len=5, ref=NULL, rows≈600

-- C5 最左前缀跳列：key_len 只算 a（5），cc 不参与定位
EXPLAIN SELECT * FROM t WHERE a = 1 AND cc = 1;
--  [待验] type=ref, key=ix_abc, key_len=5, Extra=Using index condition（或 Using where）

-- C6 函数包列：索引失效
EXPLAIN SELECT * FROM t WHERE UPPER(code) = '42';
--  [待验] type=ALL, possible_keys=NULL, key=NULL, Extra=Using where

-- C7 前缀 LIKE：改写成范围（utf8mb4 下 key_len = 20*4+2+1 = 83）
EXPLAIN SELECT * FROM t WHERE code LIKE '42%';
--  [待验] type=range, key=ix_code, key_len=83, Extra=Using index condition / Using where
EXPLAIN SELECT * FROM t WHERE code LIKE '%42';
--  [待验] type=ALL, key=NULL（对照：左通配没有边界）

-- C8 排序 + LIMIT：看 Extra 有没有 Using filesort
EXPLAIN SELECT * FROM t ORDER BY uid LIMIT 10;
--  [待验] type=index, key=ix_uid, rows≈10, Extra 不含 Using filesort

-- C9 低选择性：H2 仍走 IX_STAT；MySQL 可能放弃索引
EXPLAIN SELECT * FROM t WHERE stat = 1;
--  [待验] 两种可能：type=ref/key=ix_stat，或 type=ALL/key=NULL 且 possible_keys=ix_stat

-- C10 覆盖索引：Extra 有没有 Using index
EXPLAIN SELECT uid FROM t WHERE uid = 42;
--  [待验] type=ref, key=ix_uid, Extra=Using index
EXPLAIN SELECT * FROM t WHERE uid = 42;
--  [待验] 对照：Extra 不含 Using index（要回表取其余列）

-- C3 的实测版本（8.0.18+）：rows 估算 vs actual rows
EXPLAIN ANALYZE SELECT * FROM t WHERE uid = 42;

-- ============================================================
--  收尾
-- ============================================================
SELECT COUNT(*) AS total_rows FROM t;
-- 想留着继续玩就别 DROP；跑完想清干净再执行下面一行
-- DROP DATABASE w09lab;
