# W10 · EXPLAIN

> **第一阶段 · 打基础（W01–W12）** ｜ 预计投入 ≈ 7 小时（每天 60 分钟）
> 状态：🟩 已封板（Day 1 完成 12-21；Day 2 完成 12-21；Day 3 封板 12-24；七格全勾）　｜　开始日期：2026-12-21　｜　完成日期：2026-12-24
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
- [x] 自己制造慢 SQL
- [x] 建索引前后对比

> Day 1（12-21）勾前五格 —— 口径是「**每列回答什么问题、H2 能对上哪些**」：
> `type`/`key` 由 H2 的访问路径（`direct lookup` / `IX_XXX` / `tableScan`）粗对上；
> `rows` 只能和 H2 的 `scanCount` 比量级（一个是估算、一个是实测）；
> `possible_keys`/`Extra` 只对号到概念层面，`key_len`/`ref`/`filtered` 连格都没有，全部 **[待验]**。
>
> Day 2（12-21 · 第二个时间盒）勾后两格 —— 四条慢形状各自「无索引 before → 建索引 after → 对症处理」，
> 全部是 H2 2.2.224 实测的 `scanCount` / `matched`，MySQL 栏仍标 **[待验]**（`mysql-verify.sql` 第 11 段）。
>
> Day 3（12-24）封板 —— 不新增知识点，把前面四天的读数写成 `day3/BoardCheck` 的 35 条断言（实测 35/35，
> 负向验证改坏一条能红），七格维持全勾；MySQL 的列与优化器行为仍是 `[待验]`，等账号再对。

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
Day 2（已完成 12-21）  工具链：无新增依赖；仍只有 h2-2.2.224 一个 jar
                       SlowSql：四条慢形状，每条一个独立内存库（w10slow1..4），从「只有主键」起步
                         S1 大范围（uid > 10）            before → ix_uid → 改写法 / 缩窄
                         S2 低选择性（stat = 1）          before → ix_stat → 配 uid = 42 走 ix_uid
                         S3 函数包列（UPPER(code)='42'）   before → ix_code（失效）→ 改写 / 生成列（H2 没有函数索引）
                         S4 深分页（OFFSET 90000）         before → ix_uid → 游标 uid >= 900
                       产出 day2-result.txt（128 行，连跑两遍逐字一致）
                       mysql-verify.sql 追加第 11 段（慢 SQL 前后对比 + MySQL 8 函数索引 [待验]）
Day 3（已完成 12-24）  工具链：无新增依赖；作业 5 java / 7 class
                       BoardCheck：四段 35 条断言，任一条不成立即 exit=1
                         S1 列对号（4 条）：12 列顺序 + 老十列 / 有对应 5 列 + 待验 7 列 /
                           H2 只接住三样（Plan 字段里没有估算类）/ H2 没有「候选索引」
                         S2 10 条案例（11 条）：C1~C10 读数 + 一条「扫描 = 命中 + 1」对账
                         S3 四条慢形状（15 条）：大范围 / 低选择性 / 函数包列 / 深分页，各 before → after → 对症
                         S4 边界现象（5 条）：严格大于多扫一整组（三处各差 100）；OFFSET = OFFSET + LIMIT
                       产出 day3-result.txt（92 行，35/35，exit=0，连跑两遍逐字一致）
                       负向验证：改坏 S2-2（2 → 1）→ 34/35、exit=1（classpath 用 cygpath -w）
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

### Day 2 · 2026-12-21（周一 · 第二个时间盒）· 「自己制造慢 SQL + 建索引前后对比」

> Day 1 是对号，Day 2 是倒过来用：先亲手造 4 条「慢形状」的 SQL，
> 看它们在**没有索引**时扫多少行；再建「对症的」索引看变了多少 —— SQL 版的前后对照。
> 口径没变：**只认扫描行数（`scanCount`）和命中行数（`matched`），不拿毫秒当证据**；MySQL 栏仍全部 `[待验]`。

#### 1. 四条慢形状 + 对照方法

每条慢形状各开一个独立内存库（`w10slow1` ~ `w10slow4`），表和数据同 W09（10 万行），
每条都从「**只有主键**」的表起步（before），再建索引 / 改写 SQL（after），互不污染。

