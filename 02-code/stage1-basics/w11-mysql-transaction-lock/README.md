# W11 · MySQL 事务与锁

> M3 第三周。W09 量的是「索引扫了多少行」，W10 认的是「EXPLAIN 每一列回答什么」；
> 这一周换到**事务**这一侧：W07 从 Spring 注解那一侧已经看过传播 / 回滚规则 / 嵌套，
> 现在往下挖一层 —— 数据库自己怎么保证「要么全生效、要么全不生效」，并发时谁看得见谁的修改。
> **MySQL 账号仍没拿到**（3306 在听，root 密码未知，今天又只读试了一遍，全 `1045`，没有重置库），
> 所以 Day 1 的读数全部在 **H2 2.2.224** 上取；**MySQL 栏一律 `[待验]`**，行锁 / 间隙锁两格不硬凑。
> Day 1（12-25）：ACID 四条各配一个最小实验 + 四个隔离级别 × 三种现象重做 + MVCC 视角（两个版本并存 / 写不阻塞读 / 快照何时定下 / 丢失更新）。
> Day 2（12-28）：MVCC 再深一层（一个事务里的三个视角 / 当前读撞上快照 / 写冲突的范围 / 快照由哪条语句定下）+ 行锁 / 间隙锁在 H2 上能验到哪一层 + MySQL 待验脚本 `mysql-verify.sql`。
> Day 3（12-28）：收尾封板 —— `day3/BoardCheck` 五段 22 条断言（实测 22/22，负向验证 21/22），W11 封板（H2 口径；
> 六格里 4 格已勾，行锁 / 间隙锁 两格仍不勾，等 MySQL 账号）。

## 一、环境（同 W10）

| 项 | 结论 |
| :--- | :--- |
| MySQL | 装了，`E:\MySQL\MySQL Server 8.0`，8.0.41，3306 在听 |
| 今天试连 | 12-25 / 12-28 都只读试过（空密码 + `root` / `123456` / `mysql` / `1234` / `password`），全 `ERROR 1045`；**没重置它** |
| 今天怎么办 | H2 2.2.224 实测（`jdbc:h2:mem:...` 每个实验一个独立库）；MySQL 的机制与读数标 `[待验]`，两会话步骤见 `mysql-verify.sql` |
| 依赖 | `lib/` 只有 1 个 jar：`h2-2.2.224.jar`（从 w10 拷）；本周仍不起 Spring |
| JDK | 17（`run.sh` 里固定了 PATH，不设会编出 major 67 的 class） |

## 二、怎么跑

```bash
export PATH="/c/Program Files/Java/jdk-17/bin:$PATH"    # 只有 run.sh 会自动 export；手动 javac/java 要自己来
./run.sh AcidFour          # ACID 四条各一个最小实验
./run.sh IsolationView     # 四个隔离级别 × 脏读 / 不可重复读 / 幻读
./run.sh MvccProbe         # Day 1：两个版本并存 / 写不阻塞读 / 快照何时定下 / 丢失更新
./run.sh MvccDeeper        # Day 2：MVCC 再深一层（三个视角 / 当前读撞快照 / 写冲突范围 / 快照谁定）
./run.sh LockScope         # Day 2：行锁 / 间隙锁 H2 能验到哪一层 + 真互等死锁
./run.sh BoardCheck        # Day 3：封板自检 22 条断言（FAIL 即 exit=1）
./run.sh                   # 默认 = day1.AcidFour
./run.sh day2.MvccDeeper   # 全名写法
```

快照 `day1-result.txt` / `day2-result.txt` / `day3-result.txt` 用直接 `java` 生成（`./run.sh` 会把 javac 那两行提示也打进去），
每条入口各带一行 `==================== dayN/Class ====================` 头：

```bash
java -Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8 \
     -cp "out;lib/*" com.newt.java48.w11.day1.AcidFour
java -Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8 \
     -cp "out;lib/*" com.newt.java48.w11.day1.IsolationView
java -Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8 \
     -cp "out;lib/*" com.newt.java48.w11.day1.MvccProbe
java -Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8 \
     -cp "out;lib/*" com.newt.java48.w11.day2.MvccDeeper
java -Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8 \
     -cp "out;lib/*" com.newt.java48.w11.day2.LockScope
java -Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8 \
     -cp "out;lib/*" com.newt.java48.w11.day3.BoardCheck
```

