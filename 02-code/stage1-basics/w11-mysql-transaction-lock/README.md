# W11 · MySQL 事务与锁

> M3 第三周。W09 量的是「索引扫了多少行」，W10 认的是「EXPLAIN 每一列回答什么」；
> 这一周换到**事务**这一侧：W07 从 Spring 注解那一侧已经看过传播 / 回滚规则 / 嵌套，
> 现在往下挖一层 —— 数据库自己怎么保证「要么全生效、要么全不生效」，并发时谁看得见谁的修改。
> **MySQL 账号仍没拿到**（3306 在听，root 密码未知，今天又只读试了一遍，全 `1045`，没有重置库），
> 所以 Day 1 的读数全部在 **H2 2.2.224** 上取；**MySQL 栏一律 `[待验]`**，行锁 / 间隙锁两格不硬凑。
> Day 1（12-25）：ACID 四条各配一个最小实验 + 四个隔离级别 × 三种现象重做 + MVCC 视角（两个版本并存 / 写不阻塞读 / 快照何时定下 / 丢失更新）。

## 一、环境（同 W10）

| 项 | 结论 |
| :--- | :--- |
| MySQL | 装了，`E:\MySQL\MySQL Server 8.0`，8.0.41，3306 在听 |
| 今天试连 | 只读试了空密码 + `root` / `123456` / `mysql` / `1234` / `password`，全 `ERROR 1045`；**没重置它** |
| 今天怎么办 | H2 2.2.224 实测（`jdbc:h2:mem:...` 每个实验一个独立库）；MySQL 的机制与读数标 `[待验]` |
| 依赖 | `lib/` 只有 1 个 jar：`h2-2.2.224.jar`（从 w10 拷）；本周仍不起 Spring |
| JDK | 17（`run.sh` 里固定了 PATH，不设会编出 major 67 的 class） |

## 二、怎么跑

```bash
export PATH="/c/Program Files/Java/jdk-17/bin:$PATH"    # 只有 run.sh 会自动 export；手动 javac/java 要自己来
./run.sh AcidFour          # ACID 四条各一个最小实验
./run.sh IsolationView     # 四个隔离级别 × 脏读 / 不可重复读 / 幻读
./run.sh MvccProbe         # 两个版本并存 / 写不阻塞读 / 快照何时定下 / 丢失更新
./run.sh                   # 默认 = day1.AcidFour
./run.sh day1.MvccProbe    # 全名写法
```

快照 `day1-result.txt` 用直接 `java` 生成（`./run.sh` 会把 javac 那两行提示也打进去），
三条入口各带一行 `==================== day1/Class ====================` 头：

```bash
java -Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8 \
     -cp "out;lib/*" com.newt.java48.w11.day1.AcidFour
java -Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8 \
     -cp "out;lib/*" com.newt.java48.w11.day1.IsolationView
java -Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8 \
     -cp "out;lib/*" com.newt.java48.w11.day1.MvccProbe
```

## 三、目录

```text
w11-mysql-transaction-lock/
├── lib/h2-2.2.224.jar
├── src/main/java/com/newt/java48/w11/
│   ├── day1/AcidFour.java          A 原子性 / C 一致性 / I 隔离性 / D 持久性 + 总账表
│   ├── day1/IsolationView.java     四级别 × 三现象（每个「级别×现象」独立内存库）+ 汇总矩阵
│   ├── day1/MvccProbe.java         A 两版本并存 / B 写不阻塞读 / C 快照何时定 / D 丢失更新 + 总账
│   └── support/Db.java             开库 / 设级别 / 建 account（带 CHECK 约束）/ 单值查询 / 报错压一行 / 排版
├── day1-result.txt                 177 行（三入口拼接），连跑两遍逐字一致
├── run.sh / run.bat
└── sources.txt
```

- 工程共 **4 个 java / 5 个 class**（IsolationView 带一个内部 `Result` record）。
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

## 五、下一步

- **W11 Day 2**：MVCC 深挖 + 锁（行锁 / 间隙锁）—— 先看 `information_schema.INNODB_TRX` / `performance_schema.data_locks` 之类的口子能不能在 H2 上模拟，**模拟不了就如实标 `[待验]`**，不硬凑。
- 账号到手后补跑 MySQL 验证脚本（W09 的 `mysql-verify.sql` 11 段 + W11 待验清单）。
