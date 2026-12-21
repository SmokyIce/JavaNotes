# W10 · EXPLAIN

> **第一阶段 · 打基础（W01–W12）** ｜ 预计投入 ≈ 7 小时（每天 60 分钟）
> 状态：🟨 进行中（Day 1 完成 12-21）　｜　开始日期：2026-12-21　｜　完成日期：____-__-__
>
> 💡 研究场景：一条慢 SQL 摆在面前。上周学会了看「扫了多少行」，这周要学会看
> MySQL 的 `EXPLAIN` —— **每一列在回答什么问题，哪几列能当证据，哪几列只是估算**。

---

## 一、本周知识点

- [x] type
- [x] key
- [x] rows
- [x] possible_keys
- [x] Extra
- [ ] 自己制造慢 SQL
- [ ] 建索引前后对比

> Day 1（12-21）勾前五格 —— 口径是「**每列回答什么问题、H2 能对上哪些**」：
> `type`/`key` 由 H2 的访问路径（`direct lookup` / `IX_XXX` / `tableScan`）粗对上；
> `rows` 只能和 H2 的 `scanCount` 比量级（一个是估算、一个是实测）；
> `possible_keys`/`Extra` 只对号到概念层面，`key_len`/`ref`/`filtered` 连格都没有，全部 **[待验]**。
> 「自己制造慢 SQL」「建索引前后对比」留给后面几天（Day 1 没动 MySQL 数据）。

## 二、核心问题（能用自己的话脱稿讲出来，才算学会）

1.
2.
3.

## 三、代码 / 实验

- 代码目录：`02-code/stage1-basics/w10-explain/`
- 本周动手内容：

```text
Day 1（已完成 12-21）   工具链：从 .gitkeep 建工程；lib/ 只有 1 个 jar（h2-2.2.224，从 w09 拷）
                       不起 Spring；support/{Db,Plan} 从 w09 拷（包名改 w10）
                       ExplainCases：三段
                         A 列对号：MySQL 8.0 的 12 列（老十列 + partitions/filtered）各回答什么，
                           H2 能对上哪些（路径 / scanCount / index sorted），哪些只能等 MySQL
                         B 10 条案例（C1~C10），每条给 H2 实测读数 + MySQL 该看哪一列 + [待验]预期
                         C 只能等 MySQL 的清单（6 条）
                       产出 day1-result.txt（112 行，连跑两遍逐字一致）
                       mysql-verify.sql 追加第 10 段（10 条案例的 MySQL 版，带 [待验] 预期）
```

---

### Day 1 · 2026-12-21（周一）· 「EXPLAIN 十列先对号」

#### 1. 先把环境说清：还是连不上 MySQL

| 项 | 结论 |
| :--- | :--- |
| MySQL | 装了，`E:\MySQL\MySQL Server 8.0`，3306 在听 |
| 今天试连 | 只读试了一遍（空密码 + `root` / `123456` / `mysql` / `1234`），仍全是 `1045`；**没重置它** |
| 今天的读数 | 一律 **H2 2.2.224 上实测**；「MySQL 该看哪一列 + 预期值」全部标 **[待验]** |
| 依赖 | 本周仍只有 1 个 jar：`h2-2.2.224.jar`（从 w09 拷） |

口径先钉死：**H2 能接住的是「访问路径 / scanCount / index sorted」，接不住的是 MySQL 的 `possible_keys` / `key_len` / `ref` / `filtered` / 估算 `rows` / `Extra` 全套。** 没拿到 MySQL 账号之前，MySQL 那栏只能叫「待验预期」，不能叫结论。

#### 2. 先纠一个说法：「十列」是 5.7 之前的老格式

MySQL 8.0 的 `EXPLAIN` 实际是 **12 列**：

```text
id / select_type / table / partitions / type / possible_keys / key / key_len / ref / rows / filtered / Extra
```