> `LockScope` 的 D 段开两条线程互等（`Thread.sleep(200)` 让先发起的先排队），输出在 `join()` 之后统一打印，
> 快照不随线程调度抖动；哪条被回滚是 H2 的判法（后发起那条），别当通用规律。

## 三、目录

```text
w11-mysql-transaction-lock/
├── lib/h2-2.2.224.jar
├── src/main/java/com/newt/java48/w11/
│   ├── day1/AcidFour.java          A 原子性 / C 一致性 / I 隔离性 / D 持久性 + 总账表
│   ├── day1/IsolationView.java     四级别 × 三现象（每个「级别×现象」独立内存库）+ 汇总矩阵
│   ├── day1/MvccProbe.java         A 两版本并存 / B 写不阻塞读 / C 快照何时定 / D 丢失更新 + 总账
│   ├── day2/MvccDeeper.java        A 三个视角 / B 当前读撞快照 / C 写冲突范围 / D 快照谁定 + 总账
│   ├── day2/LockScope.java         A 锁行不锁列 / B 没有间隙锁 / C 同主键插入 / D 真互等死锁 + 总账
│   ├── day3/BoardCheck.java        封板自检：五段 22 条断言（FAIL 即 exit=1）
│   └── support/Db.java             开库 / 设级别 / 建 account（带 CHECK 约束）/ 单值查询 / 报错压一行 / 排版
├── day1-result.txt                 177 行（三入口拼接），连跑两遍逐字一致
├── day2-result.txt                 136 行（两入口拼接），连跑两遍逐字一致
├── day3-result.txt                 69 行（BoardCheck 单入口 + 一行头），连跑三遍逐字一致
├── mysql-verify.sql                等 MySQL 账号后补跑的 [待验] 清单（两会话步骤 + 预期）
├── run.sh / run.bat
└── sources.txt
```

- 工程共 **7 个 java / 8 个 class**（IsolationView 带一个内部 `Result` record）。
- 底座：`account(id INT PRIMARY KEY, owner VARCHAR(20), balance INT NOT NULL, CHECK (balance >= 0))`，初始 alice=1000 / bob=1000。
- 每个实验一个独立内存库（`w11acid_*` / `w11iso_*` / `w11mvcc_*`），前面段落不会污染后面的读数。

## 四、Day 1（2026-12-25）· ACID + 隔离级别 + MVCC

### 1. ACID 四条各一个最小实验（`day1/AcidFour`）

| 特性 | 实验 | H2 2.2.224 实测 |
| :--- | :--- | :--- |
| A 原子性 | 一个事务里改 2 行（alice 700 / bob 900）→ 回滚；对照：同两条改提交 | 回滚后自己 / 旁观都是 `1000/1000`；提交后都是 `700/900`；事务内自己读到 `700/900`、旁观仍 `1000/1000` |
| C 一致性 | 一个事务两步转账 100；再试 `balance = -1`（CHECK）、重复主键插入 | 转账后 `900 / 1100`，总额 2000 不变；违规被拒 **23513**（Check constraint violation）/ **23505**（Unique index or primary key violation），总额仍 2000 |
| I 隔离性 | c1 改 alice=800 未提交；c2 读 alice，同时改 bob=1200 并提交；c1 提交后再读 | c1 未提交时 c2 读到 `1000`；c1 自己读到 `800`；c1 提交后 c2 读到 `800`；两笔提交都在（`800 / 1200`） |
| D 持久性 | 提交 888 → 关连接 → 换新连接读；回滚 111 → 换新连接读；autocommit 单条 UPDATE | 新连接读到 `888`；回滚的 `111` 不见了；autocommit 那条 `222` 直接可见（每条 SQL 自成一个提交事务） |

三条读法：

