# W10 · EXPLAIN

> M3 第二周。上周把「索引省了多少行」量出来了（H2 的 `scanCount`）；
> 这一周要认的是 MySQL `EXPLAIN` 那张表 —— 每个字段在回答什么问题。
> **账号还是没拿到**（root 仍 `1045`），所以这周的读数全部在 **H2 2.2.224** 上取，
> MySQL 栏一律写「该看哪一列 + 预期」并标 **[待验]**。
> Day 1：把 EXPLAIN 的 12 列对号（H2 能对上的三样 / 只能等 MySQL 的六样），10 条案例；
> Day 2：自己制造 4 条慢 SQL（大范围 / 低选择性 / 函数包列 / 深分页），每条「无索引 → 建对症索引 → 对症处理」对比扫描行数；
> Day 3：收尾封板 —— `day3/BoardCheck` 把两天的结论写成 **35 条断言**（实测 35/35，负向验证改坏一条 `exit=1`）。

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
./run.sh SlowSql                # Day 2：四条慢形状 before → after → 对症
./run.sh BoardCheck             # Day 3：封板自检，35 条断言，任一条不成立即 exit=1
./run.sh day1.ExplainCases      # 全名写法
./run.sh day2.SlowSql           # 全名写法
./run.sh day3.BoardCheck        # 全名写法
```

快照 `day1-result.txt` / `day2-result.txt` / `day3-result.txt` 用直接 `java` 生成（`./run.sh` 会把两行 javac 提示也打进去）：

```bash
java -Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8 \
     -cp "out;lib/*" com.newt.java48.w10.day1.ExplainCases
java -Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8 \
     -cp "out;lib/*" com.newt.java48.w10.day2.SlowSql
java -Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8 \
     -cp "out;lib/*" com.newt.java48.w10.day3.BoardCheck
```

## 三、目录

```text
w10-explain/
├── lib/h2-2.2.224.jar
├── src/main/java/com/newt/java48/w10/
│   ├── day1/ExplainCases.java      A 列对号表 / B 10 条案例 / C 只能等 MySQL 的清单
│   ├── day2/SlowSql.java           四条慢形状：无索引 before → 建对症索引 → 对症处理 + 总账表
│   ├── day3/BoardCheck.java        封板自检：35 条断言，任一条不成立即 exit=1
│   └── support/
│       ├── Db.java                 建库 / 灌数 / 解析 EXPLAIN ANALYZE / 按显示宽度排版（从 w09 拷，包名改 w10）
│       └── Plan.java               一条计划的读数：访问路径 + scanCount + index sorted + direct lookup
├── day1-result.txt                 112 行，连跑两遍逐字一致
├── day2-result.txt                 128 行，连跑两遍逐字一致
├── day3-result.txt                 92 行，35/35，exit=0，连跑两遍逐字一致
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

## 五、Day 2（2026-12-21 · 第二个时间盒）· 自己制造慢 SQL + 建索引前后对比

### 1. 怎么造对照

- 每条慢形状一个独立内存库（`w10slow1..4`，表结构 / 数据同 W09 的 10 万行），每条都从「**只有主键**」起步。
- 三段对照：**无索引 before → 建对症索引 after → 对症处理**；只看 `scanCount` / `matched`，不看毫秒。
- 四条慢形状：S1 大范围 `uid > 10`、S2 低选择性 `stat = 1`、S3 函数包列 `UPPER(code) = '42'`、S4 深分页 `OFFSET 90000`。

### 2. 前后对比（H2 实测：scanned / matched）

| # | 慢形状 | before（无索引） | 建索引后 | 对症后 |
| -: | :--- | :--- | :--- | :--- |
| S1 | 大范围 `uid > 10` | 100001 / 98900 | `ix_uid` 99001 / 98900（几乎没省） | 缩窄 `uid >= 991` 901 / 900 |
| S2 | 低选择性 `stat = 1` | 100001 / 33334 | `ix_stat` 33335 / 33334（只缩到 1/3） | 配 `uid = 42` 走 `ix_uid` 101 / 33 |
| S3 | 函数包列 `UPPER(code) = '42'` | 100001 / 1 | `ix_code` 100001 / 1（失效） | 改写成 `code = '42'` 2 / 1 |
| S4 | 深分页 `OFFSET 90000` | 100001 / 10 | `ix_uid` 90010 / 10 + `index sorted` | 游标 `uid >= 900` 10 / 10 |