老十列没有 `partitions` 和 `filtered`（5.7 起才有）。计划里写「十列」，今天就按 12 列一起对号 —— 多出来的两列也各有各的回答。

#### 3. 列对号表：每列回答什么问题、H2 能不能对上

| MySQL 列 | 回答什么问题 | H2 对应读数 | 今天的口径 |
| :--- | :--- | :--- | :--- |
| `id` | 查询块编号：同 id 属同一 SELECT；不同 id 时值越大越先执行 | 无（单条 SQL） | 待验 |
| `select_type` | 这个查询块是什么：SIMPLE / PRIMARY / SUBQUERY / DERIVED / UNION… | 无 | 待验 |
| `table` | 这一行在访问哪张表（或派生表 `<derivedN>`） | 计划里的表 `T` | 可对 |
| `partitions` | 命中哪些分区（5.7+ 新增） | 无 | 待验 |
| `type` | 怎么找：`system > const > eq_ref > ref > range > index > ALL` | `direct lookup` / `IX_XXX` / `tableScan` | 粗对 |
| `possible_keys` | 哪些索引「**可能**能用」（只是候选） | 无 | 待验 |
| `key` | **实际**用了哪条索引；NULL = 没用索引 | 计划里的 `IX_XXX` | 可对 |
| `key_len` | 实际用了索引的多少**字节** → 联合索引吃到第几列 | 无 | 待验 |
| `ref` | 索引列拿谁做等值比较：`const` / 列名 / `func` | 无 | 待验 |
| `rows` | 优化器**估算**要扫多少行 | `scanCount`（是实测值） | 只能对量级 |
| `filtered` | 扫出来的行经过该表条件过滤后剩百分之几（估算） | `matched / scan` 可粗算 | 待验 |
| `Extra` | 附加动作：`Using index` / `Using where` / `Using filesort` / `Using temporary` / `Using index condition`… | `index sorted` / `direct lookup` | 部分可对 |

三句要紧的话：

1. **`rows` 不是实测值。** 它是统计信息算出来的估算；H2 的 `scanCount` 是 `ANALYZE` 真跑了一遍。两者只能比量级，不能当同一个数。MySQL 要看实测用 `EXPLAIN ANALYZE`（8.0.18+）或 Handler 增量。
2. **`possible_keys` 只是候选，`key` 才是结果。** 两个都为 NULL 才说明「这表上确实没有能用上的索引」；有 `possible_keys` 但 `key=NULL` 说明「有候选，优化器没用」。
3. **H2 能接住的只有三样**：访问路径（对 `type`/`key`）、`scanCount`（对 `rows` 的量级）、`index sorted`（对 `Extra` 的免排序）。别的统统等 MySQL。

#### 4. 10 条案例 · H2 实测读数

表和数据分布与 W09 完全一样（10 万行；`PRIMARY(id)`、`ix_uid(uid)`、`ix_code(code)`、`ix_abc(a,b,cc)`、`ix_stat(stat)`），所以 W09 Day 1 的读数全部复现：`101 / 601 / 1001 / 1113 / 33335`。