1. **原子性看「一半」**：事务内两条 UPDATE 都生效了（自己读 `700/900`），但旁观连接仍是 `1000/1000`，直到 `ROLLBACK` 后自己也回到 `1000/1000` —— 回滚是整笔账一起抹。
2. **一致性守的是「数据库定义的规则」**（主键 / 非空 / CHECK / 唯一）；业务规则（比如总额、库存）事务不管 —— W07 Day 2 写偏斜四个级别全没挡就是例子。
3. **持久性在 H2 内存库只能验到「跨连接可见、关连接不丢」**：`DB_CLOSE_DELAY=-1` 也只让库活到 JVM 退出；掉电不丢靠 redo log 落盘，MySQL 上 `[待验]`。

### 2. 四个隔离级别 × 三种现象（`day1/IsolationView`）

- 新连接默认级别 = **2（RC）**；`setTransactionIsolation(RU)` 后读回 = **1**（H2 没把 RU 降级，所以脏读真能造出来）。
- 每个「级别 × 现象」开一个独立内存库（`w11iso_A_RU` 这种命名）：`w11iso_A_*` 脏读、`_B_*` 不可重复读、`_C_*` 幻读。

| 现象 | 做法 | 实测（H2 2.2.224） |
| :--- | :--- | :--- |
| 脏读 | 写者改 999 不提交、随即回滚；读者在回滚前读一次、回滚后再读 | RU：`999 → 1000`（**发生**）；RC / RR / SER：`1000 → 1000`（挡住） |
| 不可重复读 | 读者先读 1000；写者改 555 并提交；读者再读 | RU / RC：`1000 → 555`（**发生**）；RR / SER：`1000 → 1000`（挡住） |
| 幻读 | 读者先数 `balance >= 100` 得 2 行；写者插一行（id=3, 500）提交；读者再数 | RU / RC：`2 → 3`（**发生**）；RR / SER：`2 → 2`（挡住） |

汇总矩阵（跑出来的，不是抄文档）：

| 现象 | RU | RC | RR | SER |
| :--- | :--- | :--- | :--- | :--- |
| 脏读 | 发生 | 挡住 | 挡住 | 挡住 |
| 不可重复读 | 发生 | 发生 | 挡住 | 挡住 |
| 幻读 | 发生 | 发生 | 挡住 | 挡住 |

> H2 的 RR 与 SER 都是**快照实现**（整个事务看同一份数据），所以幻读顺带一起挡了。
> MySQL 8.0 InnoDB 默认 RR、靠快照 + 间隙锁（Next-Key Lock），表现与 H2 不同 —— **H2 这张矩阵不能搬去 MySQL**，`[待验]`。

### 3. MVCC：谁在什么时候看见了哪个版本（`day1/MvccProbe`）

#### A 两个版本并存

写者把 alice 从 1000 改成 1100，先不提交，再提交：

| 读的连接 | 写者未提交时 | 写者提交后（同一事务内） | 自己事务提交后再读 |
| :--- | :--- | :--- | :--- |
| RC 事务连接 | 1000 | **1100** | 1100 |
| RR 事务连接 | 1000 | **1000** | 1100 |
| 旁观新连接（autocommit） | 1000 | 1100 | - |

- 未提交的 1100 **不进别人视野**；提交之后 RC（每条 SELECT 新快照）与旁观看到 1100，RR 仍是 1000 —— 同一时刻库里两个版本并存。
- 提交不是「把旧值改掉」，是「让新版本对后来的读可见」。

#### B 写不阻塞读；但挡写 / 当前读

写者持 `id1 = 777` 未提交（写锁在手），其他连接（RC，`LOCK_TIMEOUT 500`）：

| 动作 | 结果 |
| :--- | :--- |
| 普通 `SELECT balance ... id=1` | 读到 **1000**（快照读，不等锁） |
| `UPDATE account ... id=1`（写同一行） | 等锁 500ms 后 **50200 / HYT00**：`Timeout trying to lock table "ACCOUNT"` |
| `SELECT ... id=1 FOR UPDATE`（当前读） | 同样 **50200 / HYT00** 超时（当前读要锁） |
| 改另一行 `id2 = 666` 并提交 | 成功、`id2=666`（不同行不被阻塞） |
| 写者 `ROLLBACK` 后读 id1 | `1000`（777 没留下） |