| # | 慢形状 | SQL（简写） | 为什么慢 |
| -: | :--- | :--- | :--- |
| S1 | 大范围 | `WHERE uid > 10` | 命中 98900 / 100000（98.9% 的表），定位的区间几乎就是整棵树 |
| S2 | 低选择性 | `WHERE stat = 1` | `stat` 只有 0/1/2 三个值，每档约 1/3；索引定位到一大片，不是一行 |
| S3 | 函数包列 | `WHERE UPPER(code) = '42'` | 索引里存的是 `code` 原值，套了函数后条件值和索引项对不上，只能逐行算 |
| S4 | 深分页 | `ORDER BY uid LIMIT 10 OFFSET 90000` | `OFFSET` 不是直接跳，是先数过去：有索引也得从第 1 行数到第 90001 行 |

#### 2. S1 大范围：加了索引，只省 1000 行

| step | 改了什么 | SQL | H2 路径 | 扫描 | 命中 | H2 extra |
| :--- | :--- | :--- | :--- | ---: | ---: | :--- |
| before | 无二级索引 | `uid > 10` | `T.tableScan` | 100001 | 98900 | - |
| after | `+ix_uid` | `uid > 10` | `IX_UID: UID > 10` | 99001 | 98900 | - |
| 改写法 | `+ix_uid` | `uid >= 11` | `IX_UID: UID >= 11` | 98901 | 98900 | - |
| 缩窄 | `+ix_uid` | `uid > 990` | `IX_UID: UID > 990` | 1001 | 900 | - |
| 缩窄 | `+ix_uid` | `uid >= 991` | `IX_UID: UID >= 991` | 901 | 900 | - |

- **加了 `ix_uid`，扫描从 100001 只降到 99001**：命中还是 98900 行，区间占 98.9% 时走索引几乎等于全表。
  索引不是「加了就快」——大范围、低选择性的条件，索引救不了。
- **顺手捡到一个边界现象**：同样「uid 大于 10」，`uid > 10` 扫 99001，`uid >= 11` 只扫 98901，差 **100 行 = uid=10 那一整组**。
  缩窄那组也一样（1001 vs 901）。读数上等价于「严格大于把边界值那一组也扫了一遍」。
  机制（是不是从边界值那组开头开始扫）H2 源码没翻，MySQL 是否一样待验。
- **对症**：这条查询本来就要返回 98900 行，索引救不了；能改的是范围宽度（`uid >= 991` 扫 901 命中 900），或加 LIMIT / 分页。
- **MySQL 该看哪一列 `[待验]`**：before `type=ALL / key=NULL / possible_keys=NULL`；
  after `type=range / key=ix_uid / rows≈98900 / filtered≈100`。
  关键看 `possible_keys` 有 `ix_uid` 而 `key=NULL`、`type=ALL` 的情况 —— 范围占 98.9% 时 MySQL 优化器可能嫌成本高回全表，H2 不会（实测走了）。

#### 3. S2 低选择性：索引只能缩到 1/3

| step | 改了什么 | SQL | H2 路径 | 扫描 | 命中 | H2 extra |
| :--- | :--- | :--- | :--- | ---: | ---: | :--- |
| before | 无二级索引 | `stat = 1` | `T.tableScan` | 100001 | 33334 | - |
| before | 无二级索引 | `stat = 1 AND uid = 42` | `T.tableScan` | 100001 | 33 | - |
| after | `+ix_stat` | `stat = 1` | `IX_STAT: STAT = 1` | 33335 | 33334 | - |
| after | `+ix_stat` | `stat = 1 AND uid = 42` | `IX_STAT: STAT = 1` | 33335 | 33 | - |
| 再挑索引 | `+ix_stat +ix_uid` | `stat = 1 AND uid = 42` | `IX_UID: UID = 42` | 101 | 33 | - |

- 单列 `ix_stat` 把扫描从 100001 压到 **33335**（约 1/3），和 W09 / W10 Day 1 的 33335 对上了；
  命中 33334 行本来就要返回 3.3 万行 —— **索引只能缩到这片，救不了**。
- 两个索引都在时，`stat = 1 AND uid = 42` 引擎选的是 **`ix_uid`**（扫 101 命中 33；只有 `ix_stat` 时是 33335 / 33）：
  两个条件里有一个高选择性的，引擎会去用它。
- **对症**：低选择性列别单独做索引；查询本来就要 1/3 的表就分页 / 限流，或配一个高选择性条件。
- **MySQL 该看哪一列 `[待验]`**：`type=ref` + `rows` 估算仍约 33333 是低选择性的典型信号；
  `filtered` 约 33%；组合条件时 `possible_keys=ix_stat,ix_uid`、`key` 选谁看成本；
  MySQL 可能直接 `type=ALL / key=NULL` 放弃 `ix_stat`（成本决策）。

#### 4. S3 函数包列：建了索引也白建，得改写法