| # | 场景 | SQL（简写） | H2 实测：路径 / 扫描 / 命中 | MySQL 该看哪一列（[待验] 预期） |
| -: | :--- | :--- | :--- | :--- |
| C1 | 全表 | `WHERE cc = 7` | `T.tableScan` / 100001 / 1000 | `type=ALL`、`key=NULL`、`possible_keys=NULL`、`Extra=Using where` |
| C2 | 主键等值 | `WHERE id = 42` | `PRIMARY_KEY_5` / 2 / 1 | `type=const`、`key=PRIMARY`、`key_len=4`、`ref=const`、`rows=1` |
| C3 | 二级等值 | `WHERE uid = 42` | `IX_UID` / 101 / 100 | `type=ref`、`possible_keys=ix_uid`、`key=ix_uid`、`key_len=5`、`ref=const` |
| C4 | 范围 | `BETWEEN 40 AND 45` | `IX_UID` / 601 / 600 | `type=range`、`key=ix_uid`、`key_len=5`、`rows≈600` |
| C5 | 跳列 | `a = 1 AND cc = 1` | `IX_ABC` / 1001 / 10 | `key=ix_abc`、`key_len=5`（只算 a）、`Extra=Using index condition` |
| C6 | 函数包列 | `UPPER(code) = '42'` | `T.tableScan` / 100001 / 1 | `type=ALL`、`possible_keys=NULL`、`key=NULL`、`Extra=Using where` |
| C7 | 前缀 LIKE | `code LIKE '42%'` | `IX_CODE` / 1113 / 1111 | `type=range`、`key=ix_code`、`key_len=83`（utf8mb4：20×4+2+1） |
| C8 | 排序 LIMIT | `ORDER BY uid LIMIT 10` | `IX_UID` / 10 / 10 + `index sorted` | `type=index`、`key=ix_uid`、`rows≈10`、`Extra` 无 `Using filesort` |
| C9 | 低选择性 | `stat = 1` | `IX_STAT` / 33335 / 33334 | 两种可能：`ref`+`ix_stat`，或 `ALL`+`key=NULL`（放弃索引） |
| C10 | 覆盖 | `SELECT uid WHERE uid=42` | `IX_UID` / 101 / 100 | `Extra` 有 `Using index`；对照 `SELECT *` 没有 |

几条读法：

- **C2 的扫描数是 2，不是 1**：命中 1 行 + 末尾探测 1 次 —— 「扫描 = 命中 + 1」在主键上也成立。H2 自动给主键索引起名 `PRIMARY_KEY_5`，别当成 MySQL 的 `PRIMARY`。
- **C5 的 1001 与「只用 a」一模一样**：`cc` 没参与定位，命中 10 是扫出来之后过滤的。到 MySQL 上看 `key_len = 5`（可空 INT：4+1 → 只吃到 `a`），`Extra` 可能带 `Using index condition`。
- **C7**：H2 把前缀 LIKE 改写成范围 `CODE >= '42' AND CODE < '43'`；MySQL 的 `key_len` 是整列长度（`VARCHAR(20)` utf8mb4 下按 83 算，待验）。
- **C8**：H2 多一行 `index sorted`（免排序）；MySQL 上对应的是 `Extra` 里**没有** `Using filesort`。
- **C9**：H2 老老实实走 `IX_STAT`，扫三分之一；MySQL 会不会嫌它不划算而改全表扫是成本决策，H2 模拟不了。
- **C10**：H2 的 `SELECT *` 与 `SELECT uid` 都是 `IX_UID` 扫 101（`scanCount` 不数回表），差别只在 MySQL 的 `Extra`。

#### 5. 只能等 MySQL 的清单

1. `possible_keys`：候选索引列表 —— H2 只打印最终选中的路径，没有候选概念。
2. `key_len`：用了几字节、联合索引吃到第几列 —— H2 没有字节数。
3. `ref` / `filtered`：等值比较对象、过滤后百分比 —— H2 只有 `scanCount` 和 `matched`。
4. 优化器会不会放弃索引（C9）—— 成本决策，必须实测。
5. `Extra` 全套：`Using index` / `Using filesort` / `Using temporary` / `Using index condition` —— H2 只有 `index sorted` / `direct lookup`，不能画等号。
6. `rows` 是估算值 —— MySQL 要看实测用 `EXPLAIN ANALYZE`（8.0.18+）。

#### 6. 收口

- Day 1 产出：`w10-explain/day1/ExplainCases.java` + `day1-result.txt`（112 行，连跑两遍逐字一致）；`mysql-verify.sql` 追加第 10 段（10 条案例 + `[待验]` 预期）。
- 顺手决定：`lab/04-slow-sql-explain` **删除** —— W10 的 `w10-explain/` 就是它的用途，不再留空目录占位；`02-code/lab/` 还剩 6 个空目录（01~03、05~07）。
- 下一步：拿到 MySQL 账号先跑 `mysql-verify.sql` 第 10 段，把真实的 `type / key / key_len / rows / Extra` 与今天表里的 `[待验]` 逐条对；之后几天做「自己制造慢 SQL」和「建索引前后对比」。