- 结论：**写不阻塞快照读；写只挡「另一个写」或「当前读（FOR UPDATE）」同一行的会话**。
- H2 报错文案写的是 `lock table "ACCOUNT"`，但改另一行能成功提交 → 不是整表互斥。H2 的锁粒度与 MySQL 行锁 / 间隙锁的实现差别 `[待验]`，不往下推。

#### C 快照在第一条读时定下

RR 连接 c1 只打开并 `setAutoCommit(false)`、还没发任何 SQL；c2 先提交 444，再提交 333：

| 时刻 | c1 的动作 | id1 读数 |
| :--- | :--- | :--- |
| 打开 RR 连接、`setAutoCommit(false)`，尚未读 | （还没发 SQL） | - |
| c2 提交 444 之后 | 第一次读 | **444** |
| c2 再提交 333 之后 | 第二次读 | **444** |
| c1 自己 `commit()` 之后 | 再读 | **333** |

- 快照不是连接打开 / `setAutoCommit(false)` 那一刻定的，是**第一条读**定的；之后固定到事务结束。
- 对照 RC：每条 SELECT 都是一份新快照（A 段 rc 从 1000 变 1100）。
- MySQL InnoDB 的 ReadView 也是「第一次快照读时创建」的说法 —— 实测 `[待验]`。

#### D 丢失更新：读旧值算完写回去，会怎样

c1 读到 1000 → c2 把 alice 改成 555 并提交 → c1 写回 `1000 + 100 = 1100`：

| c1 级别 | c1 写回结果 | 最终值 | 含义 |
| :--- | :--- | :--- | :--- |
| RC | 成功（写入 1100） | **1100** | c2 的 555 被覆盖（丢失更新） |
| RR | 失败 **40001 / 40001**：`Deadlock detected. The current transaction was rolled back.` | **555** | 写冲突被挡住 |
| SER | 失败 **40001 / 40001**：同上 | **555** | 同 RR |

- H2 的 40001 文案写 `Deadlock detected`，但场景里只有一个写者、没有互相等锁 —— 是**快照写冲突**，H2 复用了这个错误码 / 文案（W07 Day 2 也见过）。按错误码与现象记，别按文案下「死锁」结论。
- 挡住的代价是写要能重试；放行的代价是 555 被悄无声息覆盖。
- MySQL InnoDB 的 RR 下 `UPDATE` 是当前读、会先等 c2 的写锁，等 c2 提交后再按 `SET balance = 1100` 改 —— 同一交错在 MySQL 上可能照样变成 1100 `[待验]`，机制不同，不能照搬 H2 的结论。

### 4. 本次踩到的坑 / 差点写错的读法

1. **报错原文把整张表撑爆**：一致性第一版直接把 `SQLException` 全文（含 `SQL statement: UPDATE ...` 和自动约束名 `CONSTRAINT_E4`）塞进单元格，整行被撑到 300 多字符宽；改成 `Db.err` 在 `; SQL statement:` 前截断，读法才对齐。自动约束名不进任何结论（下次重跑编号可能变）。
2. **原子性只看旁观连接会读错**：未提交时旁观连接读到 `1000/1000`，单看这一列会写成「事务里的 UPDATE 没生效」。补了「自己连接在事务内读到 `700/900`」这一列才说清：写的效果先只有本事务可见，回滚是整笔账一起抹。
3. **H2 的 40001 文案写 `Deadlock detected`**：我们的场景只有一个写者、两行没有交叉等锁 —— 这是快照写冲突（H2 复用 40001 与 Deadlock 文案，W07 Day 2 同款），不能按文案写成「死锁」。
4. **`setAutoCommit(false)` 不等于快照已经定下**：c1 关了自动提交还没读过任何东西，c2 先提交 444，c1 第一次读就是 444 —— 快照定在「第一条读」，不是「打开连接 / 关自动提交」。
5. **别从报错文案推锁范围**：50200 文案写 `Timeout trying to lock table "ACCOUNT"`，但改另一行（id2）能更新、能提交 → 不是整表互斥。H2 锁粒度不往 MySQL 行锁 / 间隙锁上推，全标 `[待验]`。
6. **`SELECT ... FOR UPDATE` 先实测再写文案**：H2 2.2.224 支持它，且在写锁被占时同样 50200 超时（说明它是「当前读」）；如果照直觉写「H2 不支持 FOR UPDATE」就错了。