| step | 改了什么 | SQL | H2 路径 | 扫描 | 命中 | H2 extra |
| :--- | :--- | :--- | :--- | ---: | ---: | :--- |
| before | 无二级索引 | `UPPER(code) = '42'` | `T.tableScan` | 100001 | 1 | - |
| after | `+ix_code` | `UPPER(code) = '42'` | `T.tableScan` | 100001 | 1 | - |
| 对症：改写 | `+ix_code` | `code = '42'` | `IX_CODE: CODE = '42'` | 2 | 1 | - |
| 对症：生成列 | `+ix_code_u`，原 SQL 不改 | `UPPER(code) = '42'` | `T.tableScan` | 100001 | 1 | - |
| 对症：生成列 | `+ix_code_u`，改查 `code_u` | `code_u = '42'` | `IX_CODE_U: CODE_U = '42'` | 2 | 1 | - |

- **建了 `ix_code` 之后 `UPPER(code) = '42'` 还是全表 100001**（命中 1）—— 索引在，但值对不上，等于没建。
- **对症一（改写 SQL）**：去掉函数写成 `code = '42'` → 扫 2 命中 1（和 W09 Day 1 的 2 / 1 对上）。
  前提是语义等价：`code` 全是数字字符串，`UPPER` 改不了结果；真实业务里 `UPPER(name)` 改成 `name` 得先确认排序规则不区分大小写。
- **对症二（MySQL 8.0.13+ 函数索引）**：`CREATE INDEX ix_upper_code ON t ((UPPER(code)))`，原 SQL 不用改，命中 `key=ix_upper_code` —— **[待验]**，已写进 `mysql-verify.sql` 第 11 段。
- **H2 没有函数索引**：试 `CREATE INDEX ix_upper ON t(UPPER(code))` 直接报语法错
  （`Syntax error ... expected "ASC, DESC, NULLS, ,, )"`）。
  只能改用**生成列**模拟：`code_u VARCHAR(20) GENERATED ALWAYS AS (UPPER(code))` 上建 `ix_code_u`。
  注意后两行：**原 SQL 不改，有生成列索引也照样全表 100001**（H2 不会把表达式和生成列对上）；改写成 `code_u = '42'` 才扫 2 命中 1。
- **MySQL 该看哪一列 `[待验]`**：原 SQL `type=ALL / possible_keys=NULL / key=NULL / Extra=Using where`（和 Day 1 C6 同款）；
  改写后 `type=ref / key=ix_code / key_len=83`（utf8mb4：20×4+2+1）；函数索引后 `key=ix_upper_code`。

#### 5. S4 深分页：索引省的是排序，不是 OFFSET

| step | 改了什么 | SQL | H2 路径 | 扫描 | 命中 | H2 extra |
| :--- | :--- | :--- | :--- | ---: | ---: | :--- |
| before | 无二级索引 | `ORDER BY uid LIMIT 10 OFFSET 90000` | `T.tableScan` | 100001 | 10 | - |
| after | `+ix_uid` | 同上 | `IX_UID` | 90010 | 10 | `index sorted` |
| 对症：游标 | `+ix_uid` | `WHERE uid >= 900 ORDER BY uid LIMIT 10` | `IX_UID: UID >= 900` | 10 | 10 | `index sorted` |
| 对照：严格大于 | `+ix_uid` | `WHERE uid > 900 ORDER BY uid LIMIT 10` | `IX_UID: UID > 900` | 110 | 10 | `index sorted` |

同一个索引 `ix_uid`，只改 OFFSET：

| OFFSET | H2 路径 | 扫描 | 命中 | H2 extra |
| ---: | :--- | ---: | ---: | :--- |
| 0 | `IX_UID` | 10 | 10 | `index sorted` |
| 10000 | `IX_UID` | 10010 | 10 | `index sorted` |
| 50000 | `IX_UID` | 50010 | 10 | `index sorted` |
| 90000 | `IX_UID` | 90010 | 10 | `index sorted` |

- 无索引是全表 100001（还要内存排 10 万行）；加 `ix_uid` 后是 `index sorted` 免排序了，**但仍扫 90010 行 = OFFSET 90000 + LIMIT 10**。
- OFFSET 0 / 10000 / 50000 / 90000 → 扫描 10 / 10010 / 50010 / 90010，**OFFSET 加多少就多扫多少**。
  注意这里的规律是 `OFFSET + LIMIT`，**没有 +1**（LIMIT 凑够就停，不再探下一行）。
