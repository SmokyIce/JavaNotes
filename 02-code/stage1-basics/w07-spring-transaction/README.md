# W07 · Spring 事务 ⭐

> M2 的第三周。W05 讲「Bean 怎么造出来」，W06 讲「方法被调用时谁插进来」，
> W07 问的是插进来之后那句最关键的话：**这次调用到底有没有一个事务？滚不滚？**
>
> 这一周不引入新概念，只把一句人人都背过的话拆开：
> 「`@Transactional` 保证要么全成功、要么全失败」—— **这句话有两个前提，都不写在注解上**：
> ① 调用必须穿过代理；② 抛的异常必须被 `rollbackOn` 认。

## 一、怎么跑（本机没有 Maven）

`lib/` 里 **11 个 jar**，Spring 仍是 **5.3.39**（W05/W06 的八个一个没换，事务另加三个）：

| jar | 大小 | 是不是本周新增 |
| :--- | ---: | :--- |
| `spring-core` | 1,490,485 B | W05 起 |
| `spring-beans` | 706,684 B | W05 起 |
| `spring-context` | 1,276,093 B | W05 起 |
| `spring-expression` | 294,249 B | W05 起 |
| `spring-aop` | 385,322 B | W05 起（事务拦截器就是它链上的一环） |
| `spring-jcl` | 25,161 B | W05 起（**不是** commons-logging） |
| `javax.annotation-api` | 26,586 B | W05 起（JDK 11+ 无 `javax.annotation`） |
| `aspectjweaver-1.9.7` | 2,087,074 B | W06 起（`@Aspect` / 切点解析） |
| **`spring-tx`** | **333,512 B** | 🆕 `@Transactional` / `TransactionInterceptor` / `TransactionTemplate` / `AbstractPlatformTransactionManager` |
| **`spring-jdbc`** | **428,714 B** | 🆕 `DataSourceTransactionManager` / `DataSourceUtils` / `DriverManagerDataSource` |
| **`h2-2.2.224`** | **2,614,933 B** | 🆕 内存库。**没有它就只能验「拦截器进没进」，验不了「回滚」** |

```bash
export PATH="/c/Program Files/Java/jdk-17/bin:$PATH"   # 必须先固定 17
./run.sh TxBasics            # A~F：从裸 JDBC 到 TransactionTemplate
./run.sh TxShapeRecheck      # 8 个形态：三种失效 + 受检异常 + rollbackFor
./run.sh Propagation         # P1/P2/P3：REQUIRED vs REQUIRES_NEW
```

> **为什么是 H2 而不是 MySQL**：这一周要验的是「事务边界」，不是「锁」。
> H2 内存库起一条连接是毫秒级，`DB_CLOSE_DELAY=-1` 让库在 JVM 里常驻，
> 而 `DriverManagerDataSource` 每次 `getConnection()` 都新开一条 ——
> **正好是演示「别人的事务我看不到」最省事的脚手架**。
> 拿不到 `DataSource` 就别写「回滚」的结论，那种结论没有证据（W06 封板时留的原话）。

## 二、目录

```text
w07-spring-transaction/
├── lib/                             11 个 jar
├── src/main/java/com/newt/java48/w07/day1/
│   ├── TxBasics.java                A~F  事务最小闭环
│   ├── PayService.java              接口（checkout 故意不标注解）
│   ├── PayServiceImpl.java          6 个方法，全部「写一行然后失败」
│   ├── TxShapeRecheck.java          8 个形态 + 汇总矩阵（含 1 次对照组）
│   ├── OuterService.java            P1/P2/P3 的外层
│   ├── InnerService.java            P1/P2/P3 的内层（只换 propagation）
│   ├── Propagation.java             时间线 + 动作计数 + 剩余 id
│   └── support/
│       ├── Db.java                  H2 + 旁观者视角的读法 + 每次 reset
│       ├── CountingTxManager.java   给真事务管理器装电表（5 个 protected 计数点）
│       └── Trace.java               毫秒级时间线
├── day1-result.txt                  三个入口的完整输出（185 行）
└── day1-spring-source.txt           11 段源码对照（行号与输出对撞）
```