### 5. 口径与待验清单（等 MySQL 账号）

- 今天全部读数是 **H2 2.2.224** 内存库实测；H2 的 RR / SER 是快照实现，**MySQL 8.0 InnoDB 的 RR 靠快照 + 间隙锁**，机制不同、读数可能不同。
- 行锁 / 间隙锁两格**今天不勾**：H2 的 `lock table` 报错、`FOR UPDATE` 的 50200 都不等于 InnoDB 的行锁 / Next-Key Lock 行为。
- 拿到 MySQL 账号后要重验：
  1. 四级别 × 三现象矩阵（尤其 MySQL 默认 RR 下的幻读与 `SELECT ... FOR UPDATE`）。
  2. 丢失更新在 InnoDB RR 下的实际结果（当前读 + 行锁）。
  3. 行锁（两连接更新同一行 / 不同行）与间隙锁（范围条件锁住不存在的行 / 插入被挡）。
  4. 持久性（redo log / `innodb_flush_log_at_trx_commit`）—— H2 内存库验不了掉电。
  5. MVCC 版本链 / ReadView 的实际可见性。

## 五、Day 2（2026-12-28）· MVCC 再深一层 + 行锁 / 间隙锁能验到哪一层

### 1. MVCC 再深一层（`day2/MvccDeeper`）

#### A 一个事务里的三个视角：自己改的读得到，别人已提交的看不见

| 时刻 | c1.id1 | c1.id2 | 旁观.id1 | 旁观.id2 |
| :--- | ---: | ---: | ---: | ---: |
| 1 首读（快照定下） | 1000 | 1000 | 1000 | 1000 |
| 2 c1 改 id2=800 未提交 | 1000 | 800 | 1000 | 1000 |
| 3 w 改 id1=555 并提交 | 1000 | 800 | 555 | 1000 |
| 4 c1 ROLLBACK 后再读 | 555 | 1000 | 555 | 1000 |

- 同一个事务看到的是「自己的改动 + 一份定住的旧快照」：自己改的 id2 立刻读到 800，别人已经提交的 id1=555 仍是 1000。
- **ROLLBACK 之后下一条 SELECT 是新事务**，一读就是 555 —— 不是「回到旧快照」；未提交的 800 跟着回滚没了。commit 之后同理。

#### B 当前读撞上快照：RR 事务别人先提交 555，这时 `FOR UPDATE` 读哪一版

| 步骤 | RR 事务（c1） | RC 事务（c1） |
| :--- | :--- | :--- |
| 首读 id1 | 1000 | 1000 |
| w 提交 555 后 · 普通 SELECT | 1000 | 555 |
| `SELECT ... FOR UPDATE`（当前读） | **失败 40001** `Deadlock detected` | 555 |
| FOR UPDATE 之后 · 普通 SELECT | 1000 | 555 |
| commit 结果 | 成功 | 成功 |
| commit 后再读 | 555 | 555 |

- RC 每条语句取新快照，普通 SELECT 与 FOR UPDATE 都是 555。
- H2 的 RR 下，FOR UPDATE 是当前读、要读最新已提交版本；可这一行在快照之后被别人提交改过 → 直接报 **40001**（还是快照写冲突那一类，没有互等，不是 50200 等锁超时）。
- 被拒之后事务没作废：下一条普通 SELECT 仍是 1000，commit 照样成功，commit 后再读才是 555。
- **MySQL InnoDB 的 RR 下 FOR UPDATE 直接读到最新 555、不会报错** —— H2 这条行为与 InnoDB 不同，`[待验]`。

#### C 写冲突的范围：按行，不按表、不按整个事务