- **对症：游标**（用上一页的边界值直接定位）：`OFFSET 90000` 正好落在 `uid=900` 那一组开头
  （uid 0..899 各 100 行，共 90000 行），所以 `WHERE uid >= 900 ORDER BY uid LIMIT 10` 扫 **10** 命中 10。
  真实项目里取「上一页最后一条的排序键」，这里用等价的 `>= 900` 演示。
- 严格大于又来一次：`uid > 900` 扫 **110**（比 `>= 900` 多扫 100 行，uid=900 那一组白扫），和 S1 的现象互相印证。
- **MySQL 该看哪一列 `[待验]`**：有索引后 `Extra` 应没有 `Using filesort`；`type` 是 `index`（扫整棵索引）或 `range`（游标）；
  `rows` 估算可能看不出 OFFSET 的成本 —— 要看真实扫描用 `EXPLAIN ANALYZE` 的 actual rows 或 `Handler_read_next` 增量。

#### 6. 总账

| # | 慢形状 | before：无索引 | 建索引后 | 对症后 | MySQL 关键列 |
| -: | :--- | :--- | :--- | :--- | :--- |
| S1 | 大范围 `uid > 10` | 100001 / 98900 | `ix_uid` 99001 / 98900（几乎没省） | 缩窄 `uid >= 991` 901 / 900 | `type / key / possible_keys` |
| S2 | 低选择性 `stat = 1` | 100001 / 33334 | `ix_stat` 33335 / 33334（只缩到 1/3） | 配 `uid = 42` 走 `ix_uid` 101 / 33 | `key_len / rows / filtered` |
| S3 | 函数包列 `UPPER(code)='42'` | 100001 / 1 | `ix_code` 100001 / 1（失效） | 改写成 `code='42'` 2 / 1 | `possible_keys / key / key_len` |
| S4 | 深分页 `OFFSET 90000` | 100001 / 10 | `ix_uid` 90010 / 10 + `index sorted` | 游标 `uid >= 900` 10 / 10 | `Extra / EXPLAIN ANALYZE` |

一句话收口：**「加索引」只对「等值 / 窄范围 / 排序 + LIMIT」这类形状管用；大范围、低选择性、函数包列、深分页这四类，加索引要么没用、要么只省一半，对症的办法分别是缩窄、配高选择性条件、改写法、换游标。**

#### 7. 收口

- Day 2 产出：`w10-explain/day2/SlowSql.java` + `day2-result.txt`（128 行，连跑两遍逐字一致）；`mysql-verify.sql` 追加第 11 段（独立表 `slow_t` 的 before/after + MySQL 8 函数索引 `[待验]`）。
- 口径：H2 2.2.224 实测 `scanCount` / `matched`；MySQL 栏全 `[待验]`；「严格大于多扫一整组」是读数上的等价现象，机制与 MySQL 是否一致都未证实。
- 下一步（Day 3）：照 W09 的样子写 `day3/BoardCheck`（列对号 + 10 条案例 + 四条慢形状前后对比写成断言），然后 W10 封板。

---

### Day 3 · 2026-12-24（周四）· 「收尾封板：35 条断言」

> 封板这一步不学新东西：前面两天讲的每一条结论，都写成程序能自己验的断言。
> 任一条不成立就 `exit=1` —— 以后换 H2 小版本，哪条数字过期了它会先告诉你。

#### 1. 封板为什么写成断言

「讲得出」和「断言得住」是两件事：前者靠理解，后者要把期望值写下来。
W05~W09 的封板都这么做（23 / 43 / 60 / 20 / 34 条），这次是 `day3/BoardCheck`，**四段 35 条**。

写断言的几条纪律：

- **只钉 H2 真给得出的读数**：访问路径（含不含全表）、`scanCount`、`matched`、有没有 `index sorted`。
- **不钉会抖的东西**：`PRIMARY_KEY_5` 这种自动索引名只打印不进断言；不钉计划文本里条件的先后顺序（W09 栽过）；不钉毫秒。
- **MySQL 的列一条都不进断言**：`possible_keys` / `key_len` / `ref` / `filtered` / 优化器会不会放弃索引，全部还是 `[待验]`。
- **每条慢形状一个独立内存库**（`w10board_s3_1..4`），从「只有主键」起步 —— before 才是真的无索引。

#### 2. 四段 35 条，各钉住什么

