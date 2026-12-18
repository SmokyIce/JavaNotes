---
title: 今天做什么
date: 2026-12-18
weekday: 周五
milestone: M3 · 数据层
task: W09 Day 3 — 收尾封板（覆盖索引与回表收口 + 34 条断言）
status: 已完成
---

# 今天 · 2026-12-18（周五）· 已完成

> Day 3 不学新东西，只做收口：最后两格知识点按什么口径勾、
> 把这一周的读数写成 34 条断言、给 W09 封板。

## 一、先查的遗留

| 检查项 | 结果 |
| :--- | :--- |
| 清空 `out/` 重编 w09（9 个 java / 12 class，major 61）+ Day 1 三个入口 + PlanDump + Day 2 | ✅ 全 exit=0；`PlanDump` 与 `day1-h2-explain.txt` 零差异；`day2-result.txt` 逐字一致；Day 1 三个入口只差快照在段标题前多出的两行空行 |
| 相邻工程 w08 重编 + 6 个入口 | ✅ 全 exit=0（47 / 38 / 56 / 45 / 41 / 172 行）；w07 `BoardCheck` 60/60 |
| `01-notes` 未勾项 | 只剩 W09 的「覆盖索引」「回表」两格（= 今天的任务）+ W08 最后一格（故意不勾）+ W10 起未解锁 |
| `02-code` 空目录 | 只剩 `w10-explain/` 起三个（未解锁，明天从 w10 建）；`02-code/lab/` 7 个目录仍空（待办挂着） |
| 中断的代码 | 无。12-17 → 12-18 连续第二天，不涉及补课 |

## 二、今天做的三件事

| # | 做什么 | 产出 |
| -: | :--- | :--- |
| 1 | 覆盖索引 / 回表收口：判据一句话 + 对比表（标「推算 / 机制」） | 笔记最后两格结论 + Day 3 第 1~2 小节 |
| 2 | `day3/BoardCheck`：把 Day 1 + Day 2 的结论写成 34 条断言（六段），FAIL 即 `exit=1` | `day3-result.txt`（94 行，34/34，连跑两遍逐字一致）；负向验证 `33/34`、`exit=1` |
| 3 | 同步：笔记 🟩 + 一句话总结 + 参考要点 Q6 + 打卡；`MySQL.md` 4 → 5 题；`PROGRESS.md` 9/48；README / `today.md` / `MILESTONES.md` | 7 份文件 |

- 工程：新增 `day3/BoardCheck.java`（9 个 java / 12 class）；`lib/` 仍是 1 个 jar（`h2-2.2.224.jar`）
- 快照：`day3-result.txt`（94 行）；`./run.sh BoardCheck` 短名可用（`sources.txt` 已刷新为 9 行）
- 断言分段：S1 扫描数 6 / S2 最左前缀 6 / S3 四种失效 5 / S4 树高与每页条数 6 / S5 叶子存什么 7 / S6 回表与覆盖 4

## 三、今天的结论

1. **覆盖索引的判据一句话：SELECT 要的列 ⊆ 索引叶子给的列（索引列 + rowid）。**
   给了就不用回表；没给就得每命中一行回主表查一次。
   `IX_UID` 叶子只有 `rowid=1000 {uid=0}`、value 为 NULL → 只查 `uid` 能覆盖；
   `SELECT *` 要 7 列，叶子里没有 → 命中 100 行就回表 100 次。

2. **口径分两层，不混着说。**
   结构是实测的：`dataMap.get(1000L)` 取回 `整行[1000, 0, 1, '1000', 0, 0, 1]`；
   收益是推算的：命中 100 × 树高 4 = 400 次页访问（覆盖 0 次），标「推算」。
   H2 的 `scanCount` 不数回表（`SELECT *` 与 `SELECT uid` 都是 101，S6-3 又当场验了一次），
   所以 400 不能和实测 101 同表。MySQL 上认 `Extra` 的 `Using index` 和 `Handler_read_rnd_next` 增量。