## 三、Day 1 做了三段实验

### A~F：事务最小闭环（`TxBasics`）

在引入任何注解之前，先把「事务」这件事用裸 JDBC 走通一遍。
结论不是「要用事务」，而是**边界由 commit 的位置决定，跟注解没关系**：

| 段 | 干什么 | 实测 |
| :- | :--- | :--- |
| A | `autocommit=true` 插一行不提交 | 旁观者立刻看到 3 行 —— 每条语句自带一个事务 |
| B | `autocommit=false`，commit 前 | 同连接看到 3 行 / 旁观者 2 行 |
| C | `rollback()` | 同连接 3 → 2，旁观者始终 2 —— 不是删掉，是「当作没写过」 |
| D | `TransactionTemplate` 正常返回 | `ask=1 begin=1 commit=1`，行数 2→3 |
| E | 抛 `RuntimeException` | `commit=0 rollback=1`，行数 2→2 |
| F | 抛**受检**异常（sneaky throw） | **`commit=0 rollback=1`**，行数 2→2 |

F 是今天第一处反直觉：**同一个 `IOException`，`TransactionTemplate` 会滚，`@Transactional` 不会滚**。
因为模板的 catch 分两段：`catch (RuntimeException | Error)` 和 `catch (Throwable)`
（`TransactionTemplate:142 / :147`），后者把受检异常也接住、先 `rollbackOnException` 再包成
`UndeclaredThrowableException`（实测抛出的正是它，`cause` 是那个 `IOException`）。
而 `@Transactional` 的判断点是 `rollbackOn(ex)`，默认实现只有
`ex instanceof RuntimeException || ex instanceof Error`（`DefaultTransactionAttribute:186`）。

### 8 个形态（`TxShapeRecheck`）

W06 用「只 count++ 的拦截器替身」证明过「拦截器没进」，今天换成**真的** `TransactionInterceptor` 再问一遍，
并加了两个新问题。所有 case 统一成「**写一行 → 失败**」，看失败之后脏数据留没留下：

```text
形态                                  进入tx   ask begin commit rollback  行数 期望  结论
S0 外部调用 payThenFail               true       1     1      0        1    2    2  OK
S1 自调用 this.payThenFail            false      0     0      0        0    3    3  OK  脏数据
S2 方法不在接口里 refundThenFail      false      0     0      0        0    3    3  OK  脏数据
S4 受检异常 + 默认 @Transactional     true       1     1      1        0    3    3  OK  脏数据
S5 受检异常 + rollbackFor=Exception   true       1     1      0        1    2    2  OK
S3 final 方法 auditThenFail           false      0     0      0        0    3    3  OK  脏数据
S3a final + 读注入字段                false      0     0      0        0    2    2  OK
S3b CGLIB 对照 payThenFail            true       1     1      0        1    2    2  OK
```

三条要点：

1. **前三个 0 次是三种完全不同的写法，症状一模一样**：自调用 / 方法不在接口里 / `final` 方法。
   每个都配了 1 次对照（S0 / S3b），否则分不清「切点没命中」和「代理压根没生效」。
2. **S4 是「有事务也白搭」**：`begin=1` 明明开了，`commit=1` 也明明提交了。
   源码里那不是「忽略」，是 `else` 分支**明确地提交**（`TransactionAspectSupport:684-689`）。
3. **S3a 是意外发现**：`final` 方法不只「没有事务」，它直接在 CGLIB 的**空壳**上跑 ——
   代理是 Objenesis 造的，构造器没执行、字段也没从真身拷贝，读 `this.ds` 直接
   `IllegalArgumentException: No DataSource specified`。同理 `this.seq` 也是 null（第一版就崩在这）。
   所以 `PayServiceImpl` 里凡是给 final 方法用的成员都必须是 `static`。