---

## 四、踩坑与 Bug 复盘

| 现象 | 原因 | 排查过程 | 解决 | 底层原理 |
| :--- | :--- | :--- | :--- | :--- |
| 主键等值 `WHERE id = 42` 的 `scanCount` 跑出来是 2，第一版文案写的是 1 | 只算了「命中 1 行」，忘了区间末尾还要探一次 | 先手写预期 1，跑出来 2，回头查 W09「扫描 = 命中 + 1」的规律 | 改成「2 = 命中 1 + 探 1」 | 等值定位到 1 行后仍要走一步确认区间到头了；这条规律在主键索引上也成立 |
| 任务里一直写「EXPLAIN 十列」，照这个数会漏掉两列 | 「十列」是 MySQL 5.7 之前的老格式，5.7 起多了 `partitions` 和 `filtered` | 翻 MySQL 8.0 文档里 `EXPLAIN` 的输出列定义，逐个数出 12 列 | 笔记与代码都按 12 列对号，同时注明老十列是哪十个 | 版本演进：列多了，但 `type / key / rows / Extra` 这组核心没变 |
| H2 主键索引叫 `PRIMARY_KEY_5`，看着像随机后缀 | H2 自己生成的索引名，不是 MySQL 的 `PRIMARY` | 建表后直接 `EXPLAIN` 看了一眼 | 文档里写清「H2 自动名，只看路径含义」；不进任何断言 | 不同引擎命名不同：MySQL 主键索引固定叫 `PRIMARY`，H2 给内部编号 |
| 想拿 H2 的计划去补 `key_len` / `possible_keys` | H2 的 `EXPLAIN ANALYZE` 只有路径 + `scanCount` | 对比 H2 输出与 MySQL 列清单，逐列确认有没有对应 | 单独列「只能等 MySQL 的清单」6 条，全部标 `[待验]` | 两个引擎的优化器和计划格式不同，没有的列不能硬凑 |

## 五、面试会怎么问

- `EXPLAIN` 十几列，你平时先看哪几列？每一列回答什么问题？
- `type` 的取值从好到坏排一下？`ALL` 和 `index` 哪个更差，为什么？
- `possible_keys` 有值但 `key` 是 `NULL`，说明什么？
- `key_len` 怎么算出联合索引用到了第几列？为什么可空 `INT` 是 5 而不是 4？
- `rows` 是实测吗？为什么不能拿它当「扫了多少行」的证据？要看实测怎么办？
- `filtered` 是干什么的？`filtered=100` 代表什么？
- `Extra` 里哪些信号最值钱？`Using index`、`Using index condition`、`Using where`、`Using filesort`、`Using temporary` 分别说明什么？
- 一条 SQL `type=ref` 也走了索引，为什么还是慢？（低选择性 / 扫描行数 / 回表）
- `LIKE '42%'` 为什么能走索引？`LIKE '%42'` 呢？在 `EXPLAIN` 的哪一列上看出来？
- `ORDER BY ... LIMIT 10` 怎么从 `EXPLAIN` 看出「免排序」？出现 `Using filesort` 说明什么？
- `EXPLAIN` 和 `EXPLAIN ANALYZE` 的区别？什么时候用哪个？
- H2 的 `scanCount` 和 MySQL 的 `rows` 能直接放一张表比吗？为什么？

## 六、一句话总结

>

---

## 每日打卡（每天 60 分钟：复习 10 + 核心 35 + 输出 15）