3. **封板 34 条断言全绿，而且能红。**
   连跑两遍输出逐字一致、`exit=0`；负向验证把 S1-1 的期望改坏 → `33/34`、`exit=1`、封板失败提示。
   断言里不写会抖的值：`map=table.4` / `index.7` 一律不进断言，`PRIMARY_KEY_5` 只打印在 detail 里。

4. **一处措辞收紧**：Day 1 说 `b=? AND a=?` 与 `a=? AND b=?` 是「同一条计划」，
   写断言时发现两边的 node 文本不同（`IX_ABC: A = 1 AND B = 1` vs `IX_ABC: B = 1 AND A = 1`）。
   断言只钉「同一条索引 `IX_ABC`、都扫 101、都命中 100」。

## 四、今天踩的坑

- **负向验证第一次仍是 34/34 通过**：classpath 写了 Git Bash 的 `/tmp/neg-out`，Windows 版 Java 不认，
  加载的还是 `out/` 里的旧 class。换成 `cygpath -w` 的 Windows 路径后立刻 `33/34`、`exit=1`。
  **「改坏了还全绿」先查跑的是哪个 class，再怀疑断言。**
- **「同一条计划」的文本其实不同**：H2 按 WHERE 的书写顺序打印条件。
  断言钉访问路径和代价，不钉 node 字符串 —— 写得比结论还死会误报。
- 34 条断言跑一遍约 5.7 秒（要建 4 次 10 万行表 + 1 次 30 万行表），比前几周慢，
  但换来的是整棵 H2 真树逐页数，值。

## 五、环境备忘

- 跑今天：`./run.sh BoardCheck`（短名在 day1..day5 里找 class）；day1 / day2 入口照旧
- 快照生成用直接 `java`，加 `-Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8`，
  先 `export PATH` 固定 JDK 17；`./run.sh` 会把 `[1/2] javac...` 两行也打进输出
- 本机 MySQL 仍是那个状态（`E:\MySQL\MySQL Server 8.0`，3306 在听，root 密码未知）——
  **没去动它**；W10 开工先只读试连一次

---

# 下一个时间盒（60 分钟）

**W10 Day 1：EXPLAIN 十列先对号（`w10-explain/` 从 `.gitkeep` 建工程）**

> W09 在 H2 上取的是「扫了多少行」这一层读数；W10 要认识 MySQL `EXPLAIN` 那张表里每个字段在回答什么。
> 账号还没拿到，Day 1 先做能做的那半：把列的含义、H2 能对上的读数、只能等 MySQL 的部分分清楚，再攒 10 条案例。

| 时间 | 做什么 | 产出 |
| -: | :--- | :--- |
| 5 分钟 | 只读试连一次 MySQL（仍 `1045` 就继续 H2 口径，不动本机库） | 连不上的原文（或能连就记下来） |
| 15 分钟 | 把 MySQL `EXPLAIN` 每一列（`type` / `possible_keys` / `key` / `key_len` / `rows` / `filtered` / `Extra` …）「回答什么问题」列成一表；标清哪些 H2 能对上（访问路径 / `scanCount` / `index sorted`）、哪些只能等 MySQL | W10 笔记 Day 1 节 + 对照表 |
| 25 分钟 | `ExplainCases`：造 10 条代表性 SQL（全表 / 等值 / 范围 / 跳列 / 函数 / LIKE / 排序 / 低选择性 / 覆盖 …），每条给 H2 计划读数 +「MySQL 这行该看哪一列」 | `w10-explain/` 工程（`lib/` 沿 h2 一个 jar）+ 快照 |
| 10 分钟 | 同步 W10 笔记、`today.md`、`MILESTONES.md`；顺手决定 `lab/04-slow-sql-explain` 是删还是用 | 笔记 + 计划 |

> ⚠️ 提醒：
> - `w10-explain/` 的 `.gitkeep` 先删再建工程；`lib/` 从 w09 拷 `h2-2.2.224.jar`（本机无 Maven）
> - 「MySQL 这行该看哪一列」是**待验的预期**，不是实测；H2 读数照旧标「H2 2.2.224 上实测」
> - 10 条案例要能直接搬进 `mysql-verify.sql`，等账号到位逐条对
