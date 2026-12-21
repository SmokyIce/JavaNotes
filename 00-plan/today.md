---
title: 今天做什么
date: 2026-12-21
weekday: 周一
milestone: M3 · 数据层
task: W10 Day 1 — EXPLAIN 十列先对号（列对号 + 10 条案例）
status: 已完成
---

# 今天 · 2026-12-21（周一）· 已完成

> MySQL 账号还是没拿到，所以今天不假装有 MySQL 实测：
> 先把 EXPLAIN 的每一列「回答什么问题」对清楚，
> 再拿 H2 实测 10 条案例，把「H2 能对上的三样」和「只能等 MySQL 的六样」分开。

## 一、先查的遗留

| 检查项 | 结果 |
| :--- | :--- |
| w09 清空 `out/` 重编（9 个 java / 12 class，major 61）+ 六个入口 | ✅ 全 exit=0；`PlanDump` 与 `day1-h2-explain.txt` 逐字一致，`IndexShape`、`BoardCheck`（34/34）与快照一致，`IndexCost` / `IndexFail` / `LeftPrefix` 行数 48 / 51 / 29 与 12-18 一致 |
| 相邻工程 w08 重编 + 6 入口 | ✅ 全 exit=0（47 / 38 / 56 / 45 / 41 / 172 行，与 12-10 记录一致） |
| 相邻工程 w07 `day5/BoardCheck` | ✅ 60/60 通过，`exit=0`（146 行） |
| `01-notes` 未勾项 | 只剩 W10 七格（= 今天的任务）+ W11/W12（未解锁）+ W08 故意不勾的「接入自己的项目」一格 |
| `02-code` 空目录 | `w10-explain/` 只有 `.gitkeep`（今天开工新建）；`lab/` 7 个规划目录仍空 → 今天决定删掉 `04-slow-sql-explain` |
| 中断的代码 | 无。12-18 → 12-21 隔一个周末，按口径不补课 |
| MySQL 试连 | 只读试了一遍（空密码 + `root` / `123456` / `mysql` / `1234`），仍全是 `1045`；没重置库 |

## 二、今天做的三件事

| # | 做什么 | 产出 |
| -: | :--- | :--- |
| 1 | 建 `w10-explain/`（从 `.gitkeep`；`lib/` 只拷 `h2-2.2.224.jar`；`support/{Db,Plan}` 从 w09 拷、包名改 w10）；写 `day1/ExplainCases`：A 列对号（老十列 + 8.0 新增两列 = 12 列）/ B 10 条案例 / C 只能等 MySQL 的清单 | 工程 + `day1-result.txt`（112 行，连跑两遍逐字一致） |
| 2 | 把 10 条 SQL 追加进 `w09-mysql-index/mysql-verify.sql` 第 10 段（带 `[待验]` 预期） | MySQL 版脚本第 10 段 |
| 3 | 同步 W10 笔记（Day 1 整节 6 小节 + 勾五格 + 踩坑 4 条 + 面试 12 条 + 参考要点 Q1~Q3 + 打卡）、`MySQL.md` 5 → 6 题、`w10-explain/README.md`、`today.md`、`MILESTONES.md`；删 `lab/04-slow-sql-explain` 并修引用 | 8 份文件 + 删 1 个空目录 |

- 工程：`w10-explain` 共 3 个 java / 4 个 class（含内部类）；快照由直接 `java` 生成（不用 `./run.sh`，免得 javac 两行进快照）
- 数据与索引同 W09（10 万行；`PRIMARY(id)` / `ix_uid` / `ix_code` / `ix_abc` / `ix_stat`）→ 读数能直接对账

## 三、今天的结论

1. **「EXPLAIN 十列」是老格式，MySQL 8.0 实际 12 列。**
   老十列：`id / select_type / table / type / possible_keys / key / key_len / ref / rows / Extra`；
   5.7 起多了 `partitions` 和 `filtered`。核心是四组：访问路径（`type`/`key`）、候选与代价（`possible_keys`/`key_len`/`ref`）、
   估算（`rows`/`filtered`）、附加动作（`Extra`）。

2. **`rows` 是估算，`scanCount` 是实测；H2 只能接住三样。**
   H2 能对上的：访问路径（对 `type`/`key`）、`scanCount`（对 `rows` 只能比量级）、`index sorted`（对 `Extra` 的免排序）。
   对不上的六样：`possible_keys`、`key_len`、`ref`、`filtered`、优化器会不会放弃索引、`Extra` 全套 + `rows` 估算值。
   这些全部写进清单、标 `[待验]`，等账号到位用 `mysql-verify.sql` 第 10 段实测。

