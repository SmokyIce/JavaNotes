---
title: 今天做什么
date: 2026-12-21
weekday: 周一
milestone: M3 · 数据层
task: W10 Day 2 — 自己制造慢 SQL + 建索引前后对比
status: 已完成
---

# 今天 · 2026-12-21（周一 · 第二个时间盒）· 已完成

> MySQL 账号还是没到，继续 H2 口径：造 4 条「慢形状」的 SQL，
> 每条只从「只有主键」的表起步，先量无索引时的扫描行数，
> 再加对症索引、改写法、换游标，看扫描数到底变了多少。

## 一、先查的遗留

| 检查项 | 结果 |
| :--- | :--- |
| w10 清空 `out/` 重编（4 个 java）+ `day1.ExplainCases` | ✅ exit=0，除头两行外与 `day1-result.txt` 逐字一致（110 行 + 头 2 行 = 112） |
| 相邻工程 w09 重编 + `day1.PlanDump` / `day2.IndexShape` / `day3.BoardCheck` | ✅ 全 exit=0 |
| 相邻工程 w08 重编 + 6 入口 | ✅ 全 exit=0（47 / 38 / 56 / 45 / 41 / 172 行） |
| 相邻工程 w07 `day5/BoardCheck` | ✅ 60/60 通过，`exit=0` |
| `01-notes` 未勾项 | 只剩 W10 后两格「自己制造慢 SQL」「建索引前后对比」（= 今天的任务）+ W11/W12（未解锁）+ W08 故意不勾的一格 |
| `02-code` 空目录 | 无新增；`lab/` 6 个规划目录仍空（01~03、05~07），待定 |
| 中断的代码 | 无。本时间盒与上午 Day 1 是同一天，不涉及补课 |
| MySQL | 上午刚只读试连过（空密码 + 4 个常见密码全 `1045`），本时间盒没再试；没重置库 |

## 二、今天做的三件事

| # | 做什么 | 产出 |
| -: | :--- | :--- |
| 1 | 写 `day2/SlowSql`：四条慢形状各开一个独立内存库（`w10slow1..4`），从「只有主键」起步；每条都是「无索引 before → 建对症索引 after → 对症处理」；末尾一张总账表 | `day2/SlowSql.java` + `day2-result.txt`（128 行，连跑两遍逐字一致） |
| 2 | 把「MySQL 版怎么验」追加进 `w09-mysql-index/mysql-verify.sql` 第 11 段：另建独立表 `slow_t` 测 before/after + MySQL 8.0.13+ 函数索引 `((UPPER(code)))` `[待验]` | `mysql-verify.sql` 第 11 段 |
| 3 | 同步 W10 笔记（Day 2 整节 7 小节 + 勾后两格 + 踩坑 +5 + 面试 +4 + 参考要点 Q4 + 打卡第二行）、`MySQL.md` 6 → 7 题、`w10-explain/README.md`、`today.md`、`MILESTONES.md` | 6 份文件 |

- 工程：`w10-explain` 共 4 个 java / 6 个 class（`SlowSql` 带内部类 `Step`）；无新增依赖，`lib/` 仍只有 `h2-2.2.224.jar`
- 四条慢形状：S1 大范围（`uid > 10`）、S2 低选择性（`stat = 1`）、S3 函数包列（`UPPER(code) = '42'`）、S4 深分页（`OFFSET 90000`）

## 三、今天的结论

1. **加索引只对「等值 / 窄范围 / 排序 + LIMIT」管用。** 四条慢形状的「建索引后」扫描数：
   S1 100001 → 99001（只省 1000 行）、S2 100001 → 33335（只缩到 1/3）、S3 100001 → 100001（失效，没变）、
   S4 100001 → 90010（免排序了，但 OFFSET 还得数过去）。

2. **对症之后的数字才是重点：**
   - S1 缩窄 `uid >= 991` → 901 / 900（大范围要改范围宽度，不是加索引）；
   - S2 配 `stat = 1 AND uid = 42`，两个索引都在时引擎选 `ix_uid` → 101 / 33；
   - S3 改写成 `code = '42'` → 2 / 1（和 W09 的 2 / 1 对上）；H2 试建表达式索引直接语法报错，改用生成列 `code_u = UPPER(code)` + 索引也必须改写查 `code_u`（2 / 1），**原 SQL 不改照样 100001**；
   - S4 游标 `WHERE uid >= 900 ORDER BY uid LIMIT 10` → 10 / 10；OFFSET 0 / 10000 / 50000 / 90000 → 扫描 10 / 10010 / 50010 / 90010，**索引省的是排序，不是 OFFSET**。

3. **顺手捡到两个 H2 的边界读数（都在同类现象上重复出现）：**
   - **严格大于的边界多扫边界值一整组**：`uid > 10` 99001 vs `uid >= 11` 98901（差 100 = uid=10 那组）；`uid > 900` 110 vs `uid >= 900` 10；缩窄的 `uid > 990` 1001 vs `uid >= 991` 901。读数上等价于「把边界值那组也扫了」，机制未证实，MySQL 是否一样待验。
   - **OFFSET 的扫描数是 `OFFSET + LIMIT`，没有 +1**（90010 不是 90011）：LIMIT 凑够就停，不走 W09 的末尾探测。