| 级别与交错 | c1 写 id1=1100 的结果 | 最终 id1 | 最终 id2 | 说明 |
| :--- | :--- | ---: | ---: | :--- |
| RR · w 改的是 id2 | 成功 | 1100 | 555 | 没碰过的行照写 |
| RR · w 改的是 id1 | 失败 40001 `Deadlock detected` | 555 | 1000 | 同一行被改过 → 挡住 |
| RC · w 改的是 id1 | 成功 | 1100 | 1000 | c1 覆盖 555（丢失更新） |

- 判据是「我要写的这一行，在我快照定下之后有没有别人提交过」，粒度是**行**；第 2 行里没碰过的 id2 还是 1000。
- InnoDB RR 的 UPDATE 是当前读：c1 先等写锁，等 w 提交后按新值改，结果可能照样 1100 `[待验]`。

#### D 快照谁定：第一条语句是 UPDATE 时，快照算哪一刻的

| 步骤 | RR 事务（c1） | RC 事务（c1） |
| :--- | :--- | :--- |
| 第一条语句 `UPDATE id2=800`（还没 SELECT） | - / 800 | - / 800 |
| w 提交 id1=555 之后 · 第一次 SELECT | **1000 / 800** | 555 / 800 |
| commit 后再读 id1 | 555 | 555 |

- RR 事务第一条语句是 UPDATE（不是 SELECT），之后 w 才提交 555；c1 第一次 SELECT 读 id1 仍是 1000 → **快照在事务里第一条 SQL 执行时就定了，写也算一条语句**。
- **修正 Day 1 C 的说法**：当时说「快照定在第一条读」，是因为那时事务里还没发过任何 SQL（第一条读 = 第一条语句）；今天补上「第一条是写」的情况 —— 写也把快照钉住。只有 `setAutoCommit(false)` 本身不算（Day 1 C 已证）。
- InnoDB 的 ReadView 在第一条一致性读时创建，先 UPDATE 再 SELECT 会不会看到中间的提交 `[待验]`（`mysql-verify.sql` 第 5.2 段，二选一照实记）。

### 2. 行锁 / 间隙锁：H2 2.2.224 能验到哪一层（`day2/LockScope`）

#### A 行锁锁的是「行」不是「列」

| 动作 | 结果 |
| :--- | :--- |
| c1 改 id1.balance=777，未提交 | - |
| c2 改 id1.owner（同一行、另一列） | 失败 **50200 / HYT00**：`Timeout trying to lock table "ACCOUNT"` |
| c2 改 id2.balance=666（另一行） | 成功 |
| c1 回滚后读 id1 | `balance=1000，owner=alice` |

#### B 没有间隙锁：范围锁只锁「当时命中的现有行」

| c1 的范围锁写法（未提交） | c2 INSERT id=3（balance=500，落在范围内） | c2 改范围内已有的 id2 |
| :--- | :--- | :--- |
| 范围当前读 `WHERE balance >= 100 FOR UPDATE` | **成功** | 失败 50200 |
| 范围写 `UPDATE balance = balance + 10`（全部行） | **成功** | 失败 50200 |

- 两种范围锁都把当时命中的两行锁住，但新插的 id=3（500，落在同一范围）没人挡 → **H2 没有间隙锁**。
- 新行对 c1 只是快照外看不见（不报错）；InnoDB RR 下范围当前读 / 范围写会加 next-key lock（记录锁 + 间隙锁）挡住插入，RC 下基本不加 `[待验]`。

#### C 同一个主键的 INSERT 并发：等锁，不是唯一冲突

| 动作 | 结果 |
| :--- | :--- |
| c1 INSERT id=5 未提交；c2 INSERT id=5（同主键） | 失败 **50200**：`Timeout trying to lock table {0}`（等锁，不是 23505） |
| c2 INSERT id=6（另一主键） | 成功 |
| c1 ROLLBACK 后 c4 再 INSERT id=5 | 成功，owner=eve2 |
| 另一组：c1 INSERT id=5 并提交；c2 INSERT id=5 | 失败 **23505**：`Unique index or primary key violation` |