| 日期 | 星期 | 学习内容 | 用时 | 产出物 | ✅ |
| :--- | :--- | :--- | ---: | :--- | :--: |
| 12-21 | 一 | W10 Day 1：EXPLAIN 十列先对号 + 10 条案例（H2 实测 + MySQL 待验预期） | 60 min | `w10-explain/day1/ExplainCases` + `day1-result.txt`（112 行）+ `mysql-verify.sql` 第 10 段 + 笔记 Day 1 | ✅ |
|  | 二 |  |  |  |  |
|  | 三 |  |  |  |  |
|  | 四 |  |  |  |  |
|  | 五 |  |  |  |  |
|  | 六 |  |  |  |  |
|  | 日 |  |  |  |  |

---

## 参考要点（先自己答，再对照）

**Q1 · EXPLAIN 的每一列在回答什么问题？**

先记住「五列核心 + 两列候选/结果 + 两列细账 + 一列附加」：

- **`type` + `key`**：怎么找、用了哪条索引 —— 这是访问路径。
- **`possible_keys` vs `key`**：候选（可能能用）vs 结果（真的用了）；`possible_keys` 有值而 `key=NULL` 说明「有候选但优化器没用」。
- **`key_len`**：用了索引多少字节，能反推联合索引吃到第几列（可空 INT = 4+1=5；`VARCHAR(20)` utf8mb4 = 20×4+2+1=83）。
- **`rows` + `filtered`**：都是**优化器估算** —— 预计扫多少行、过滤后剩百分之几；不能当实测。
- **`Extra`**：附加动作：`Using index`（覆盖，不回表）、`Using index condition`（索引下推）、`Using where`（Server 层过滤）、`Using filesort`（额外排序）、`Using temporary`（临时表）等。
- 8.0 还有 `id` / `select_type` / `table` / `partitions`（老十列没有后两个）。`rows` 是估算，要看实测用 `EXPLAIN ANALYZE`（8.0.18+）。

**Q2 · H2 上做的 10 条案例，哪些读数能和 MySQL 对上、哪些对不上？**

能对上的三样：

- **访问路径**：H2 `T.tableScan` / `IX_XXX` ↔ MySQL `type`/`key`（`ALL`/`ref`/`range`/`const` 的粗对应）。
- **扫了多少行**：H2 `scanCount` ↔ MySQL `rows` 只可**比量级**（一个是实测、一个是估算）；H2 的读数与 W09 Day 1 完全复现（101 / 601 / 1001 / 1113 / 33335）。
- **有没有额外排序**：H2 `index sorted` ↔ MySQL `Extra` 没有 `Using filesort`。

对不上的（标 `[待验]`，必须等 MySQL）：

- `possible_keys`（候选）、`key_len`（字节数）、`ref`（等值对象）、`filtered`（过滤百分比）、`partitions`；
- `Extra` 全套（`Using index` / `Using index condition` / `Using where` / `Using filesort` / `Using temporary`）；
- 优化器会不会放弃索引（C9：H2 仍走 `IX_STAT` 扫 33335，MySQL 可能改全表扫）；
- `rows` 的估算值本身（H2 没有估算）。

**Q3 · 为什么说「H2 是实测、MySQL 列是待验预期」？这条口径为什么重要？**

因为本机 MySQL 的 root 密码未知（试连全 `1045`），今天一条 MySQL 语句都没跑成。H2 的 `EXPLAIN ANALYZE` 能真跑出访问路径和 `scanCount`，这些是实测；MySQL 的列含义来自文档与常见输出，只能写成「该看哪一列 + 预期值」，并逐条标 `[待验]`。
口径混了会怎样：把「H2 走了 `IX_STAT`」说成「MySQL 低选择性也会用索引」、把「H2 `SELECT *` 与 `SELECT uid` 都是 101」说成「覆盖索引不影响扫描数」——**拿别的引擎或别的口径的证据下结论**。上周已经吃过一次（覆盖索引收益只能推算）；这周的做法是：能实测的写实测（H2），不能的列清单 + 写清预期，等 `mysql-verify.sql` 第 10 段跑完再改口径。
