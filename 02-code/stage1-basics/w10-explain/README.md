# W10 · EXPLAIN

> M3 第二周。上周把「索引省了多少行」量出来了（H2 的 `scanCount`）；
> 这一周要认的是 MySQL `EXPLAIN` 那张表 —— 每个字段在回答什么问题。
> **账号还是没拿到**（root 仍 `1045`），所以 Day 1 先做能做的那半：
> 把列对号，把 H2 能对上的三样（访问路径 / `scanCount` / `index sorted`）与
> 只能等 MySQL 的（`possible_keys` / `key_len` / `ref` / `filtered` / `Extra` 全套）分清楚。

## 一、环境（和 W09 一样）

| 项 | 结论 |
| :--- | :--- |
| MySQL | 装了，`E:\MySQL\MySQL Server 8.0`，3306 在听 |
| 能不能连 | **不能**。开工又只读试了一遍（空密码 + `root` / `123456` / `mysql` / `1234`），全 `1045`；**没去重置它** |
| 今天怎么办 | H2 2.2.224 实测 + MySQL 列「对号 + 预期」；MySQL 栏一律标 **[待验]** |
| 依赖 | `lib/` 只有 1 个 jar：`h2-2.2.224.jar`（从 w09 拷，不起 Spring） |

## 二、怎么跑

```bash
export PATH="/c/Program Files/Java/jdk-17/bin:$PATH"
./run.sh                        # = ExplainCases：列对号表 + 10 条案例 + 只能等 MySQL 的清单
./run.sh day1.ExplainCases      # 全名写法
```

快照 `day1-result.txt` 用直接 `java` 生成（`./run.sh` 会把两行 javac 提示也打进去）：

```bash
java -Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8 \
     -cp "out;lib/*" com.newt.java48.w10.day1.ExplainCases
```

## 三、目录

```text
w10-explain/
├── lib/h2-2.2.224.jar
├── src/main/java/com/newt/java48/w10/
│   ├── day1/ExplainCases.java      A 列对号表 / B 10 条案例 / C 只能等 MySQL 的清单
│   └── support/
│       ├── Db.java                 建库 / 灌数 / 解析 EXPLAIN ANALYZE / 按显示宽度排版（从 w09 拷，包名改 w10）
│       └── Plan.java               一条计划的读数：访问路径 + scanCount + index sorted + direct lookup
├── day1-result.txt                 112 行，连跑两遍逐字一致
├── run.sh / run.bat
└── sources.txt
```

## 四、Day 1（2026-12-21）· EXPLAIN 十列先对号

### 1. 先纠一个说法：「十列」是老版本

MySQL 8.0 的 `EXPLAIN` 实际输出 **12 列**：
`id / select_type / table / partitions / type / possible_keys / key / key_len / ref / rows / filtered / Extra`。
「十列」指 5.7 之前的老格式 —— 没有 `partitions` 和 `filtered`。两张都要认得。

### 2. 列对号表（每列回答什么问题、H2 能不能对上）

| MySQL 列 | 回答什么问题 | H2 对应读数 | 口径 |
| :--- | :--- | :--- | :--- |
| `id` | 查询块编号：同 id 属同一 SELECT | 无（单条 SQL） | 待验 |
| `select_type` | SIMPLE / PRIMARY / SUBQUERY / DERIVED | 无 | 待验 |
| `table` | 这一行在访问哪张表 / 派生表 | 计划里的表 `T` | 可对 |
| `partitions` | 命中哪些分区（5.7+） | 无 | 待验 |
| `type` | 怎么找：const / ref / range / index / ALL | `direct lookup` / `IX_XXX` / `tableScan` | 粗对 |
| `possible_keys` | 哪些索引「可能能用」（候选） | 无 | 待验 |
| `key` | 实际用了哪条索引；NULL = 没用 | 计划里的 `IX_XXX` | 可对 |
| `key_len` | 用了索引多少字节 → 联合索引吃到第几列 | 无 | 待验 |
| `ref` | 索引列拿谁等值比：const / 列 / func | 无 | 待验 |
| `rows` | 优化器「估算」要扫多少行 | `scanCount`（是实测） | 只能对量级 |
| `filtered` | 过滤后剩百分之几（估算） | `matched / scan` 粗算 | 待验 |
| `Extra` | Using index / where / filesort / temporary… | `index sorted` / `direct lookup` | 部分可对 |