- 前一个还没提交时，数据库不知道 5 号最后留不留，第二个 INSERT 只能排队等锁；前一个回滚 → 直接成功；前一个提交 → 才撞 23505。
- H2 等锁文案里的 `{0}` 是没填表名的占位符，不是读数。InnoDB 上这会把重复键检查的 S 锁等出来，前一个提交后报 1062 `[待验]`。

#### D 真互等才 `Deadlock detected`：对照 Day 1 D 的「假死锁」

| 步骤 | 结果 |
| :--- | :--- |
| c1 改 id1=700（未提交） / c2 改 id2=800（未提交） | 各锁一行，互不相干 |
| c1 线程再改 id2=701（先发起，排在 c2 后面等锁） | **成功** |
| c2 线程再改 id1=801（后发起，撞上环） | **失败 40001**：`Deadlock detected. The current transaction was rolled back.` |
| c1 提交后读 id1 / id2 | **700 / 701**（c2 先改的 800 跟着它整笔回滚没了） |

- c1 等 c2 的 id2 锁、c2 等 c1 的 id1 锁 → 环一出现，H2 把后发起的那条判死锁、整笔事务回滚，另一个的等待随即放行。
- **对照 Day 1 D**：那里只有一个写者、没有互等，40001 + `Deadlock detected` 是快照写冲突复用了同一套码和文案。同样两个词两种意思，看有几个写者、谁在等谁。
- 本次被回滚的是后发起的 c2，这是 H2 的判法不是通用规律；MySQL 报 1213，回滚 undo 量小的那条，还会在 `SHOW ENGINE INNODB STATUS` 的 `LATEST DETECTED DEADLOCK` 留记录 `[待验]`。

#### 总账（H2 实测 vs InnoDB 待验）

| 问题 | H2 2.2.224 实测 | MySQL InnoDB `[待验]` |
| :--- | :--- | :--- |
| 行锁粒度 | 行级：同一行改另一个字段也挡（50200）；另一行照常改 | 索引记录上的行锁 |
| 间隙锁 | 没有：范围当前读 / 范围写都挡不住 INSERT 新行 | RR 范围当前读加 next-key lock 挡插入 |
| 同主键 INSERT | 前一个未提交 → 等锁 50200；回滚 → 成功；提交 → 23505 | 重复键检查等 S 锁；提交后 1062 |
| 互等死锁 | 40001 整笔回滚一条；单写者的 40001 是快照写冲突（Day 1 D） | 1213，回滚 undo 量小的一条；INNODB STATUS 有记录 |

### 3. 本次踩坑 / 差点写错

1. **以为「ROLLBACK 后回到旧快照」**：实测下一条 SELECT 一读就是 555 —— rollback 结束事务，下一条语句重新取快照。
2. **以为「快照定在第一条 SELECT」**：D 段探针推翻 —— 第一条语句是 UPDATE 也把快照钉住（首读仍是 1000）；Day 1 C 只是因为当时一条 SQL 都没发。
3. **以为 H2 的 FOR UPDATE 只会等锁**：RR 下撞上「快照之后别人提交过的行」直接报 40001，不是 50200 超时；同一句在 RC 下正常读到 555。
4. **差点拿 Day 1 D 的 40001 解释死锁**：真互等（LockScope D）才是死锁；单写者那个是快照写冲突复用文案。
5. **同主键 INSERT 被挡以为是 23505**：前一个未提交时是等锁 50200（文案还带 `{0}` 占位符），提交后才 23505。
6. **范围 FOR UPDATE 的惰性结果集**：用 `Db.count` 把两行都 fetch 完再断言锁结果，不赌 H2 只锁第一行。

### 4. MySQL 待验脚本 `mysql-verify.sql`（等账号）

等 root 密码拿到后按 `[A]` / `[B]` 两会话顺序跑，文件头部有「H2 读数 vs InnoDB 预期」对照表：