| 段 | 条数 | 钉住什么 | 关键读数 |
| :--- | ---: | :--- | :--- |
| S1 列对号 | 4 | 12 列的顺序、老十列；H2 有对应 5 列 / 待验 7 列；H2 只接住三样；没有「候选索引」 | `Plan` 字段只有 `node/scan/indexSorted/directLookup/raw`，没有估算字段；计划原文只有 `scanCount: 101`，没有 `rows`；两个索引都在时原文只出现 `IX_UID`、不出现 `IX_STAT` |
| S2 10 条案例 | 11 | C1~C10 的 scanned / matched / 路径 + 一条对账 | 100001/1000、2/1、101/100、601/600、1001/10、100001/1、1113/1111、10/10 + `index sorted`、33335/33334、101/100；C2/C3/C4/C10 全是「扫描 = 命中 + 1」，两条全表都是 100001 = 10 万 + 1 |
| S3 四条慢形状 | 15 | 每条「无索引 → 建索引 → 对症」各 3~6 条断言 | S1 100001 → 99001 → 901；S2 100001 → 33335 → 101/33；S3 100001 → 100001 → 改写 2/1（生成列要改查 `code_u` 才 2/1，建表达式索引直接抛 `SQLException`）；S4 100001 → 90010 + `index sorted` → 游标 10/10 |
| S4 边界现象 | 5 | 严格大于多扫边界一整组；OFFSET 系列 = OFFSET + LIMIT | `>10` 99001 vs `>=11` 98901、`>990` 1001 vs `>=991` 901、带 LIMIT 的 `>900` 110 vs `>=900` 10（三处都差 100）；OFFSET 0/10k/50k/90k → 10/10010/50010/90010；LIMIT 1 OFFSET 0 → 1、LIMIT 20 OFFSET 90000 → 90020 |

S1 那几条是怎么「断言」出来的（都是可执行的检查，不是抄一遍表）：

- **12 列 / 老十列**：拿代码里那张 12 行的列对号表去比 MySQL 8.0 的输出顺序，再去掉 `partitions` / `filtered` 看是不是剩 10 列。
- **5 列有对应 / 7 列待验**：按表里的口径分组，比对两组集合是不是正好那 5 个、那 7 个名字。
- **H2 只接住三样**：用反射读 `Plan` 的字段，确认只有 `node` / `scan` / `indexSorted` / `directLookup` / `raw`，没有任何名字带 `rows` / `estimate` / `cost` 的字段；
  再确认 `uid = 42` 的计划原文里有 `scanCount: 101`、没有 `rows`。
- **没有候选索引**：两个索引都建好，跑 `stat = 1 AND uid = 42`，看计划原文里只有被选中的 `IX_UID`、找不到 `IX_STAT` 的踪影。

#### 3. 实测与负向验证

- 实测 **35 / 35 通过**、`exit=0`、连跑两遍输出逐字一致；`day3-result.txt` 92 行（含回显表），跑一遍约 6 秒（6 个内存库各灌 10 万行）。
- **负向验证**：把 S2-2 的期望改坏（`p2.scan == 2` 改成 `== 1`），单独编一份跑 →
  `34 / 35`、`exit=1`、打印「封板失败：1 条断言不成立」，且只有 S2-2 变红。
  classpath 照旧用 `cygpath -w` 转成 Windows 路径（Git Bash 的 `/tmp` 路径 Java 不认，W09 栽过）。

#### 4. 写断言时顺手补测的两个读数

这两个是写断言时的追问逼出来的，都成了 S4 的断言：

1. **OFFSET 的规律换 LIMIT 也成立。** 之前只测过 `LIMIT 10`，这次补了 `LIMIT 1 OFFSET 0`（扫 1）和
   `LIMIT 20 OFFSET 90000`（扫 90020）—— 都是 `OFFSET + LIMIT`，**没有 +1**。
   说明那多出来的 1 行是「扫到区间末尾的探测」，`LIMIT` 凑够行数就停，所以碰不到它。
2. **「严格大于多扫一整组」有前提。** 不带 `LIMIT` 的时候，`uid > 900` 和 `uid >= 900` 扫描数**都是 10001**：
   `> 900` 命中 9900 行、还多扫了 `uid=900` 那一组 100 行（9900 + 100 + 1 = 10001）；
   `>= 900` 命中 10000 行、正好 10000 + 1 = 10001 —— 一边多扫 100、一边少 100，碰巧抵消。
   带上 `ORDER BY uid LIMIT 10` 提前停才拉开成 110 vs 10。
   所以这条结论要连着写法一起说，不能写成「任何写法都多扫 100 行」。

#### 5. 收口