### P1 / P2 / P3 传播（`Propagation`）

外层一律 `@Transactional` 且在最后失败；内层一行代码不改，只换 `propagation`。

```text
P1 REQUIRED        begin=1 suspend=0          库里剩 [1,2]       内层白干
P2 REQUIRES_NEW    begin=2 suspend=1 resume=1 库里剩 [1,2,**22**] 外层回滚带不走内层
P3 内层炸+外层catch begin=1                   库里剩 [1,2]       抛 UnexpectedRollbackException
```

P2 的时间线是最值钱的一张图（数字取自 `day1-result.txt` 本次快照，每次跑抖 1~2 ms，**看顺序不看绝对值**）：

```text
 +0.16 ms  begin#1      外层开事务
 +1.44 ms  suspend#1    挂起（把连接从线程上解绑、暂存起来）
 +1.60 ms  begin#2      内层另开一个（= 换了一条连接）
 +2.82 ms  commit#1     内层提交
 +3.97 ms  resume#1     外层回来
 +4.48 ms  rollback#1   外层回滚
```

配套的两个硬证据：内层在 REQUIRES_NEW 里 `conn@267814113`、外层是 `conn@1466917878`，
**不是同一条连接**，所以内层 `SELECT COUNT(*)` 只看到 2 行（看不见外层未提交的 id=21）；
而 P1 里两层是 `conn@1341404543` 同一条，内层看到 3 行。
（`identityHashCode` 只在本进程内有意义，别当固定值引用；能钉的是「等 / 不等」。）

P3 是线上最常见的那种「我明明 catch 了」：内层 REQUIRED 失败 → 它没有资格自己回滚
（`processRollback:839-845` 走 participating 分支，只能 `doSetRollbackOnly`），
外层 catch 住继续插一行、正常返回 → 提交那一刻才发现标记还在 →
`UnexpectedRollbackException: Transaction rolled back because it has been marked as rollback-only`
（`AbstractPlatformTransactionManager:867-873`）。**两行数据全没了，包括 catch 之后插的那行。**

## 四、这一周的坑

1. **`getTransaction` / `commit` / `rollback` 都是 `final`**，想给事务管理器装电表只能覆写 protected 的
   `doGetTransaction` / `doBegin` / `doCommit` / `doRollback` / `doSuspend` / `doResume`。
   反过来也说明一件事：**Spring 不想让你在这三个入口上做手脚**。
2. **`TransactionTemplate` 与 `@Transactional` 对受检异常的态度相反** —— 这不是版本差异，是两套 catch。
3. **`final` 方法在 CGLIB 代理下跑在空壳上**，字段全是 null。这条在任何文档里都很难找到，
   是「S3 第一版直接 NPE」逼出来的。
4. **`Db.count()` 必须用新连接**。用 `DataSourceUtils.getConnection()` 读到的是自己事务里那条，
   于是「别人看不见」这个实验会永远通过 —— 实验脚手架比被测对象更容易骗人。
5. **打印出来的 id 要对得上**：`InnerService` 原来用 `seq.incrementAndGet()` 生成 id 却把日志写死成 `id=22`，
   实际是 `201`。快照里存的是 `[1, 2, 22]` 之后才改的 —— 先写再验，必然对不上。

## 五、待办

- [ ] **Day 2：事务隔离**（唯一没勾的知识点）—— H2 里造脏读 / 不可重复读 / 幻读，
      四级别逐个对照，量化「`REPEATABLE_READ` 挡得住不可重复读但挡不住幻读吗」
- [ ] `PROPAGATION_NESTED`（savepoint）与 `REQUIRES_NEW` 的差别，以及 `MANDATORY` / `NEVER` 的报错原文
- [ ] `@Transactional` 打在类上 / 接口上 / 父类方法上的三种读法（`AnnotationTransactionAttributeSource` 的查找顺序）
- [ ] 只读事务 `readOnly=true` 到底省了什么
- [ ] W07 封板：照 W05/W06 的做法把这五天的结论写成断言