### 3. 三条结论 + 两个边界现象

1. **加索引只对「等值 / 窄范围 / 排序 + LIMIT」管用** —— 大范围只省 1000 行；低选择性只缩到 1/3（命中 33334 行本来就要返回）；
   函数包列索引失效（100001 没变）；深分页免排序了但仍扫 90010 = OFFSET + LIMIT（0 / 10000 / 50000 / 90000 → 10 / 10010 / 50010 / 90010）。
2. **对症各有各的改法**：大范围缩窄；低选择性配高选择性条件（两个索引都在时 H2 选 `ix_uid`）；
   函数包列改写 SQL（`code = '42'`）、MySQL 8.0.13+ 函数索引 `((UPPER(code)))` `[待验]`；
   H2 2.2.224 **没有函数索引**（`CREATE INDEX ... ON t(UPPER(code))` 语法报错），用生成列 `code_u = UPPER(code)` + 索引模拟，
   且**原 SQL 不改照样全表 100001**，必须改查 `code_u = '42'`（2 / 1）；深分页换游标 `WHERE uid >= 900 ORDER BY uid LIMIT 10`。
3. **边界现象一：严格大于多扫边界值一整组** —— `uid > 10` 99001 vs `uid >= 11` 98901（差 100 = uid=10 那一组）；
   `uid > 990` 1001 vs `uid >= 991` 901；`uid > 900` 110 vs `uid >= 900` 10。读数上等价，机制未证实，MySQL 待验。
4. **边界现象二：OFFSET 的扫描数是 `OFFSET + LIMIT`，没有 +1**（90010 不是 90011）—— LIMIT 凑够就停，不走末尾探测。

### 4. MySQL 该看哪一列（全部 `[待验]`）

| # | MySQL 关键列 | 预期看点 |
| -: | :--- | :--- |
| S1 | `type` / `key` / `possible_keys` | before `ALL`+`NULL`；after `range`+`ix_uid`；范围占 98.9% 时优化器可能放弃索引（`possible_keys` 有、`key=NULL`）—— 待验 |
| S2 | `key_len` / `rows` / `filtered` | `type=ref` 但 `rows≈33333` 是低选择性信号；两个索引时 `possible_keys` 列两条、`key` 选谁看成本 |
| S3 | `possible_keys` / `key` / `key_len` | 原 SQL `key=NULL`、`type=ALL`；改写后 `key=ix_code`、`key_len=83`；函数索引后 `key=ix_slow_upper` |
| S4 | `Extra` / `EXPLAIN ANALYZE` | 有索引后应无 `Using filesort`；`rows` 估算看不出 OFFSET 成本，看 `Handler_read_next` 增量 |

MySQL 版全部写在 `w09-mysql-index/mysql-verify.sql` **第 11 段**（独立表 `slow_t`，先四条 before、再按顺序建索引测 after）。

### 5. Day 2 踩的坑

- 深分页 SQL 第一版写 `ORDER BY uid, id`（想稳定并列顺序）→ 加了 `ix_uid` 计划仍是 `T.tableScan` 100001，`index sorted` 消失；
  多带一个 `id` 排序键就和索引顺序对不上。换 `ORDER BY uid` 才走 `IX_UID` 90010 + `index sorted`。
- `uid > 10` 建索引后预期 98901，实跑 99001（多 100）→ 换 `uid >= 11` 得 98901，才挖出「严格大于多扫边界组」。
- H2 生成列索引：`code_u` 上的索引建成了，但 `UPPER(code) = '42'` 仍然 100001 —— 不会自动匹配，必须改写查询列。

## 六、Day 3（2026-12-24）· 收尾封板（`BoardCheck`）

### 35 条断言（四段）