三句要紧的话：

1. **`rows` 不是实测**：它是统计信息算出来的估算值；H2 的 `scanCount` 是 `ANALYZE` 真跑了一遍。
   两者只能比量级，不能同表。MySQL 要看实测用 `EXPLAIN ANALYZE`（8.0.18+）或 Handler 增量。
2. **`possible_keys` 只是候选，`key` 才是结果**；两个都为 NULL 才是「这表上没有能用的索引」（函数包列那种）。
3. **H2 能接住的只有三样**：访问路径（对 `type`/`key`）、`scanCount`（对 `rows` 的量级）、
   `index sorted`（对 `Extra` 的免排序）；别的只能等 MySQL。

### 3. 10 条案例 · H2 实测读数

数据和索引与 W09 一致（10 万行；`PRIMARY(id)` / `ix_uid` / `ix_code` / `ix_abc(a,b,cc)` / `ix_stat`），
所以读数能和 W09 Day 1 对账：`101 / 601 / 1001 / 1113 / 33335` 全部复现。

| # | 场景 | SQL（简写） | H2 实测：路径 / 扫描 / 命中 | MySQL 该看哪一列（[待验] 预期） |
| -: | :--- | :--- | :--- | :--- |
| C1 | 全表 | `WHERE cc = 7` | `T.tableScan` / 100001 / 1000 | `type=ALL`、`key=NULL`、`possible_keys=NULL` |
| C2 | 主键等值 | `WHERE id = 42` | `PRIMARY_KEY_5` / 2 / 1 | `type=const`、`key=PRIMARY`、`key_len=4` |
| C3 | 二级等值 | `WHERE uid = 42` | `IX_UID` / 101 / 100 | `type=ref`、`key=ix_uid`、`key_len=5`、`ref=const` |
| C4 | 范围 | `BETWEEN 40 AND 45` | `IX_UID` / 601 / 600 | `type=range`、`key_len=5`、`rows≈600` |
| C5 | 跳列 | `a=1 AND cc=1` | `IX_ABC` / 1001 / 10 | `key_len=5`（只算 a）、`Extra=Using index condition` |
| C6 | 函数包列 | `UPPER(code)='42'` | `T.tableScan` / 100001 / 1 | `type=ALL`、`possible_keys=NULL`、`Extra=Using where` |
| C7 | 前缀 LIKE | `code LIKE '42%'` | `IX_CODE` / 1113 / 1111 | `type=range`、`key_len` 是整列（utf8mb4 83） |
| C8 | 排序 LIMIT | `ORDER BY uid LIMIT 10` | `IX_UID` / 10 / 10 + `index sorted` | `type=index`、`key=ix_uid`、`Extra` 无 `Using filesort` |
| C9 | 低选择性 | `stat = 1` | `IX_STAT` / 33335 / 33334 | 两种可能：`ref` 用 `ix_stat`，或 `ALL` + `key=NULL`（放弃索引） |
| C10 | 覆盖 | `SELECT uid WHERE uid=42` | `IX_UID` / 101 / 100 | `Extra` 出现 `Using index`（对照 `SELECT *` 没有） |

几条读法：

- **C2**：H2 主键等值扫描 **2** 行（命中 1 + 末尾探 1）—— 「扫描 = 命中 + 1」在主键上也成立。
  H2 的主键索引名是自动生成的 `PRIMARY_KEY_5`，别当成 MySQL 的 `PRIMARY`（写断言时尤其别钉这个名）。