3. **10 条案例的 H2 读数与 W09 Day 1 完全复现（101 / 601 / 1001 / 1113 / 33335）。**
   全表 `cc=7` 100001/1000；主键 `id=42` **`PRIMARY_KEY_5` 扫 2 命中 1**；二级等值 `uid=42` 101/100；
   范围 `uid BETWEEN 40 AND 45` 601/600；跳列 `a=1 AND cc=1` 1001/10；函数包列 100001/1；
   前缀 LIKE 1113/1111；排序 `ORDER BY uid LIMIT 10` 10/10 + `index sorted`；低选择性 `stat=1` 33335/33334；
   覆盖 `SELECT uid` 101/100（与 `SELECT *` 读数一样——`scanCount` 不数回表）。

4. **两条容易写错的细节：**
   - 主键等值的扫描数也是「命中 + 1」：2 = 1 + 1，不是 1；H2 自动把主键索引叫 `PRIMARY_KEY_5`，别当成 MySQL 的 `PRIMARY`。
   - 跳列场景 `a=1 AND cc=1` 的扫描数 1001 和「只用 a」完全一样，命中从 1000 掉到 10 是 `cc` 事后过滤；
     到 MySQL 上看 `key_len = 5`（可空 INT 4+1）就知道只吃到第一列。

5. **`lab/04-slow-sql-explain` 决定了：删。** W10 的 `w10-explain/` 已经覆盖它的用途，不再留空目录占位；
   同步改了 `02-code/lab/README.md` 和 `项目五大难题.md` 的引用，`lab/` 还剩 6 个空目录。

## 四、今天踩的坑

- **主键等值扫描数是 2 不是 1**：第一版文案按「命中 1 行」写成了 1，实跑是 2 —— 才想起「扫描 = 命中 + 1」的末尾探测在主键上也成立。**预期写完先跑一遍再落进笔记。**
- **`PRIMARY_KEY_5` 是 H2 自己起的索引名**，不是固定名也不是 MySQL 的 `PRIMARY`：只用来展示路径，不能写进断言。
- **`SHOW COLUMNS` 式的臆想在 EXPLAIN 上不成立**：原以为「十列」，翻 MySQL 8.0 文档逐个数是 12 列（多了 `partitions` / `filtered`）。
- **试连 MySQL 坚持只读**：`SELECT VERSION();` 跑完看到 `1045` 就停，没有为了实验去重置数据库。

## 五、环境备忘

- 跑今天：`cd 02-code/stage1-basics/w10-explain && ./run.sh`（默认 `ExplainCases`，也支持短名 / `day1.ExplainCases`）
- 快照生成用直接 `java`，加 `-Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8`，先 `export PATH` 固定 JDK 17
- 本机 MySQL 仍连不上；`lib/` 只有 `h2-2.2.224.jar`，W10 仍不起 Spring

---

# 下一个时间盒（60 分钟）

**W10 Day 2：自己制造慢 SQL + 建索引前后对比（`w10-explain/day2/SlowSql`）**

> 昨天把 EXPLAIN 的列对完了；今天倒过来用：先亲手造几条「慢形状」的 SQL，
> 记录建索引前的读数，再加索引看哪个数变了 —— 像是 SQL 版的「加锁前后对照」。
> MySQL 账号还没到，继续用 H2 的 `scanCount` / 命中数量，MySQL 栏留 `[待验]`。

| 时间 | 做什么 | 产出 |
| -: | :--- | :--- |
| 5 分钟 | 开工回归：w10 清空 `out/` 重编 + `ExplainCases`；w09、w08、w07 `BoardCheck` 各跑一遍 | 全 exit=0，无中断代码 |
| 15 分钟 | 造 3~4 条「慢形状」SQL：大范围（`uid > 10` 这种几乎全表）、低选择性（`stat = 1`）、函数包列（`UPPER(code)`）、左通配或深分页；每条先记无索引时的 `scanCount` + 命中数 | 每条一句「为什么慢」 |
| 20 分钟 | 写 `day2/SlowSql`：对每条「建索引前 → 建合适索引后」再量一次，凑成对照表（改了什么索引、扫描数从多少到多少、命中多少、Extra 有没有变）；顺便标 MySQL 该看哪一列 | `day2/SlowSql.java` + `day2-result.txt`（连跑两遍一致） |
| 10 分钟 | 同步：W10 笔记 Day 2 整节 + 勾「自己制造慢 SQL」「建索引前后对比」两格；`mysql-verify.sql` 第 11 段；`MySQL.md` 再 +1；`today.md`、`MILESTONES.md` | 笔记 + 计划 |

> ⚠️ 提醒：
> - 仍只认扫描行数与命中数，不拿毫秒当证据；数字要和 W09 / W10 Day 1 对得上（101 / 601 / 1001 / 1113 / 33335）
> - 加索引要「对症」：函数包列那条，索引加在 `UPPER(code)` 上在 MySQL 8 是函数索引，H2 没有 —— 处理方式要在笔记里写清，不能硬凑
> - 「自己制造慢 SQL」选大范围那条时别真跑全表扫太多次，H2 内存里很快，但仍要记清数据量（10 万）
> - Day 3 预留：照 W09 的样子写 `day3/BoardCheck`（把列对号 + 10 条案例 + 前后对比写成断言），然后 W10 封板