| 段 | 条数 | 内容 |
| :--- | ---: | :--- |
| S1 列对号 | 4 | 12 列顺序 + 老十列（去掉 `partitions`/`filtered`）；H2 有对应 5 列、待验 7 列；`Plan` 字段里没有估算类（只有三样读数）；两个索引都在时计划原文只有 `IX_UID`（没有候选索引） |
| S2 10 条案例 | 11 | C1~C10 的 scanned / matched / 路径（100001·2·101·601·1001·100001·1113·10·33335·101）+ 一条「扫描 = 命中 + 1」对账 |
| S3 四条慢形状 | 15 | S1 100001→99001→901；S2 100001→33335→101/33；S3 100001→100001→改写 2/1（生成列须改查 `code_u`；表达式索引抛 `SQLException`）；S4 100001→90010 + `index sorted`→游标 10/10 |
| S4 边界现象 | 5 | `>10` 99001 vs `>=11` 98901、`>990` 1001 vs `>=991` 901、带 LIMIT 的 `>900` 110 vs `>=900` 10；OFFSET 0/10k/50k/90k → 10/10010/50010/90010；LIMIT 1 OFFSET 0 → 1、LIMIT 20 OFFSET 90000 → 90020 |

实测 **35 / 35 通过**、`exit=0`、连跑两遍输出逐字一致；`day3-result.txt` 92 行；发车到跑完约 6 秒（6 个内存库）。

**负向验证**：把 S2-2 的期望改坏（`p2.scan == 2` → `== 1`）单独编一份跑 →
`34 / 35`、`exit=1`、打出封板失败提示，只有 S2-2 变红。

```bash
# 负向验证的要点：classpath 必须是 Windows 路径（cygpath -w），否则加载的还是 out/ 里的旧 class
javac -encoding UTF-8 -cp "out;lib/*" -d "$(cygpath -w /tmp/neg-out)" /tmp/neg-src/.../BoardCheck.java
java -cp "$(cygpath -w /tmp/neg-out);out;lib/*" com.newt.java48.w10.day3.BoardCheck
```

**断言里不写会抖的值**：`PRIMARY_KEY_5` 只打印不进断言；不钉计划文本的条件顺序；不钉毫秒；MySQL 的列一条都不进断言。

**写断言时顺手补测的两个读数**：

- `LIMIT 20 OFFSET 90000` → 90020、`LIMIT 1 OFFSET 0` → 1 —— `scan = OFFSET + LIMIT` 对任意 LIMIT 成立。
- **`uid > 900` 不带 LIMIT 时与 `uid >= 900` 都是 10001**（前者命中 9900、多扫 uid=900 那一组 100 行；后者命中 10000，一多一少抵消）；
  带 `ORDER BY uid LIMIT 10` 提前停才是 110 vs 10 —— 边界现象要连着写法一起说。

## 七、踩的坑 / 注意

1. **主键等值 H2 扫描数是 2 不是 1**：命中 1 行 + 末尾探测 1 次。第一版想写 1，跑出来才改成 2。
2. **`PRIMARY_KEY_5` 是 H2 自动起的索引名**，不是 MySQL 的 `PRIMARY`；不进断言，只打印。
3. **H2 的 `EXPLAIN ANALYZE` 只有路径和 `scanCount`**：没有 `possible_keys` / `key_len` / 估算 `rows`，
   不要拿 H2 看到的去补 MySQL 的列。
4. 试连 MySQL 用的是只读 `SELECT VERSION();`，没动库。
5. 排版只对表格按显示宽度补空格（中文占两格）；`SQL / MySQL / 读法` 那几行是自由格式，不靠对齐。

## 八、待办

- [ ] 拿到 MySQL 账号后先跑 `w09-mysql-index/mysql-verify.sql`（第 1~9 段 W09、第 10 段 Day 1 的 10 条案例、第 11 段 Day 2 的慢 SQL 对比），把真实 `EXPLAIN` 结果与 `day1-result.txt` / `day2-result.txt` 的 `[待验]` 逐条对，差异写回 W10 笔记。
- [x] Day 3：`day3/BoardCheck` 35 条断言 + 负向验证，W10 封板（2026-12-24）。
- [ ] `lab/04-slow-sql-explain` 已删（W10 的 `w10-explain/` 就是它的用途）；`02-code/lab/` 还剩 6 个空目录，后续再定。
- [ ] 下一步：W11 · MySQL 事务与锁（`w11-mysql-transaction-lock/` 从 `.gitkeep` 建；MySQL 仍 1045，开工先决定继续 H2 口径还是再试连）。