- 产出：`w10-explain/day3/BoardCheck.java` + `day3-result.txt`（92 行）；工程 5 java / 7 class；无新增依赖。
- 七格知识点维持全勾，W10 标 🟩；`PROGRESS.md` 钩到 **10 / 48**；MySQL 待验清单仍在 `mysql-verify.sql`（11 段），等账号。
- 下一步：**W11 · MySQL 事务与锁**（ACID / 隔离级别 / MVCC / 脏读·不可重复读·幻读 / 行锁 / 间隙锁）。
  MySQL 账号仍是 `1045`，开工先决定继续 H2 口径还是再试连；W07 做过一版 H2 的隔离级别实验，思路可以借，结论不能直接搬。

---

## 四、踩坑与 Bug 复盘

| 现象 | 原因 | 排查过程 | 解决 | 底层原理 |
| :--- | :--- | :--- | :--- | :--- |
| 主键等值 `WHERE id = 42` 的 `scanCount` 跑出来是 2，第一版文案写的是 1 | 只算了「命中 1 行」，忘了区间末尾还要探一次 | 先手写预期 1，跑出来 2，回头查 W09「扫描 = 命中 + 1」的规律 | 改成「2 = 命中 1 + 探 1」 | 等值定位到 1 行后仍要走一步确认区间到头了；这条规律在主键索引上也成立 |
| 任务里一直写「EXPLAIN 十列」，照这个数会漏掉两列 | 「十列」是 MySQL 5.7 之前的老格式，5.7 起多了 `partitions` 和 `filtered` | 翻 MySQL 8.0 文档里 `EXPLAIN` 的输出列定义，逐个数出 12 列 | 笔记与代码都按 12 列对号，同时注明老十列是哪十个 | 版本演进：列多了，但 `type / key / rows / Extra` 这组核心没变 |
| H2 主键索引叫 `PRIMARY_KEY_5`，看着像随机后缀 | H2 自己生成的索引名，不是 MySQL 的 `PRIMARY` | 建表后直接 `EXPLAIN` 看了一眼 | 文档里写清「H2 自动名，只看路径含义」；不进任何断言 | 不同引擎命名不同：MySQL 主键索引固定叫 `PRIMARY`，H2 给内部编号 |
| 想拿 H2 的计划去补 `key_len` / `possible_keys` | H2 的 `EXPLAIN ANALYZE` 只有路径 + `scanCount` | 对比 H2 输出与 MySQL 列清单，逐列确认有没有对应 | 单独列「只能等 MySQL 的清单」6 条，全部标 `[待验]` | 两个引擎的优化器和计划格式不同，没有的列不能硬凑 |
| `uid > 10` 建了 `ix_uid` 后预期扫 98901，实跑 99001（多 100） | 严格大于的边界把边界值 `uid=10` 那一整组（100 行）也扫了 | 换写成 `uid >= 11` 实测 98901；缩窄的 1001 / 901、游标的 110 / 10 反复印证 | 读法改成「严格大于多扫边界值一整组（读数等价）」；机制标未证实 | H2 的 range 边界从边界值那组起扫、扫出来再过滤；MySQL 是否一样待验 |
| 深分页 SQL 一开始写 `ORDER BY uid, id`，加了 `ix_uid` 计划仍是 `T.tableScan` 100001 | 多带一个 `id` 后排序键和索引顺序对不上，`index sorted` 消失 | 换 `ORDER BY uid` 立刻走 `IX_UID` 90010 + `index sorted` | 深分页改用 `ORDER BY uid`（同 uid 内顺序不保证，但扫描数稳定） | `ix_uid` 的 key 是 `uid + rowid`，H2 不把 rowid 当可用排序键；排序键必须和索引列一致 |
| `CREATE INDEX ix_upper ON t(UPPER(code))` 直接语法报错 | H2 2.2.224 不支持表达式 / 函数索引 | 看报错 `expected "ASC, DESC, NULLS, ,, )"` | 改用生成列 `code_u = UPPER(code)` + 索引模拟 | H2 2.2.224 没有函数索引；MySQL 8.0.13+ 有 `((UPPER(code)))` 待验 |
| 生成列 + `ix_code_u` 建好了，`UPPER(code)='42'` 还是 100001 | H2 不会把查询里的表达式和生成列自动对上 | 两条 SQL 对照：原 SQL 100001、改查 `code_u` 得 2 / 1 | 只有改写成 `code_u = '42'` 才吃到索引 | 生成列是「物化成一列」，查询必须写这一列（和 MySQL 函数索引自动匹配不同，待验） |
| 深分页 OFFSET 系列扫描数是 90010 而不是 90011 | LIMIT 凑够 10 行就停，不再往后探一行 | OFFSET 0/10000/50000/90000 → 10/10010/50010/90010 | 笔记写明规律是 `OFFSET + LIMIT`，没有 +1 | W09 的「扫描 = 命中 + 1」是区间扫到底的情形；`FETCH NEXT` 满足即停，不走末尾探测 |
| 封板 S1-2 第一次跑出 34/35：`待验` 那一组里多了个 `!` | 第一版自己加了个「脏标记」：口径是待验、H2 那列却不是「无」就记一笔。但 `filtered` 本来就写了「matched / scan 粗算」—— 待验不等于完全没对应 | 看 detail 里 `待验=[!, filtered, ...]` 多出来的那个 `!` | 去掉脏标记，改成两组集合精确比对（有对应 5 个、待验 7 个，名字都要对上） | 「待验」是要等 MySQL 验证，不是「H2 一点边都沾不上」；断言失败先看是断言写错还是事实变了 |
| 写 S4 边界断言时发现 `uid > 900` 不带 LIMIT 跟 `>= 900` 都是 10001 | 不带 LIMIT 会扫到区间末尾：`> 900` 命中 9900 行但多扫了 uid=900 那一组 100 行（9900+100+1），`>= 900` 命中 10000 行（10000+1）—— 一多一少正好抵消 | 照 SlowSql 的 SQL 写断言前先探了一遍，两种写法各跑一次 | 断言里照搬 SlowSql 的写法（带 `ORDER BY uid LIMIT 10`）得到 110 vs 10；笔记里写清结论的前提 | 边界现象是「从边界值那组起扫」和「提前停」两件事叠出来的；换个写法可能看不见 |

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
- 同事说「这条 SQL 慢，加个索引吧」—— 哪几类查询加了索引也没用？各自怎么对症？
- `WHERE UPPER(code) = '42'` 上建了 `code` 的索引还是全表扫，为什么？有哪三种改法？
- 深分页 `LIMIT 10 OFFSET 90000` 明明走了索引，为什么还慢？索引省掉的是什么、没省掉的是什么？
- 你写测试验证「加索引前后有变化」时，怎么保证前后两组数可比？（同表同数据、每条独立底座、只看扫描行数不看毫秒）
- 「`uid > 900` 比 `uid >= 900` 多扫 100 行」——这个结论在什么写法下才成立？不带 LIMIT 时两者扫描数一样吗？
- 深分页只改 LIMIT 不改 OFFSET，扫描数怎么变？为什么说 OFFSET 的扫描数「没有 +1」？
- 封板为什么要把结论写成断言？写断言的时候哪些值不能钉？