4. **MySQL 该看哪一列（全部 `[待验]`，已进 `mysql-verify.sql` 第 11 段）：**
   S1 看 `type`（ALL → range）、`key`、`possible_keys`（范围占 98.9% 时优化器可能放弃索引）；
   S2 看 `type=ref` + `rows≈33333` 这种低选择性信号、`filtered`、`possible_keys` 两条里 `key` 选谁；
   S3 看 `possible_keys / key / key_len=83`，函数索引后 `key=ix_slow_upper`；
   S4 看 `Extra` 有没有 `Using filesort`，要看真实扫描用 `EXPLAIN ANALYZE` 或 `Handler_read_next` 增量。

## 四、今天踩的坑

- **深分页第一版写 `ORDER BY uid, id`**（想给并列一个稳定顺序）→ 加了 `ix_uid` 计划仍是 `T.tableScan` 100001，`index sorted` 没了。
  多带一个 `id` 后排序键和索引顺序对不上；换成 `ORDER BY uid` 才走 `IX_UID` 90010 + `index sorted`。
- **`CREATE INDEX ix_upper ON t(UPPER(code))` 在 H2 直接语法报错**（`expected "ASC, DESC, NULLS, ,, )"`）—— H2 2.2.224 没有函数索引；
  改用生成列模拟后，**原 SQL 不改照样全表**（100001），必须改写成 `code_u = '42'` 才用上索引。
- **预期 `uid > 10` 建索引后扫 98901，实跑 99001**（多 100）→ 换成 `uid >= 11` 才是 98901，才挖出「严格大于多扫边界组」的现象。
- **`Db.rows()` 会把命中行全读一遍**：`uid > 10` 命中 98900 行，H2 内存里很快，但读数是「扫描 100001 / 命中 98900」这一层，与耗时无关。
- 一个临时探针（`slowsql-probe/Probe.java`）用完即删，没留在工程里。

## 五、环境备忘

- 跑今天：`cd 02-code/stage1-basics/w10-explain && ./run.sh SlowSql`（或 `./run.sh day2.SlowSql`）
- 快照 `day2-result.txt` 由直接 `java` 生成（加 `-Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8`），前置头两行与 Day 1 一致
- 本机 MySQL 仍连不上；`lib/` 只有 `h2-2.2.224.jar`，W10 仍不起 Spring

---

# 下一个时间盒（60 分钟）

**W10 Day 3：收尾封板（W10 封板）**

> 照 W09 的样子，把 Day 1 / Day 2 的口述结论写成断言：列对号 + 10 条案例 + 四条慢形状 before/after；
> 写成 `day3/BoardCheck`，任一条不成立即 `exit=1`，并做一次负向验证（改坏一条要能红）。

| 时间 | 做什么 | 产出 |
| -: | :--- | :--- |
| 5 分钟 | 开工回归：w10 清空重编 + `ExplainCases` / `SlowSql`；w09、w08、w07 `BoardCheck` 各跑一遍 | 全 exit=0，无中断代码 |
| 30 分钟 | 写 `day3/BoardCheck`：S1 列对号（12 列关键映射，如 `rows` 是估算、H2 只接住三样）；S2 10 条案例（101 / 2 / 601 / 1001 / 100001 / 1113 / 10 / 33335 / 101）；S3 四条慢形状 before/after（100001→99001 / 33335 / 100001 / 90010；对症 901 / 101 / 2 / 10）；S4 边界现象（`>` 与 `>=` 差 100；OFFSET 线性） | `day3/BoardCheck.java` + `day3-result.txt` |
| 10 分钟 | 负向验证：改坏一条断言 → 要 `exit=1`（注意 Windows 版 Java 不认 `/tmp` 路径，用 `cygpath -w`）；断言里别放 `PRIMARY_KEY_5`、毫秒、会抖的东西 | 失败记录 |
| 15 分钟 | W10 封板：笔记标 🟩 + 七格确认 + 一句话总结（留学员）；`PROGRESS.md` 10/48；`w10/README.md`、`MILESTONES.md`（W10 封板段 + M3 进展）、`today.md`（覆盖为下一个时间盒 = W11 Day 1 MySQL 事务与锁） | 笔记 + 计划 |

> ⚠️ 提醒：
> - `day3/BoardCheck` 的断言只钉「扫描数 / 命中数 / 访问路径不含全表 / index sorted 有无」，**不钉 `PRIMARY_KEY_5`**，不钉计划文本里的条件顺序（W09 Day 3 栽过）。
> - S3 函数包列那条，断言要写清「H2 没有函数索引」这个口径，别把 MySQL 函数索引写进 H2 断言。
> - W11 要开 MySQL 事务与锁，**本机 MySQL 仍 1045** —— 开工先决定继续 H2 还是再试连；H2 能验隔离级别（W07 已做过一版，需按 W11 计划重新对齐）。