| 段 | 验什么 | H2 已测 → MySQL 预期 `[待验]` |
| -: | :--- | :--- |
| 1 | 脏读 RU / RC | RU 发生、RC 挡住（预期一致） |
| 2 | 不可重复读 RC / RR | RC 发生、RR 挡住（预期一致） |
| 3 | 幻读：RR 快照读 vs 当前读 | 快照读 2→2；`FOR UPDATE` 当前读看到 3 |
| 4 | 丢失更新 | H2 RR 报 40001；InnoDB RR 的 UPDATE 是当前读，预期成功 1100 |
| 5 | 快照何时定（5.1 首读 / 5.2 先写后读 / 5.3 当前读撞快照） | 5.2 二选一照实记；5.3 预期 555 不报错 |
| 6 | 行锁：同行不同列 / 不同行 / `data_locks` | 预期 1205（1s 超时）；不同行成功 |
| 7 | 间隙锁：RR 挡 INSERT、RC 不挡、无索引列反例 | RR 预期 1205；RC 预期成功 |
| 8 | 同主键并发 INSERT | 未提交 1205；提交后 1062 |
| 9 | 交叉更新死锁 | 1213，回滚 undo 量小的一条 |
| 10 | 观察视图 `innodb_trx` / `data_locks` / `data_lock_waits` | 贴哪几条 |

## 六、Day 3（2026-12-28）· 收尾封板（22 条断言）

`day3/BoardCheck` 把 Day 1 / Day 2 的稳定读数写成五段 **22 条断言**，任一条不成立即 `exit=1`：

| 段 | 条数 | 钉住什么 |
| :--- | ---: | :--- |
| S1 ACID | 4 | 回滚 2 写→0 留 / 对照提交；转账总额 2000 + 23513 / 23505；未提交不可见、提交后可见；888 换连接仍在、111 不见、autocommit 222 可见 |
| S2 四级别 × 三现象 | 5 | 默认级别 2、RU 设后读回 1；脏读 RU 999→1000；不可重复读 RU/RC 1000→555；幻读 RU/RC 2→3；汇总矩阵 3×4 |
| S3 MVCC 四追问 | 4 | 两版本并存（RC/旁观 1100、RR 1000、RR commit 后 1100）；写不阻塞读（SELECT 1000、写同行 / `FOR UPDATE` 50200、改 id2 成功）；首读 444 / 444 / commit 后 333；丢更新 RC 1100、RR/SER 40001 留 555 |
| S4 MVCC 再深一层 | 5 | 三个视角（自改 800、w 提交 555 仍 1000、rollback 后 555/1000）；RR `FOR UPDATE` 40001 且事务不作废；RC 555；写冲突按行；先写后读由第一条 SQL 定快照 |
| S5 H2 锁口径 | 4 | 锁行不锁列；没有间隙锁（两种范围锁下 INSERT 新行都成功）；同主键先等锁 50200 后判唯一；真互等一条成功一条 40001（不钉谁被回滚） |

- 实测 **22/22**、`exit=0`、连跑三遍逐字一致；`day3-result.txt` **69 行**。
- **负向验证**：改坏 S3-1（`rcAfter == 1100` → `== 1101`）单独编到临时目录，用 `cygpath -w` 转 classpath → `21/22`、`exit=1`，只有 S3-1 变红。
- 纪律：只钉错误码不钉文案（`{0}` / 自动约束名 / 复用文案）；不钉谁被回滚；行锁 / 间隙锁 与 InnoDB 的 1213 / 1062 / 1205 不进断言，仍 `[待验]`。
- 封板口径：**W11 封板（H2 口径）**，六格里 4 格已勾，行锁 / 间隙锁 两格等 MySQL 账号；`PROGRESS.md` **11/48**。

## 七、下一步

- **W12 · Redis 基础**（String / Hash / List / Set / ZSet、TTL、缓存、穿透 / 击穿 / 雪崩）：`w12-redis-basics/` 从 `.gitkeep` 建工程。
  本机 Redis 在 `C:\Program Files\Redis`、6379 在听，但 `redis-cli ping` 回 `NOAUTH`（密码未知）—— 开工先解决认账或起自己的实例，别改别人的配置。
- **账号到手后**：先跑 W09 的 `mysql-verify.sql`（11 段），再跑本工程 `mysql-verify.sql`（10 段），把 `[待验]` 逐条换成实测；行锁 / 间隙锁两格届时再勾。