## 六、一句话总结

>

---

## 每日打卡（每天 60 分钟：复习 10 + 核心 35 + 输出 15）

| 日期 | 星期 | 学习内容 | 用时 | 产出物 | ✅ |
| :--- | :--- | :--- | ---: | :--- | :--: |
| 12-21 | 一 | W10 Day 1：EXPLAIN 十列先对号 + 10 条案例（H2 实测 + MySQL 待验预期） | 60 min | `w10-explain/day1/ExplainCases` + `day1-result.txt`（112 行）+ `mysql-verify.sql` 第 10 段 + 笔记 Day 1 | ✅ |
| 12-21 | 一 | W10 Day 2（第二个时间盒）：自己制造慢 SQL + 建索引前后对比（四条慢形状 before → after → 对症） | 60 min | `w10-explain/day2/SlowSql` + `day2-result.txt`（128 行）+ `mysql-verify.sql` 第 11 段 + 笔记 Day 2 | ✅ |
|  | 二 |  |  |  |  |
|  | 三 |  |  |  |  |
| 12-24 | 四 | W10 Day 3：收尾封板（35 条断言：列对号 / 10 案例 / 四条慢形状 / 边界现象 + 负向验证） | 60 min | `w10-explain/day3/BoardCheck` + `day3-result.txt`（92 行，35/35，负向验证 exit=1）+ 笔记 🟩 + `PROGRESS.md` 10/48 | ✅ |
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

**Q4 · 「自己制造慢 SQL + 建索引前后对比」怎么设计？四条慢形状各自说明了什么？**

**怎么设计**（想让前后两组数字能比，有三件事）：

- **底座干净**：每条慢形状一个独立内存库，表从「只有主键」起步，before 才是真的无索引；前面测过的索引不会混进来。
- **只盯一个读数**：H2 的 `scanCount`（扫了多少行）+ `matched`（命中多少行）。不看毫秒 —— 缓存、JIT、机器都会让耗时说谎。
- **对照三段**：无索引 before → 建对症索引 after → 对症处理（缩窄 / 改写 / 换游标）。同一张表、同一份数据，三段才可比。

**四条结论**：