- **C5**：扫描 1001 与「只用 a」一模一样，命中 10 是 `cc` 事后过滤的；
  MySQL 用 `key_len = 5`（可空 INT：4 + 1）直接看出只吃到第一列，`Extra` 里可能带 `Using index condition`。
- **C7**：H2 把前缀 LIKE 改写成 `CODE >= '42' AND CODE < '43'`；`key_len` 是整列长度
  （`VARCHAR(20)` 在 utf8mb4 下 = 20×4 + 2 长度 + 1 可空 = 83，待 MySQL 确认）。
- **C8**：H2 多一行 `index sorted`（免排序）；MySQL 上对应的信号是 `Extra` 里**没有** `Using filesort`。
- **C9**：H2 仍然老老实实走 `IX_STAT`（扫三分之一）；MySQL 会不会嫌它不划算而改全表扫是成本决策，
  H2 模拟不了 —— 这是最典型的「必须等 MySQL」的一格。
- **C10**：H2 两条 SQL 读数完全一样（都是 `IX_UID` 扫 101），`scanCount` 不数回表；
  是否覆盖只看 MySQL 的 `Extra` 有没有 `Using index`。

### 4. 只能等 MySQL 的清单

1. `possible_keys`：候选索引列表 —— H2 计划只打印最终选中的路径，没有「候选」概念。
2. `key_len`：用了几字节、联合索引吃到第几列 —— H2 没有字节数。
3. `ref` / `filtered`：等值比较对象与过滤百分比 —— H2 只有 `scanCount` 与 `matched`。
4. 优化器会不会放弃索引（C9）—— 成本决策，必须实测。
5. `Extra` 全套：`Using index` / `Using filesort` / `Using temporary` / `Using index condition` ——
   H2 只有 `index sorted` 和 `direct lookup` 两个标记，不能画等号。
6. `rows` 是估算：MySQL 要看实测值用 `EXPLAIN ANALYZE`（8.0.18+）。

### 5. 今天的口径

- H2 读数（`day1-result.txt` 112 行，连跑两遍逐字一致）是**实测**；与 W09 Day 1 的 101 / 601 / 1001 / 1113 / 33335 完全对得上。
- 「MySQL 该看哪一列 + 预期值」全部是 **[待验]** 预期，不是实测结论。
- 10 条 SQL 已追加进 `w09-mysql-index/mysql-verify.sql` 第 10 段，账号到位先跑它。

## 五、踩的坑 / 注意

1. **主键等值 H2 扫描数是 2 不是 1**：命中 1 行 + 末尾探测 1 次。第一版想写 1，跑出来才改成 2。
2. **`PRIMARY_KEY_5` 是 H2 自动起的索引名**，不是 MySQL 的 `PRIMARY`；不进断言，只打印。
3. **H2 的 `EXPLAIN ANALYZE` 只有路径和 `scanCount`**：没有 `possible_keys` / `key_len` / 估算 `rows`，
   不要拿 H2 看到的去补 MySQL 的列。
4. 试连 MySQL 用的是只读 `SELECT VERSION();`，没动库。
5. 排版只对表格按显示宽度补空格（中文占两格）；`SQL / MySQL / 读法` 那几行是自由格式，不靠对齐。

## 六、待办

- [ ] 拿到 MySQL 账号后先跑 `w09-mysql-index/mysql-verify.sql`（第 1~9 段 W09、第 10 段今天的 10 条案例），
      把真实 `EXPLAIN` 结果与 `day1-result.txt` 的 `[待验]` 逐条对，差异写回 W10 笔记。
- [ ] Day 2：自己制造慢 SQL + 建索引前后对比（EXPLAIN 的正确用法）。
- [ ] `lab/04-slow-sql-explain` 今日已删（W10 的 `w10-explain/` 就是它的用途）；`02-code/lab/` 还剩 6 个空目录，后续再定。