1. **大范围**（`uid > 10`）：加 `ix_uid` 从 100001 只降到 **99001**（命中 98900，占 98.9%）—— 区间几乎就是整棵树，走索引约等于全表。对症是缩窄（`uid >= 991` 扫 901 命中 900）。
2. **低选择性**（`stat = 1`）：`ix_stat` 只从 100001 压到 **33335**（1/3）；命中 33334 行本来就要输出这么多。对症是配高选择性条件（`stat = 1 AND uid = 42` 走 `ix_uid` 扫 101 命中 33）或分页。
3. **函数包列**（`UPPER(code) = '42'`）：建了 `ix_code` 还是 **100001 / 1** —— 索引在但值对不上，等于没建。对症：改写 `code = '42'`（2 / 1）；MySQL 8.0.13+ 函数索引 `((UPPER(code)))` `[待验]`；H2 没有函数索引，用生成列 `code_u` + 索引并改写 `code_u = '42'`（2 / 1）。
4. **深分页**（`OFFSET 90000`）：加 `ix_uid` 后是 `index sorted` 免排序了，但仍扫 **90010 = OFFSET + LIMIT**，且 OFFSET 加多少就多扫多少（0 / 10000 / 50000 / 90000 → 10 / 10010 / 50010 / 90010）。对症是游标 `uid >= 900`（扫 10）。**索引省的是排序，不是 OFFSET。**

**两个顺带实测的细节**：

- **严格大于的边界多扫边界值一整组**：`uid > 10` 99001 vs `uid >= 11` 98901（差 100 = uid=10 那一组）；`uid > 900` 110 vs `uid >= 900` 10。读数上等价，机制未证实、MySQL 待验。
- **OFFSET 的扫描数是 `OFFSET + LIMIT`，没有 +1**：LIMIT 凑够就停，不走 W09 那个「末尾探测」。

**口径**：以上全部是 H2 2.2.224 实测；MySQL 的 `type / key / possible_keys / key_len / rows / filtered / Extra` 与「优化器会不会放弃索引」仍在 `mysql-verify.sql` 第 11 段等账号。

**Q5 · 封板自检这 35 条断言，四段各钉住了什么？写的时候哪些东西不能钉？**

**四段各管一件事**：

| 段 | 条数 | 钉住的是什么 | 代表读数 |
| :--- | ---: | :--- | :--- |
| S1 列对号 | 4 | EXPLAIN 12 列的顺序与老十列；H2 有对应 5 列、待验 7 列；H2 只接住三样（路径 / 扫描数 / 是否免排序）；没有「候选索引」 | `Plan` 字段里没有估算类；原文含 `scanCount: 101`、无 `rows`；两索引都在时原文只有 `IX_UID` |
| S2 10 条案例 | 11 | C1~C10 的 scanned / matched / 访问路径 + 一条「扫描 = 命中 + 1」对账 | 100001 / 2 / 101 / 601 / 1001 / 1113 / 10 / 33335 / 101 |
| S3 四条慢形状 | 15 | 每条「无索引 → 建索引 → 对症」 | 100001→99001→901；100001→33335→101/33；100001→100001→2/1；100001→90010→10 |
| S4 边界现象 | 5 | 严格大于比 `>=` 多扫边界一整组（三处各差 100）；OFFSET 系列 = OFFSET + LIMIT | 99001 vs 98901；1001 vs 901；110 vs 10；10 / 10010 / 50010 / 90010 |

**不能钉的东西**（钉了迟早误报）：

- **自动生成、会变的名字**：`PRIMARY_KEY_5` 只打印，断言里只写「不走全表 + 扫 2 + 命中 1」。
- **计划文本里的条件顺序**：`b=? AND a=?` 与 `a=? AND b=?` 是同一件事，H2 打印顺序跟着写法走。
- **毫秒**：只认 `scanCount` / `matched`。
- **MySQL 的列**：`possible_keys` / `key_len` / `ref` / `filtered` / 优化器是否放弃索引 —— 全部 `[待验]`，不进 H2 断言。
- **带前提的结论要连写法一起钉**：`uid > 900` 多扫 100 行只在带 `ORDER BY uid LIMIT 10` 时成立；不带 LIMIT 时 `> 900` 与 `>= 900` 都是 10001（一边多扫 100、一边少 100，抵消）。

**封板的意义**：把「讲得出」变成「跑得出」。负向验证改坏一条期望（S2-2 的 2 → 1），程序立刻 `34/35`、`exit=1` ——
断言不是只会亮的装饰；以后换 H2 小版本，哪条数字过期了它会先报警。
