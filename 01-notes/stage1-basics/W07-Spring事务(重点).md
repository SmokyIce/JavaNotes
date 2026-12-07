# W07 · Spring 事务 ⭐ 重点周

> **第一阶段 · 打基础（W01–W12）** ｜ 预计投入 ≈ 7 小时（每天 60 分钟）
> 状态：🟩 已封板（Day 5 完成 12-07）　｜　开始日期：2026-12-01　｜　完成日期：2026-12-07

> 💡 重点链路：调用方 → Spring 代理 → 事务拦截器 → Service。这是非常值得重点投入的一周。

---

## 一、本周知识点

- [x] @Transactional
- [x] 事务传播
- [x] 事务隔离
- [x] rollbackFor
- [x] REQUIRED / REQUIRES_NEW
- [x] NESTED / savepoint
- [x] 代理拦截链路

> Day 1 勾五格；`事务隔离` 在 Day 2 用 H2 造出脏读 / 不可重复读 / 幻读之后才勾（2026-12-02）；
> `NESTED / savepoint` 在 Day 3 用两块电表量出「内层提交 = releaseSavepoint」之后才勾（2026-12-03）。
>
> **第一格 `@Transactional`**：能说清它不是一个「开关」，而是一条**属性记录 + 一个拦截器**。
> 属性由 `AnnotationTransactionAttributeSource` 从方法（找不到再看类）上读出来，
> 拦截器是 `TransactionInterceptor` → `invokeWithinTransaction`。
> 检验方式：把容器摘掉，用 `TransactionTemplate` 手写同样的 begin / commit / rollback —— 行为一致。
>
> **第二格 `事务传播`**：判据只有一个数字 —— **`begin` 的次数**。
> `REQUIRED` 嵌套时 `ask=2` 但 `begin=1`（加入），`REQUIRES_NEW` 是 `begin=2` + `suspend=1`（另开）。
>
> **第三格 `事务隔离`**：级别管的是「你看得见别人多少东西」，不是「数据对不对」。
> 四级别 × 五现象在 H2 上跑出矩阵：脏读只在 RU 发生，不可重复读 / 幻读 / 丢失更新在 RC 都发生、RR 起全挡，
> **写偏斜四个级别全没挡住**。级别调高的代价在写不在读 —— 同一段写会从「悄悄覆盖」变成 `40001` + 回滚。
>
> **第四格 `rollbackFor`**：能当场说出默认只滚 `RuntimeException | Error`（`DefaultTransactionAttribute:186`），
> 而且能指出「不滚」在源码里不是被忽略，是**明确地调了 `commit()`**（`TransactionAspectSupport:684-689`）。
>
> **第五格 `REQUIRED / REQUIRES_NEW`**：本质不是「新开一个事务」这么抽象，
> 而是**换了一条连接**。所以内层看不到外层未提交的数据，外层回滚也带不走内层已提交的数据。
>
> **第六格 `NESTED / savepoint`**：第三种形态，`begin` 还是 1 次、连接还是同一条，
> 区别只是在内层入口处打了一个**保存点**（savepoint，可以理解为「同一笔账里的一个断点」）。
> 内层「提交」= `releaseSavepoint`，内层「回滚」= `rollback(savepoint)`；
> 所以它能做到「内层失败、外层照常提交」，而 `REQUIRED` 做不到，
> `REQUIRES_NEW` 要换连接、多开一个事务才能做到。
>
> **第七格 `代理拦截链路`**：W06 只证到「拦截器进没进」；这一周补上后半段 ——
> 进去了之后滚不滚，由 `rollbackOn(ex)` 一个布尔值决定。两段合起来才是完整的链路。
>
> **第七格的下半段（Day 4 补）**：光有代理还不够，注解得被**读出来**才谈得上拦截。
> 查找顺序是「方法 → 方法的声明类 → 原方法 → 原方法的声明类」四步，
> 但第一/第二步里的「找」会顺着**重写链和接口**往上爬 ——
> 所以注解写在接口方法上、父类方法上都算数，包括子类重写之后；
> 唯一会丢的是「类级注解写在子类、方法继承自父类」。
>
> **Day 5（12-07）封板**：七格逐格对撞，把四天的结论写成 60 条断言（`day5/BoardCheck`），
> 跑一遍 `exit=0` 才算数。这一步不产生新知识，但决定了这一周的东西一个月后还算不算数。

## 二、核心问题（能用自己的话脱稿讲出来，才算学会）

1.
2.
3.

## 三、代码 / 实验

- 代码目录：`02-code/stage1-basics/w07-spring-transaction/`
- 本周动手内容：

```text
Day 1（已完成 12-01）  工具链：从 .gitkeep 建工程；lib/ 沿用 W06 的 8 个 jar
                       + curl 下三个（repo1.maven.org，本机无 Maven）：
                         spring-tx-5.3.39.jar      333,512 B   @Transactional / TransactionInterceptor
                         spring-jdbc-5.3.39.jar    428,714 B   DataSourceTransactionManager / DataSourceUtils
                         h2-2.2.224.jar          2,614,933 B   内存库（没有它只能验「进没进」，验不了「滚不滚」）
                       + TxBasics：A autocommit=true / B autocommit=false / C rollback /
                         D 模板正常提交 / E 模板 RuntimeException / F 模板受检异常 —— 六段
                       + TxShapeRecheck：8 个形态（S0 基线 / S1 自调用 / S2 接口外 /
                         S3 final / S3a final+读字段 / S3b CGLIB 对照 / S4 受检异常 / S5 rollbackFor），
                         每个 case 都是「写一行 → 失败」，看脏数据留没留下
                       + Propagation：P1 REQUIRED / P2 REQUIRES_NEW / P3 内层炸+外层catch
                       + support/{Db, CountingTxManager, Trace}：H2 + 电表 + 毫秒时间线

Day 2（已完成 12-02）  IsolationLevels：A 脏读（RU 读到 999、RC 读不到）/
                       B 不可重复读（RC 1000→555、RR 不变）/ C 幻读（RC 2 行→3 行、RR 不变）/
                       D 丢失更新（RC 覆盖成 1100；RR·SER 抛 40001 留 555）/
                       E 写偏斜（四个级别全过，最终总额 -100）/ F 矩阵（5 现象 × 4 级别）
                       IsolationWiring：A 模板设 RR 并还原 / B 注解 SER 落到连接 /
                       C 内层写级别静默无效 / D 打开校验才抛 / E 默认级别不设也不还原
                       + support/Iso：按级别开连接 + 几个读数 + 按显示宽度对齐的 pad()

Day 3（已完成 12-03）  NestedTx：S0 前置（开关默认值）/ S1 NESTED 内层炸 + 外层提交 /
                       S2 NESTED 内层好 + 外层炸 / S3 同场景换 REQUIRES_NEW /
                       S4 同场景换 REQUIRED / S5 没有外层时用 NESTED /
                       S6 MANDATORY、NEVER、NOT_SUPPORTED 三种表现 / S7 关掉开关的报错原文
                       + NestOuter / NestInner：四种组合，内层只换 propagation
                       + support/SavepointMeter：包一层 DataSource，数 JDBC 上的
                         setSavepoint / releaseSavepoint / rollback(Savepoint)

Day 4（已完成 12-04）  AttributeLookup：不碰容器也不碰库，只喂 (Method, targetClass) 给属性源 ——
                       A 方法 / B 类 / C 方法盖类 / D1 接口方法 / D2 实现方法 / E 接口压类级 /
                       F 接口 vs 实现方法 / G 继承 / H1 重写 / H2 重写调 super /
                       I 类级写在子类 / I2 类级写在父类 / J1~J3 三种非 public /
                       K/L 换 AnnotationTransactionAttributeSource(false) 再查一遍，共 17 行
                       ProxyLookup：放进真容器，JDK 与 CGLIB 各一个配置 ——
                       P1 接口注解+JDK / P2 同实现类+CGLIB / P3 父类注解+子类重写 /
                       P4 类级写在子类+方法继承 / P5 子类调 super / P6 类级只读 vs 接口方法 /
                       P7 只读事务里写一行
                       + LookupCases：所有靶子做成嵌套类，一个文件看全
                       + support/Attr：属性压成一行 + 按显示宽度补空格的 pad()
                       + support/RoMeter：包 DataSource，记账 setReadOnly / setAutoCommit 的调用序列
```

**实测快照**：`day1-result.txt`（185 行，3 个入口全 exit=0，8/8 形态符合预期）
　　　　　　`day2-result.txt`（111 行，2 个入口全 exit=0，矩阵 20 格全部由探针填出）
　　　　　　`day3-result.txt`（177 行，8 个 case + 汇总表，两块电表写同一条时间线）
**源码对照**：`day1-spring-source.txt`（11 段）、`day2-spring-source.txt`（8 段）、
　　　　　　`day3-spring-source.txt`（8 段，保存点从打上到释放的整条链，行号全部与输出对撞）、
　　　　　　`day4-spring-source.txt`（6 段，查找四步 / find 语义 / publicMethodsOnly / readOnly 落点）
**Day 4 快照**：`day4-result.txt`（233 行，两个入口：17 行属性表 + 7 段运行时）

### Day 1 · 2026-12-01（周二）· 「事务到底由谁开，什么时候滚」

| 时间 | 做什么 | 产出 |
| -: | :--- | :--- |
| 10 分钟 | 补依赖：`spring-tx` / `spring-jdbc` / H2，先确认拿得到 `DataSource` | `lib/` 11 个 jar |
| 15 分钟 | 最小闭环：裸 JDBC 三段 + `TransactionTemplate` 三段 | `day1/TxBasics.java` |
| 20 分钟 | 8 个形态复核（真拦截器），每个都带 1 次对照 | `day1/TxShapeRecheck.java` |
| 10 分钟 | `REQUIRED` vs `REQUIRES_NEW` 的挂起与提交顺序 | `day1/Propagation.java` |
| 5 分钟 | 快照 + 笔记 + `today.md` 覆盖 | 三份文件 |

#### 1. 先给结论：整个事务就四行

`TransactionAspectSupport.invokeWithinTransaction` 里，所有的戏都在一个 `try` 里（`:382-408`）：

```java
TransactionInfo txInfo = createTransactionIfNecessary(ptm, txAttr, joinpointIdentification); // 382
try {
    retVal = invocation.proceedWithInvocation();          // 388  调真身
} catch (Throwable ex) {
    completeTransactionAfterThrowing(txInfo, ex);         // 392  异常时决定滚不滚
    throw ex;
}
commitTransactionAfterReturning(txInfo);                  // 407  正常返回时提交
```

于是「事务」这件事可以拆成三个互不相干的问题，**任何一个答错都会出现「加了注解却没事务、或者有事务却没滚」**：

| 问题 | 谁回答 | 答错的症状 |
| :--- | :--- | :--- |
| ① 拦截器进来了吗 | 代理（W06 那一层） | 一条 SQL 都没滚，脏数据留下 |
| ② 进来之后开事务了吗 | `createTransactionIfNecessary` → `getTransaction` | `begin=0` |
| ③ 出异常了滚不滚 | `rollbackOn(ex)` 一个布尔值 | `begin=1` 但 `commit=1` |

W06 只做了 ①，今天把 ②③ 补齐。**顺序不能反** —— W06 封板时那句「先确认拦截器进了，再谈事务语义」
就是这个意思，反了会白花两小时。

#### 2. 先把容器摘掉：事务跟注解没关系

`TxBasics` 完全不引 `@Transactional`，只用裸 JDBC 和 `TransactionTemplate`：

| 段 | 做什么 | 实测（`asking / begin / commit / rollback`） |
| :- | :--- | :--- |
| A | `autocommit=true` 插一行，不提交 | 旁观者立刻看到 **3** 行 |
| B | `autocommit=false`，commit 前 | 同连接 **3** 行 / 旁观者 **2** 行；commit 后旁观者 3 |
| C | `rollback()` | 同连接 3 → **2**，旁观者始终 **2** |
| D | 模板正常返回 | `1 / 1 / 1 / 0`，行数 2 → 3 |
| E | 模板抛 `RuntimeException` | `1 / 1 / 0 / 1`，行数 2 → 2 |
| F | 模板抛**受检**异常 | **`1 / 1 / 0 / 1`**，行数 2 → 2 |

三条结论：

1. **A 段最该记住的不是「autocommit 会自己提交」，而是「它没有边界」** ——
   第二条语句失败时，第一条已经落地了。裸 JDBC 的危险不是漏提交。
2. **B 段的「自己看得见、别人看不见」就是隔离性的最小可观察形态**。
   注意：旁观者必须**新开一条连接**（`Db.count()` 用的是 `ds.getConnection()`），
   用 `DataSourceUtils.getConnection()` 会拿到自己事务里那条，实验永远通过 —— **脚手架比被测对象更容易骗人**。
3. **C 段的 rollback 不是「删掉」，是「当作没写过」**：连自增 id 都可能被回收。

#### 3. 反直觉之一：同一个受检异常，模板滚、注解不滚

F 段抛的是一个 `IOException`，模板照样回滚了。原因是 `TransactionTemplate` 有两个 `catch`：

```java
catch (RuntimeException | Error ex) {            // :142
    rollbackOnException(status, ex);
    throw ex;
}
catch (Throwable ex) {                            // :147  ← 受检异常走这里
    rollbackOnException(status, ex);
    throw new UndeclaredThrowableException(ex, "TransactionCallback threw undeclared checked exception");
}
```

实测抛出的正是 `java.lang.reflect.UndeclaredThrowableException`，`cause` 是那个 `IOException`。

而 `@Transactional` 走的是另一条路（`TransactionAspectSupport:664-689`）：

```java
if (txInfo.transactionAttribute != null && txInfo.transactionAttribute.rollbackOn(ex)) {   // :670
    txInfo.getTransactionManager().rollback(...);                                          // 滚
}
else {
    // We don't roll back on this exception.
    txInfo.getTransactionManager().commit(txInfo.getTransactionStatus());                   // :688 提交
}
```

`rollbackOn` 的默认实现只有一行（`DefaultTransactionAttribute:186`）：

```java
return (ex instanceof RuntimeException || ex instanceof Error);
```

**所以「受检异常不回滚」不是「Spring 忘了」，是 `else` 分支明确地 `commit()` 了。**
这句话在面试里比背「默认只滚运行时异常」值钱得多 —— 它同时解释了为什么 `catch` 住受检异常之后
数据还在库里，以及为什么 `rollbackFor = Exception.class` 是**必须显式写**的，不是保险。

#### 4. 把容器请回来：8 个形态，每个都配一份对照

`TxShapeRecheck` 用真的 `TransactionInterceptor` + `@EnableTransactionManagement` 跑两套容器
（默认 JDK 代理 / `proxyTargetClass=true` 的 CGLIB）。所有 case 统一成「**写一行 → 失败**」——
因为事务失效的症状不是「数据没进去」，而是**失败之后脏数据留下了**。

```text
形态                                  进入tx   ask begin commit rollback  行数 期望  结论
S0 外部调用 payThenFail               true       1     1      0        1    2    2  OK   对照
S1 自调用 this.payThenFail            false      0     0      0        0    3    3  OK   脏数据
S2 方法不在接口里 refundThenFail      false      0     0      0        0    3    3  OK   脏数据
S4 受检异常 + 默认 @Transactional     true       1     1      1        0    3    3  OK   脏数据
S5 受检异常 + rollbackFor=Exception   true       1     1      0        1    2    2  OK
S3 final 方法 auditThenFail           false      0     0      0        0    3    3  OK   脏数据
S3a final + 读注入字段                false      0     0      0        0    2    2  OK
S3b CGLIB 对照 payThenFail            true       1     1      0        1    2    2  OK   对照
```

三条结论：

1. **S1 / S2 / S3 三个 `0` 次是三种完全不同的写法，症状一模一样**：自调用 / 方法不在接口里 / `final` 方法。
   拆开看才知道它们各自死在哪一步 —— 但它们**连 `ask` 都是 0**，说明拦住它们的是「代理这一层」，不是事务层。
2. **S4 是「有事务也白搭」**：`begin=1` 明明开了，`commit=1` 也明明提交了。
   这条最值得警惕，因为它和「事务没开」长得不一样 —— `isActualTransactionActive()` 是 `true`，
   你会以为一切正常。
3. **0 次必须配 1 次对照**（S0 / S3b）。没有对照的 `0` 分不清两件事：
   切点没命中，还是代理压根没生效。后者是第四种故障。

#### 5. 意外发现：`final` 方法跑在 CGLIB 的「空壳」上

S3 第一版直接崩了，两次，都很说明问题：

```text
第一版  NullPointerException: Cannot invoke "AtomicInteger.incrementAndGet()" because "this.seq" is null
第二版  IllegalArgumentException: No DataSource specified      ← 连 this.ds 也是 null
```

原因：CGLIB 代理是目标类的**子类实例**，而它是 `Objenesis` 造出来的 ——
**构造器没执行，字段也没从真身拷贝**（W06 Day 2 量到「Spring CGLIB Bean 构造器只跑 1 次」，
今天看到了它的另一面）。`final` 方法不被拦截，所以它的字节码**直接在代理壳上执行**，
读到的全是默认值。

所以 `PayServiceImpl` 里凡是给 `final` 方法用的成员都必须 `static`，否则连「0 次事务」都测不出来 ——
先炸在 `NullPointerException` 上。这也解释了为什么把 `final` 方法放在被代理的 Bean 上，
在真实项目里不只是「事务不生效」，还可能**当场崩**。

#### 6. 传播：`begin` 的次数是唯一判据

`Propagation` 里外层一律 `@Transactional` 且在最后失败，内层一行代码不改，只换 `propagation`：

```text
P1 REQUIRED        ask=2 begin=1 suspend=0               库里剩 [1, 2]          内层白干
P2 REQUIRES_NEW    ask=2 begin=2 suspend=1 resume=1      库里剩 [1, 2, 22]      外层带不走
P3 内层炸+外层catch ask=2 begin=1                         库里剩 [1, 2]          抛 UnexpectedRollbackException
```

P2 的时间线（本次快照，抖 1~2 ms，**看顺序不看绝对值**）：

```text
 +0.16 ms  begin#1      外层开事务
 +1.44 ms  suspend#1    挂起（把连接从线程上解绑、暂存）
 +1.60 ms  begin#2      内层另开一个
 +2.82 ms  commit#1     内层提交
 +3.97 ms  resume#1     外层回来
 +4.48 ms  rollback#1   外层回滚
```

两个硬证据，缺一不可：

- **连接不同**：内层 `conn@267814113`、外层 `conn@1466917878`；而 P1 里两层是同一个 `conn@1341404543`。
- **行数不同**：内层在 `REQUIRES_NEW` 里 `SELECT COUNT(*)` 只看到 **2** 行（看不见外层未提交的 id=21），
  在 `REQUIRED` 里看到 **3** 行。

所以「REQUIRES_NEW 是新开一个事务」这句话的物理版本是：**它换了一条连接**。
换连接 = 看不到对方的未提交数据 = 对方回滚也带不走我。

P3 是线上最常见的那种「我明明 catch 了」：

```text
inner 进入 REQUIRED（本次必炸）  → 抛 IllegalStateException
outer catch 住 → 又插一行 → 正常返回（不抛任何异常）
调用方收到 = UnexpectedRollbackException: Transaction rolled back because it has been marked as rollback-only
库里 = [1, 2]   ← 两行全没了，包括 catch 之后插的那行
```

机制在源码里是两处：内层失败时它**没有资格自己回滚**（它是参与型），
只能给共享事务打标记（`AbstractPlatformTransactionManager:839-845` 的 `doSetRollbackOnly`）；
外层提交那一刻才发现标记还在，于是抛 `UnexpectedRollbackException`（`:867-873`）。
**`catch` 只能拦住异常，拦不住标记。**

#### 7. 线上怎么按顺序查

```text
① 事务真的开了吗        isActualTransactionActive() / 有没有 begin      → 没有：去看代理（自调用/接口/final）
② 开了但没滚            rollbackOn(ex) 认不认这个异常                  → 不认：加 rollbackFor
③ 滚了但报 UnexpectedRollbackException   → 内层某个 REQUIRED 已经标了 rollback-only，外层 catch 是假的
④ 两个都可能：数据是对的，但两边不一致   → 看 REQUIRES_NEW 的连接是不是真的换了
```

### Day 2 · 2026-12-02（周三）· 「两个事务同时跑，彼此能看见多少」

| 时间 | 做什么 | 产出 |
| -: | :--- | :--- |
| 10 分钟 | 复述 Day 1：`begin` 判传播 / `rollbackOn` 判滚不滚 / 空壳 `final` | 口头过 |
| 15 分钟 | 脏读：`READ_UNCOMMITTED` 与 `READ_COMMITTED` 各造一次 | `day2/IsolationLevels` A |
| 15 分钟 | 不可重复读 + 幻读：同一个事务里读两次，中间让另一条连接改 / 插 | 同上 B / C |
| 10 分钟 | 四个级别跑矩阵，顺带量「写冲突」和「写偏斜」 | 同上 D / E / F |
| 5 分钟 | `@Transactional(isolation)` 到底落到哪一层 | `day2/IsolationWiring` |
| 5 分钟 | 快照 + 笔记 + `today.md` 覆盖 | 三份文件 |

快照：`day2-result.txt`（111 行，2 个入口全 exit=0）
源码：`day2-spring-source.txt`（8 段，行号取自 sources jar 原文）

#### 1. 先给结论：级别管的是「你能看见多少别人的事」

四个级别不是四档「安全程度」，而是四组取舍。矩阵如下（**这张表是跑出来的，不是查文档抄的**）：

```text
现象          RU      RC      RR      SER
脏读          发生    挡住    挡住    挡住
不可重复读    发生    发生    挡住    挡住
幻读          发生    发生    挡住    挡住
丢失更新      发生    发生    挡住    挡住
写偏斜        发生    发生    发生    发生
```

读法：越往右，能看见的东西越少；最下面一行是**四个级别都挡不住**的东西 —— 这条最值得记。

#### 2. 脏读：H2 真的允许读未提交，没有偷偷降级

很多数据库把 `READ_UNCOMMITTED` 降级成 `READ_COMMITTED`（因为 MVCC 实现不了），
那样「造不出脏读」不是代码写错，是库不支持。H2 2.2.224 上先验一件事：

```text
新连接默认级别   = 2 READ_COMMITTED
设成 RU 后读回   = 1        ← 没有降级，所以下面真能造出来
```

然后两条连接：

```text
RU  c1 改 999 未提交，c2 读到 999；c1 回滚后 c2 再读 = 1000   ← 脏读
RC  c1 改 999 未提交，c2 读到 1000；c1 回滚后 c2 再读 = 1000   ← 读不到，安全
```

要点在第二半句：**c1 回滚之后，c2 手里那个 999 自己变回了 1000**。
脏读最坑的不是「读错一次」，是「同一个值用着用着变了」，业务里表现为莫名其妙的对账差异。

#### 3. 不可重复读与幻读：H2 的 RR 是快照，连幻读一起挡

同一事务里读两次，中间让另一条连接改一行 / 插一行：

```text
不可重复读  RC  1000 → 555    RR  1000 → 1000
幻读        RC  2 行 → 3 行   RR  2 行 → 2 行
```

教科书里那句「RR 挡不住幻读」说的是 MySQL 用行锁实现的那一套；
H2 的 RR 是快照隔离（MVCC），第一次读就把整份快照定住，后面再读还是那份，幻读自然也就没了。

> 所以这两件事要分开记：**级别名字一样，实现机制可以完全不同**。
> 面试里说「RR 挡不挡幻读」，先问一句「哪个库」。

#### 4. 高一级别的代价：写冲突从「悄悄覆盖」变成「当场报错」

场景很常见：c1 先读 1000，c2 改成 555 并提交，c1 用「1000 + 100」写回去。

```text
RC   c1 写 1100：成功；库里最终 = 1100   ← 555 被覆盖，这就是丢失更新
RR   c1 写 1100：失败 40001 Deadlock detected...；库里最终 = 555   ← 冲突被挡
SER  同上
```

两个点值得记：

1. **它当场就返回**，不是等锁超时。H2 在 MVCC 里发现「这一行已经被别的事务改过并提交」，
   直接抛 `40001`，并把当前事务标记成已回滚。
2. **挡住的代价是「你的写必须能重试」**。业务代码里没有重试，级别调高只是把「偶发数据错」
   换成了「偶发 500」。这也是生产上多数系统仍然用 RC 的原因：**贵在重试，不贵在隔离**。

#### 5. 写偏斜：连 `SERIALIZABLE` 都挡不住

规则设成「账户总余额不许小于 0」，两行各 100（总额 200）。两个事务各自读到 200，
各自判断「扣 150 还剩 50，合法」，各扣一行：

```text
RU   最终总额 -100   约束被破坏，没人报错
RC   最终总额 -100
RR   最终总额 -100
SER  最终总额 -100
```

原因：它们写的是**不同的行**，写写冲突检测不到。H2 2.2.224 的 `SERIALIZABLE`
从行为上看是「快照 + 写写冲突检测」，没有做谓词级或全序的校验。

所以写偏斜只能靠另外三样东西挡：`SELECT ... FOR UPDATE` 锁住判断依据、
应用层加锁、或者把「判断依据」收敛到一行上（比如给账户组加一行汇总，先更新它再动明细）。
**「把隔离级别调到最高就万事大吉」是错的。**

#### 6. 注解上的 `isolation` 到底落到哪一层

`IsolationLevels` 用的是裸连接，工程里没人这么写。真实的写法是在注解上写一个枚举 ——
那这一行走没走到 JDBC？五段实验，两个数值口径（1=RU 2=RC 4=RR 8=SER）：

```text
A 模板写 RR      事务前 2 → 事务内连接 4、线程变量 4 → 事务后 2        落到了，还还原了
B 注解写 SER     事务内连接 8、线程变量 8 → 事务后 2                  走同一条路
C 内层写 SER     外层默认 2、内层还是 2，不报错                       静默无效
D 打开校验开关    内层抛 IllegalTransactionStateException             才有人抱怨
E 连接残留 RU    事务内还是 1、事务后还是 1                           默认 = 不下指令
```

四行源码把这几件事串起来（行号见 `day2-spring-source.txt`）：

| 现象 | 源码位置 | 读法 |
| :--- | :--- | :--- |
| 级别被设到连接上 | `DataSourceUtils:208` 那个 `if` / `:216` `setTransactionIsolation` | 只有**显式写了**级别才进这个 if |
| 事务后还原 | `DataSourceUtils:246` | 还原的是「事务前那条连接上的值」，不是「数据库默认值」 |
| 注解也走这里 | `DataSourceTransactionManager:279`（`doBegin` 里的调用点） | 注解和模板最后都落到同一个 `doBegin` |
| 参与型不开事务 | `AbstractPlatformTransactionManager:493` 第三个参数 `false` | 所以内层根本走不到 `doBegin`，改级别没人理 |
| 校验是开关 | `AbstractPlatformTransactionManager:473-484` | 默认 `false`，打开才抛；`(unknown)` 是线程变量为 null 时的分支 |
| 线程变量何时写 | `AbstractPlatformTransactionManager:530-534` | 只在「新建同步」时写；参与型整段跳过 |

第 C 段那句 `(unknown)` 一开始以为是笔误，翻到 `:480-482` 才明白：
外层用的是**默认级别**，`prepareSynchronization`（`:532-534`）写进线程变量的是 `null`，
于是拼异常信息时走了 null 分支。**它恰好说明了「默认级别」在 Spring 内部等于「没有值」。**

#### 7. 线上怎么用（结论口径）

1. **默认 RC 就够**：绝大多数业务要的是「不读到别人没提交的东西」，RC 已经给了。
2. **要「同一份快照」才提级别**：比如一个事务里要读多张表做汇总，中间不能被别人插队，
   这时 RR 有意义，但要接受写冲突变成 40001。
3. **`SERIALIZABLE` 不是银弹**：写偏斜照样过，真正要防的是「读到的判断依据被别人改了」，
   那要用 `SELECT ... FOR UPDATE`。
4. **内层写 `isolation` 是摆设**：级别由最外层决定；要改就得让最外层改。
5. **别在业务代码里手改连接级别**：默认属性既不设也不还原，改脏的那条连接会传给下一个业务。

### Day 3 · 2026-12-03（周四）· 「嵌套事务：在同一笔账里打个断点」

| 时间 | 做什么 | 产出 |
| -: | :--- | :--- |
| 10 分钟 | 复述 Day 2：级别管「看得见多少」/ 高一级别的代价在写 / 内层写级别是摆设 | 口头过 |
| 15 分钟 | `NESTED` 初体验：`begin` 几次、连接换没换、保存点打了几个 | `day3/NestedTx` S0~S2 |
| 15 分钟 | 三组对照：内层滚外层继续 / 外层滚内层白干 / 换 `REQUIRES_NEW` 同场景 | 同上 S3 / S4 |
| 10 分钟 | `MANDATORY` / `NEVER` / `NOT_SUPPORTED` 的真实表现 + 关掉开关的报错原文 | 同上 S6 / S7 |
| 5 分钟 | 快照 + 笔记 + `today.md` 覆盖 | 三份文件 |

#### 1. 先给结论：`NESTED` 是「同一个事务，加一个断点」

三种传播摆在一起，差别其实只有三件事：

|  | `REQUIRED` | `REQUIRES_NEW` | `NESTED` |
| :--- | :--- | :--- | :--- |
| `begin` 次数 | 1（加入外层） | 2（另开一个） | 1（一个都不多开） |
| 连接 | 同一条 | **换一条** | 同一条 |
| 内层失败时 | 整体一起死 | 只死自己 | **只丢自己那几行，外层照常提交** |
| 外层失败时 | 内层白干 | 带不走内层 | 内层白干 |

用一句大白话记住：`REQUIRES_NEW` 是「另开一个账户」，`NESTED` 是「在同一本账上做个记号」。
记号（保存点）之前的账不会被它抹掉，之后的可以。

#### 2. 保存点长什么样：进入方法体之前就打好了

S1（内层炸、外层 catch 住继续）的时间线，只留关键几行：

```text
 +44.3 ms  [jdbc] setSavepoint     conn#1 (SAVEPOINT_1)   <- 进方法体之前就打了
 +52.6 ms  inner NESTED 进入       conn#1 看得到 3 行      <- 看得见外层未提交的 11
 +53.3 ms  [jdbc] rollback(sp)     conn#1                 <- 内层「回滚」只回到断点
 +53.8 ms  [jdbc] releaseSavepoint conn#1                 <- 回滚顺手释放断点
 +54.2 ms  outer catch 住内层异常，继续插 id=12
 +55.0 ms  [jdbc] commit           conn#1                 <- 整个过程只有这一次 commit
```

三个细节值得记：

1. **名字是 `SAVEPOINT_1`**：`ConnectionHolder:186-187` 用「固定前缀 + 自增计数器」生成，
   同一条连接上第二个 `NESTED` 就是 `SAVEPOINT_2`。名字只是给驱动记账用的，
   Spring 手里另外握着那个 `Savepoint` 对象，回滚时把对象直接传给驱动。
2. **打点在方法体之前**：事务拦截器先 `getTransaction`（这一步里打保存点），再 `proceed` 进业务代码。
   所以内层方法第一行日志一定晚于 `setSavepoint`。
3. **保存点是 JDBC 3.0 的接口**（`Connection.setSavepoint`），H2 / MySQL / PostgreSQL 都支持；
   驱动不支持时会在 `JdbcTransactionObjectSupport:153` 抛
   `Cannot create a nested transaction because savepoints are not supported by your JDBC driver`。

#### 3. 内层的「提交」和「回滚」都不是真的提交回滚

这是今天最值钱的一段源码：

```text
processCommit:732      if (status.hasSavepoint())  ->  releaseHeldSavepoint()   // 不调 doCommit
processRollback:826    if (status.hasSavepoint())  ->  rollbackToHeldSavepoint() // 不调 doRollback
```

所以电表上看到的永远是 `begin=1 commit=1 rollback=0`（S1）—— 内层失败一次 `doRollback` 都没发生。
真正的 `commit` 只有外层那一次。

而「外层为什么还能提交」还有半句原因藏在 `processRollback` 的分支结构里：
**命中保存点分支之后直接 `return`，走不到 `:845` 的 `doSetRollbackOnly`**。
也就是说内层失败**没有**往共享事务上挂 rollback-only 标记 —— 外层提交时才不会被 `UnexpectedRollbackException` 拦住。

对照 S4（同场景换 `REQUIRED`）：内层是参与型，没有保存点，正好掉进 `:845`，标记挂上，
外层 catch 住也没用，提交时照样炸。**两条路的差别就是这几行。**

#### 4. 保存点是断点，不是保护罩

S2 是「内层成功、外层失败」：内层返回时 `releaseSavepoint` 当场出现，断点被撤掉；
外层随后的 `rollback()` 一路滚到底，库里只剩 `[1, 2]`，内层那行白干。

结论要说得直白一点：**`NESTED` 只在「内层失败、外层 catch 住继续走」这一个形态里有用。**
只要外层自己也要滚，保存点有没有都一样。

#### 5. 和 `REQUIRES_NEW` 摆在一起：结果一样，代价不同

|  | S1 `NESTED` | S3 `REQUIRES_NEW` |
| :--- | :--- | :--- |
| 库里剩的 id | `[1, 2, 11, 12]` | `[1, 2, 11, 12]` |
| `begin` | 1 | **2** |
| `suspend` | 0 | **1** |
| 连接 | `conn#1` 一条到底 | `conn#1` + `conn#2` |
| 内层看得见外层未提交行 | 看得见（3 行） | 看不见（2 行） |

**数据结果一模一样，代价完全不同。** 选型就落在一句话上：
内层需不需要看见外层的未提交数据、需不需要独立提交。
需要独立提交（比如发消息、写审计留痕，绝不能跟着外层回滚）就 `REQUIRES_NEW`；
只是「子步骤失败不影响主流程」就 `NESTED`，省一条连接、也省一次挂起恢复。

#### 6. 三种「要求型」传播：两个会拒绝，一个默默放行

```text
S6a MANDATORY 无外层   IllegalTransactionStateException: No existing transaction found for
                       transaction marked with propagation 'mandatory'            （:363）
S6b NEVER 有外层       IllegalTransactionStateException: Existing transaction found for
                       transaction marked with propagation 'never'                （:414）
S6c NOT_SUPPORTED      不报错，挂起外层，用一条 autocommit 的连接跑                    （:417）
```

两个要点：

1. **`MANDATORY` / `NEVER` 都是「进方法体之前就拒绝」**。S6a 里 `ask=1 begin=0`，一句 SQL 都没执行；
   S6b 里外层完全不受影响，自己那行 11 正常提交 —— 它只拒绝内层这次调用，不动别人的事务。
2. **`NOT_SUPPORTED` 才是真正危险的那个**：它不报错，只是把外层挂起，然后用一条 `autocommit=true`
   的连接干活。S6c 里内层插的 46 当场落地（`commit` 计数是 **0**，因为 autocommit 下每条语句自己就是一个事务），
   外层随后回滚只带走自己的 11，库里剩 `[1, 2, 46]`。
   **「明确拒绝」还能在日志里看到，「默默放行」只能靠对账发现。**

#### 7. 一个被推翻的假设：`nestedTransactionAllowed` 默认是**开**的

计划里写着「默认 false，直接写 `NESTED` 大概率先拿到 `NestedTransactionNotSupportedException`」。
实测第一行就打了脸：`isNestedTransactionAllowed() = true`。原因在两层：

```text
AbstractPlatformTransactionManager:120   private boolean nestedTransactionAllowed = false;   // 抽象基类确实关着
DataSourceTransactionManager:136         setNestedTransactionAllowed(true);                  // 构造器里打开了
```

要把报错原文收下来（S7），得自己 `setNestedTransactionAllowed(false)`：

```text
NestedTransactionNotSupportedException: Transaction manager does not allow nested transactions
by default - specify 'nestedTransactionAllowed' property with value 'true'
```

异常抛在进入内层方法之前，外层那行 11 一起回滚，JDBC 层一个保存点都没打（`setSavepoint=0`）。

> 教训：查「某个开关的默认值」时，先确认手上有的是**哪个类**。只看父类的字段会得出相反结论 ——
> 这也是为什么每次都要先打印一行实测值，而不是照着计划里的假设写实验。

#### 8. 线上怎么用（结论口径）

1. **子步骤允许失败、主流程要保住** → `NESTED`。比如下单流程里「送积分」失败不该让订单回滚。
2. **子步骤必须自己落地**（审计、消息、独立流水）→ `REQUIRES_NEW`。它和外层生死无关。
3. **外层注定要滚，内层想留痕** → 只有 `REQUIRES_NEW` 能做到，`NESTED` 一定白干。
4. **不要用 `NOT_SUPPORTED` 去「临时绕开事务」**：它不报错，写进去的东西再也回不来。

### Day 4 · 2026-12-04（周五）· 「注解写在哪一层才算数」

| 时间 | 做什么 | 产出 |
| -: | :--- | :--- |
| 10 分钟 | 复述 Day 3：`NESTED` 三个动作 + 为什么不挂 rollback-only | 口头过 |
| 15 分钟 | 不碰容器，只喂 (Method, targetClass) 给属性源，把 17 种摆法查一遍 | `day4/AttributeLookup` |
| 15 分钟 | 放进真容器：JDK / CGLIB 两种代理各跑一遍 | `day4/ProxyLookup` |
| 10 分钟 | 只读事务到底管不管写（顺手装第三块电表） | 同上 P7 |
| 5 分钟 | 快照 + 笔记 + `today.md` 覆盖 | 三份文件 |

#### 1. 先给结论：四步查找

注解不是「一贴在方法上就生效」，它要先被**读出来**变成一份属性记录
（传播行为、只读、隔离级别、超时、回滚规则），才有后面的事务拦截器。
读这件事只在一个方法里发生：`AbstractFallbackTransactionAttributeSource.computeTransactionAttribute`（`:165-201`）。

```text
第 0 步  allowPublicMethodsOnly() && !Modifier.isPublic(...)  ->  直接返回 null
第 1 步  specificMethod = AopUtils.getMostSpecificMethod(method, targetClass)
第 2 步  找 specificMethod 上的注解            ->  命中就返回
第 3 步  找 specificMethod 的声明类上的注解    ->  命中就返回
第 4 步  仅当 specificMethod != method：再找原方法、原方法的声明类
```

一句话记住：**先看方法、再看方法所在的类；方法优先，类兜底。**

两份属性撞在一起时谁赢，实测是这样的：

| 摆法 | 读出来的 | 谁赢 |
| :--- | :--- | :--- |
| 类上写只读、方法上写默认（C 段） | `REQUIRED / ro=false` | 方法赢，类上的只读被盖掉 |
| 接口方法写默认、实现类类级写只读（E 段） | `REQUIRED / ro=false` | **接口方法**赢，实现类的类级没机会 |

#### 2. 「找方法」不是「看这个方法」，是「往上爬」

这是今天最大的意外。我一开始按「第 2 步只看传进来的这个方法」写预期，
17 行里当场 NG 了 5 行 —— 因为 `findTransactionAttribute(method)` 用的是 Spring 的 find 语义：

```text
AnnotationsScanner:238-252   processMethod 的 TYPE_HIERARCHY 分支
        -> processMethodHierarchy(..., includeInterfaces = true)
AnnotationsScanner:305-327   先把当前方法查一遍，再顺着实现的接口、再顺着父类，逐层找
```

所以只要「重写链」或「接口」上有注解，就一定能找到。落到实际就是两句话，都跟流传的说法相反：

1. **注解写在接口方法上，一样生效。** JDK 代理和 CGLIB 代理都能读到 ——
   P1（JDK）和 P2（CGLIB）对同一个实现类，`begin` 都是 1。
   那句「`@Transactional` 必须写在实现类上」，在 Spring 5.3 上不成立。
   （建议仍然写实现类，但理由是**可读性**和「换实现时不容易漏」，不是「不生效」。）
2. **子类重写父类方法后，父类方法上的注解没失效。** 实测 P3：`begin=1`。
   顺带一个观察：第 4 步那个「回退到原方法」的兜底**几乎用不上**。
   JDK 代理传进来的是接口方法（`specificMethod != method`），看着像要靠第 4 步，
   其实第 2 步的 find 已经顺着接口找到了（D1 实测）。四步里真正干活的是前两步。

#### 3. 唯一会丢的组合：类级注解写在子类，方法却继承自父类

第 3 步问的是 `specificMethod.getDeclaringClass()` —— **这个方法声明在哪个类**，不是「Bean 是哪个类」。
所以有这么一种写法会彻底失效：

```text
@Transactional
class Child extends PlainBase { }        // 类级注解写在子类
class PlainBase { public void pay(){} }  // 方法声明在父类，父类一个注解都没有

查 (PlainBase#pay, Child.class)  ->  null       （I 段）
```

对照 I2 段：类级注解写在**父类**、方法也在父类里 → `REQUIRED`。
差别只在于「注解所在的那个类」是不是「方法声明的那个类」。

这条在业务里很容易踩：父类里放公共方法、子类上加个 `@Transactional` 想统一管起来 —— 白写。

#### 4. 非 public 一票否决，而且这个开关没有 setter

`publicMethodsOnly` 默认是 `true`（`AnnotationTransactionAttributeSource:79-80`），
所以 protected / 包级私有 / private 三种方法上的注解，查出来全是 `null`（J1~J3）。
换成 `new AnnotationTransactionAttributeSource(false)` 之后能查出来了（K / L），
但要注意两件事：

1. **5.3 这个类没有 `setPublicMethodsOnly`**（grep 全类 0 命中），只能走构造器。
   而注解驱动下那个属性源是 `ProxyTransactionManagementConfiguration` 自己 new 的，
   想改就得自己声明 `TransactionInterceptor` + `TransactionAttributeSource`，业务里没人这么干。
   **所以实际上「protected 方法上的 `@Transactional`」就是废的。**
2. **查得出来 ≠ 拦得到**：private 方法 CGLIB 也拦不到（W06 Day 2 实测），
   属性源给了你一份属性，代理那边照样不会调你。

#### 5. 运行时：属性读不出来，连代理都不造

P4 是今天最值得记住的一格：类级注解写在子类、方法继承自无注解的父类。
容器里取出来的 Bean **不是代理，是真身**，`begin=0`，库里那行是 autocommit 当场落地的。

也就是说「事务没生效」至少有两种完全不同的样子，在业务日志里长得一模一样：

| 形态 | 代理 | `begin` |
| :--- | :--- | :--- |
| 属性没读出来 | **压根没代理** | 0 |
| 代理有了、但调用没穿过去（自调用 / final） | 有 | 0（`ask=0`） |
| 进去了、异常类型不认 | 有 | 1（然后 commit） |

排查时先看「Bean 是不是代理」，比看日志快得多。

P5 顺手补了 Day 1 的半个结论：父类方法上的注解会让**子类方法**也被代理（`begin=1`），
但方法体里那句 `super.pay()` 是直接调真身、不走代理，**不会再有第二次 `begin`** ——
两行数据落在同一个事务里，一起提交或一起回滚。

#### 6. 只读那条路：指令发了，H2 不认

`@Transactional(readOnly = true)` 之后，方法里读 `conn.isReadOnly()` 得到 `false`。
这有两种可能：Spring 没下发，或者下发了但驱动不认。光看返回值分不出来，
所以给连接再包一层电表 `RoMeter`，把调用序列记下来：

```text
setReadOnly(true) -> setAutoCommit(false) -> setAutoCommit(true) -> setReadOnly(false)
```

第一项说明 **Spring 确实下发了**（`DataSourceUtils:185-190`），最后一项是收尾还原（`:250-254`）。
但方法体里读回来还是 `false`，插一行也照样成功。单独验一条裸连接：
`setReadOnly(true)` 不抛异常、`isReadOnly()` 仍为 false、建表插入照样过 ——
**H2 2.2.224 把 readOnly 当摆设。**

⚠️ 这条结论**不能搬到 MySQL**。MySQL 的只读事务是真会拒绝写的，换库必须重测。
这一周凡是写 `readOnly` 的地方，都只写「H2 上实测无效」。

#### 7. 线上怎么用（结论口径）

1. **注解写实现类**（不是必须，是可读性）；写接口方法上也能生效，但看代码的人得多跳一层。
2. **别指望「在子类类上加 @Transactional 管住父类的公共方法」** —— 这个组合一定失效，
   要么把注解挪到父类，要么在子类里重写一遍方法。
3. **非 public 方法上的注解直接删掉**，它不会被执行，只会误导后来的人。
4. **`readOnly = true` 当优化提示用，不要当权限用**；真要防写，靠数据库账号权限。
5. **排查「事务没生效」，先确认三件事**：Bean 是不是代理 → 方法是不是 public → 异常类型认不认。

### Day 5 · 2026-12-07（周一）· 「封板：把口述结论变成跑得起来的断言」

> 12-04 → 12-07 隔了一个周末，按里程碑制的口径不补课，直接做封板。
> 今天不学新东西，只做一件事：让这条周的四天结论，以后能自己检查还在不在。

#### 1. 封板的判据不是「笔记写完」

前四天每条结论都是靠眼睛看输出得来的（49 / 76 / 50 / 61 / 41 / 170 / 233 行）。
眼睛会累，也会顺着自己的预期走 —— 这一周里已经栽过五次「先写结论后跑」。
今天反过来：**先把期望值写进代码，再让它跑**。任一条对不上就 `exit=1`。

这样做的好处不在今天，在以后：换个 JDK、升个 Spring 小版本、或者一个月后回来改一行实验代码，
哪条结论过期了，它会自己冒出来，不需要重新读一遍笔记。

#### 2. 60 条断言分七段

| 段 | 条数 | 断言什么 | 来自哪天 |
| :--- | --: | :--- | :--- |
| S1 属性查找 | 17 | 注解写在方法 / 类 / 接口 / 父类 / 三种非 public 上，读出来是什么 | Day 4 |
| S2 运行时 | 12 | 读出来之后到底有没有开事务（`begin` + 是不是代理 + 库里有没有那行） | Day 4 |
| S3 失效形态 | 6 | 三个 0 次（自调用 / 接口外 / final）+ 受检异常进了也照样提交 | Day 1 |
| S4 传播 | 4 | 判据只有 `begin` 的次数和 `suspend` | Day 1 |
| S5 嵌套 | 8 | 管理器层什么都没干，动作全在 JDBC 层；关掉开关的报错原文 | Day 3 |
| S6 隔离 | 11 | 四级别 × 五现象 + `isolation` 到底落到哪条连接上 | Day 2 |
| S7 readOnly | 2 | 指令下发了、H2 不认 | Day 4 |

实测 **60 / 60 通过**（`day5/BoardCheck`，`exit=0`，`day5-result.txt` 146 行），连跑三遍结果一致。

#### 3. 断言自己的脚手架也会说谎（今天栽的两个）

**第一个：电表数对了，抄的时候漏了一行。**
`invoke()` 一开始只把 `begin / commit / rollback` 抄进结果对象，忘了 `suspend`。
于是「REQUIRES_NEW 的 `suspend=1`」当场打 FAIL —— 而同一段里 `begin=2`、库里 `[1, 2, 22]` 全是对的。
这时候最容易干的事是回去改结论。先拿原实验对了一遍：`Propagation` 单独跑仍然是 `suspend=1`。
**所以：断言失败，先怀疑断言，再怀疑结论。**

**第二个：`List.contains` 不是「找子串」。**
P6 那条写的是 `p6.trace.contains("conn.readOnly=false")`，`Trace` 每一行前面都带毫秒时间戳，
永远不会和这个字符串完全相等。改成 `stream().anyMatch(l -> l.contains(...))` 才对。
这种错很阴 —— 它长得和「结论不成立」一模一样。

#### 4. 七格知识点逐格对撞

| 知识点 | 断言落在哪 | 一句话结论 |
| :--- | :--- | :--- |
| `@Transactional` | S3 S0 对照 / S2 P1 | 不是开关，是「属性 + 一个拦截器」；摘掉容器用模板手写，行为一致 |
| 事务传播 | S4 P1/P2/P3 | 本质是换不换连接：`begin` 1 次 vs 2 次，`suspend` 有没有 |
| 事务隔离 | S6 前十一行 | 管的是「看得见多少」，不是「对不对」；写偏斜四级全没挡 |
| `rollbackFor` | S3 S4 / S5 | 默认只认 `RuntimeException \| Error`，不滚是 `else` 里主动 `commit()` |
| `REQUIRED` / `REQUIRES_NEW` | S4 P1 vs P2 | 同一个场景，结果可以一样，代价一定不同 |
| `NESTED` / savepoint | S5 前七行 | 保存点是断点不是保护罩；外层一炸，内层 release 了也照样没 |
| 代理拦截链路 | S3 S1/S3/S3a + S2 P4 | 三个 0 次三种写法，症状一样；属性一条没读出来时连代理都不造 |

#### 5. readOnly 那条单独放一行

封板表最后留了一行 `[TODO]`：**readOnly 只对 H2 成立，换 MySQL 必须重跑 S7。**
它是提醒，不是断言。理由很实际：如果写成一条绿油油的「readOnly 防不住写」，
下一个人换了库就会把它当通用结论用 —— 而 MySQL 的只读事务是真会拒绝写的。

#### 6. 收工

工程 23 个 java / 73 个 class（major 61），9 个入口全部 `exit=0`：

```text
TxBasics 49 ｜ TxShapeRecheck 76 ｜ Propagation 50 ｜ IsolationLevels 61 ｜ IsolationWiring 41
NestedTx 170 ｜ AttributeLookup 142 ｜ ProxyLookup 81 ｜ BoardCheck 146
```

M2 的四份笔记里，这是第二份封板的（W05 IOC → **W07 事务**）。下一个是 W08 异步。

---

## 四、踩坑与 Bug 复盘

| 现象 | 原因 | 排查过程 | 解决 | 底层原理 |
| :--- | :--- | :--- | :--- | :--- |
| 三条「无法覆盖…被覆盖的方法为 final」 | `getTransaction` / `commit` / `rollback` 在 `AbstractPlatformTransactionManager` 里是 final | 想给事务管理器装电表，先覆写这三个 | 计数点下移一层，改覆写 protected 的 `doGetTransaction` / `doBegin` / `doCommit` / `doRollback` / `doSuspend` / `doResume` | Spring 不希望在三个对外入口上被做手脚；`doGetTransaction` 每次 `getTransaction` 都会调，正好当「询问次数」 |
| `final` 方法里 `NullPointerException: this.seq is null` | CGLIB 代理是 Objenesis 造的空壳，构造器没跑、字段没拷 | 先在 `auditThenFail` 里用 `seq.incrementAndGet()`，一调就炸 | 给 final 方法用的成员改 `static` | final 方法不被拦截 → 字节码直接在代理壳上执行 → 读的是壳自己的默认值 |
| 改完又 `IllegalArgumentException: No DataSource specified` | 同上，`this.ds` 也是 null | 第二次崩在 `DataSourceUtils.getConnection(null)` | `auditThenFail` 改用静态 `Db.ds()`，另加 `auditReadField` 专门保留这个坑作为证据 | 空壳上没有「注入」这回事 —— 注入发生在真身上 |
| 快照文件里中文全是乱码 | `-Dfile.encoding=UTF-8` 只管默认字符集，`System.out` 重定向时用的是控制台代码页（GBK） | `od -c` 看到 `351 224 231`（UTF-8 的「错」）与 GBK 字节混在一个文件里 | 生成快照时加 `-Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8` | JDK 17 的 `PrintStream` 用的是 `sun.stdout.encoding`，不是 `file.encoding` |
| `UnsupportedClassVersionError: class file version 67.0` | 全量重编那一步没有 `export PATH`，落到默认 JDK 23 编译 | 明明 `run.sh` 里写了 17 | 编译和运行分开的两条命令都要固定 17；用 `javap -v \| grep major` 验证是 61 | 编译产物版本由 `javac` 决定，跟 `run.sh` 里那个 `export` 无关（不同进程） |
| 输出写着 `id=22`，实际是 `201` | `InnerService` 用 `seq.incrementAndGet()` 生成 id，日志里却写死了 `id=22` | 快照里看到 `[1, 2, 201]` | 改成显式 id（22 / 33），再重新生成快照 | 先写文案再跑，必然对不上；日志里的数字要么来自变量，要么别写具体值 |
| 读「事务后那条连接的级别」抛 `The object is already closed`（90007） | `DriverManagerDataSource` 每次给一条新连接，事务结束就关掉，没有「同一条连接」可读 | 探针第一版在 `execute` 之后直接 `raw.getTransactionIsolation()` | 换 `SingleConnectionDataSource(raw, true)` —— 它返回的是「关不掉」的代理，同一物理连接能反复读 | 「还原」这件事只对**连接池里的同一条连接**有意义，一次性连接上根本观察不到 |
| `AnnotationConfigApplicationContext(TxCfg.class, ...)` 之后又 `refresh()` → `IllegalStateException` | 带类参数的构造器已经 refresh 过一次，`GenericApplicationContext` 只允许一次 | 堆栈指向 `refresh()` | 改成无参构造 + `register(TxCfg.class, ServiceCfg.class)` + `refresh()` | 容器刷新是「一次成型」，不是「随时加载」；W05 踩过同一处，这次换了个入口又踩 |
| 快照里冒出 `$$EnhancerBySpringCGLIB$$dc7de0f0` | CGLIB 类名带哈希，每次运行都不同 | 生成快照时看到 | 不再打印类名，改打印 `AopUtils.isCglibProxy(svc)` 的 `true` | 会抖的值不能当证据；要证明「是 CGLIB」用布尔判断，不用类名 |
| 矩阵歪了（中文列对不齐） | `String.format("%-14s")` 按字符数补空格，中文占两个显示位 | 表格右半边整体左移 | 自己写 `Iso.pad()`，按显示宽度补（CJK 算 2） | Day 1 踩过一次，这次直接写成工具方法，不再靠肉眼调格式 |
| 写偏斜第一版「没坏」 | 用 `Db.reset()` 得到两行各 1000，各扣 150 之后总额 1700，离 0 还远 | 四个级别全打「被挡住」 | 加 `Iso.resetTo(100, 100)`，初始值设成「刚好越界」 | 造异常场景，初始值必须贴着边界；离边界太远，缺陷发生了也看不出来 |
| 快照里「`outer catch` 打在 `releaseSavepoint` 之前」 | 两块电表各用各的 `t0`，跨两条时钟比时间没有意义 | 先怀疑自己写的探针，再去核对源码顺序 | 让 `SavepointMeter` 也写 `Trace` 的同一条时间线 | 两个独立的计时起点，差几十微秒就能把顺序颠倒；**要排序就只用一条时钟** |
| 汇总表八行全歪 | 标签里带中文，`%-30s` 按字符数补空格，一个汉字占两个显示位 | 第一版表格右半边整体左移 | 表格里只用 ASCII 标签（`S1 NESTED inner-fail`），中文放正文 | 等宽字体下一个汉字占两格，`String.format` 不知道这件事 |
| 计划里「`nestedTransactionAllowed` 默认 false」被实测推翻 | 默认值在子类里被改过：抽象基类 `false`（:120），`DataSourceTransactionManager` 构造器里 `true`（:136） | 开工先打印 `isNestedTransactionAllowed()`，得到 `true` | 以实测 + 源码行号为准，把「默认关」改成「JDBC 管理器默认开」 | 查默认值要看手上这个类，不是它的父类 |
| S6c 的 `commit` 计数是 0，库里却有 46 | `NOT_SUPPORTED` 用的是 autocommit 连接，每条语句自己就是一个事务，不会有显式 `commit()` 调用 | 一开始以为「没提交怎么会有数据」 | 把「有没有 `commit()`」和「数据有没有落地」分开看 | 判断「写没写进去」只能查库；`commit` 次数只说明「有没有显式提交动作」 |
| 40001 的报错写的是 `Deadlock detected` | H2 把「并发写冲突」也归到这一族错误码里 | 只看到这一句会以为是死锁 | 以错误码 `40001` + 「事务已被回滚」为准，别照着字面翻译 | 报错文案是给人看的，错误码才是给程序看的；两边不一致时信错误码 |
| 17 行属性表里 5 行 NG（D2 / E / H1 / H2 / I） | 把 `findTransactionAttribute(method)` 当成「只看当前方法」 | 每行都带「预期 / 判定」，NG 当场暴露 | 回去读 `AnnotationsScanner:238-252`，才发现 `includeInterfaces=true` | find 语义对方法就是「本方法 + 重写链 + 接口」，不是单点查找 |
| I 段和 P4 第一版都读出 `REQUIRED`，看着像「类级注解生效了」 | 拿来当底座的那个 `Base`，方法上本来就有注解，测的是别的变量 | 对着输出里 `method` 那一列，发现声明类是 `Base` | 另造一个「类上没有、方法上也没有」的 `PlainBase` 当底座 | 造对照组，底座必须真的干净；否则测出来的差异归不到你想验的那个原因上 |
| 按接口取 Bean 报 `NoSuchBeanDefinitionException` | 拿 `IfaceApi`（`pay(int)`）去取实现了 `Api`（`pay()`）的 Bean，两个接口不是同一个 | 打印 `getBeanNamesForType(IfaceApi)` 得到空数组 | 改成按 `Api.class` 取，调 `pay()` | 代理按「实现的接口列表」匹配类型；同名不同参的两个接口，在类型系统里毫无关系 |
| 汇总表 F 行把后面的列挤歪一格 | 结果列按 `%-14s` 补空格，`REQUIRES_NEW/ro=false` 有 21 个字符，超长不截断 | F 行「传进去的 method」整体右移 | 结果列加宽到 24，说明列改用 `Attr.pad` 按显示宽度补 | `%` 补空按字符数算：中文占两格、超长值会把整列推走。**值列也要留够宽度** |
| `readOnly` 方法里读回 `isReadOnly()=false` | H2 2.2.224 把 `setReadOnly` 当空操作：不抛异常、不记标记、也不拦写 | 装 `RoMeter` 记调用序列，再拿一条裸连接单独试 | 结论限定为「H2 上实测无效」，换库重测 | 「指令有没有下发」和「数据库认不认」是两件事，只看返回值分不出来 |
| 封板第一跑：`REQUIRES_NEW` 的 `suspend=1` 断言 FAIL，而 `begin=2`、库里 `[1, 2, 22]` 全对 | 电表数对了，但 `invoke()` 抄结果时漏了 `r.suspend = tm.suspendCount` 这一行 | 先回去改结论之前，拿 `Propagation` 单独跑了一遍，仍是 `suspend=1` | 补上赋值，重跑 60/60 | **断言失败先怀疑断言**：一次调用要抄五个计数，漏一个就凭空造出一条「结论不成立」 |
| P6 的 `conn.readOnly=false` 断言 FAIL，但输出里明明写着 `readOnly=false` | `List.contains("...")` 是整元素相等，`Trace` 那行前面带时间戳，永远等不到 | 打印 `trace` 才看出每行都有前缀 | 改 `stream().anyMatch(l -> l.contains(...))` | 「在列表里找一句话」和「找一段子串」是两件事；这种错会伪装成结论错 |

## 五、面试会怎么问

- `@Transactional` 为什么在同类方法里调用不生效？—— 因为注解只被**代理**看见，`this` 调用是 `invokevirtual` 落在真身上，
  `ask=0`，连 `getTransaction` 都没人问。
- 那外层有事务、内层自调用没事务，数据会怎么样？—— **看外层**。内层的 SQL 挂在外层那条连接上，
  外层滚它就滚。所以「自调用失效」不等于「数据一定脏」，要看它被谁包着。
- 受检异常为什么默认不回滚？—— `rollbackOn` 只有 `RuntimeException || Error`，而且「不滚」是 `else` 里**主动 commit**。
- `rollbackFor = Exception.class` 是必需的吗？—— 只要你的业务异常是受检的，就是必需。它不是「更保险」，是「唯一办法」。
- `REQUIRED` 和 `REQUIRES_NEW` 的本质区别？—— 换不换连接。`begin` 1 次还是 2 次、`suspend` 有没有，都是这件事的副产品。
- `REQUIRES_NEW` 有什么代价？—— 多占一条连接。高并发下「内层开新事务」很容易把连接池吃干，这是它的性能陷阱。
- 内层抛异常、外层 catch 住了，还会滚吗？—— 会。内层是参与型，只能打 `rollback-only` 标记，外层提交时才炸 `UnexpectedRollbackException`。
- 怎么让外层真的能「吞掉」内层的失败？—— 内层改 `REQUIRES_NEW`。这是唯一能「局部失败、整体继续」的写法。
- `TransactionTemplate` 和 `@Transactional` 能不能混用？—— 能，但注意模板的回滚规则更宽（`catch (Throwable)`），
  同一个受检异常在两者下的行为相反，混用时要明确谁在管边界。
- `final` 方法上写 `@Transactional` 会怎样？—— 不报错、不打日志、事务不生效；在 CGLIB 代理下如果它读注入字段，
  还会因为跑在空壳上直接崩。
- `READ_COMMITTED` 和 `REPEATABLE_READ` 的本质差别是什么？—— **快照什么时候建立**。RC 每条语句建一次
  （所以同一事务里两次读可能不同），RR 在事务第一次读时建一次（之后都看这一份）。实测 RC `1000 → 555`，RR `1000 → 1000`。
- 那幻读呢？—— 要看实现：MySQL 的 RR 靠行锁 + 间隙锁，H2 的 RR 直接把整个事务钉在一份快照上，
  实测 RC `2 行 → 3 行`、RR `2 行 → 2 行`。**说「RR 挡不挡幻读」之前先问哪个库。**
- 隔离级别能防住丢失更新吗？—— 能，但不是免费的：RC 下 c1 用旧值覆盖了 c2 刚提交的 555；
  RR / SER 下 H2 当场抛 `40001` 并把事务标记成已回滚。**所以真正的成本在「这条写必须能重试」。**
- 为什么 `SERIALIZABLE` 也挡不住写偏斜？—— 两个事务写的是**不同的行**，写写冲突检测不到。
  实测四个级别最终总额都是 `-100`。要挡只能 `SELECT ... FOR UPDATE` 或应用层加锁。
- 内层方法上写 `isolation = SERIALIZABLE` 有用吗？—— 没用，也不报错。参与型事务不走 `doBegin`
  （`AbstractPlatformTransactionManager:493` 的 `false`），级别由最外层决定。要让 Spring 抱怨，
  得打开 `validateExistingTransaction`，然后才会抛 `IllegalTransactionStateException`。
- 为什么 Spring 那个异常里写着 `(unknown)`？—— 外层用的默认级别，写进线程变量的是 `null`
  （`:532-534`），拼消息时走了 null 分支。**「默认级别」在 Spring 内部等于「没有值」。**
- 嵌套事务是怎么实现的？—— **保存点**。`NESTED` 不新开事务、不换连接，
  在进入内层方法前 `Connection.setSavepoint("SAVEPOINT_1")`（`AbstractPlatformTransactionManager:457`），
  内层失败时 `rollback(savepoint)`（`:830`）。管理器那层只看到一次 `begin`，所以光看电表看不出它在干活。
- 为什么 `NESTED` 内层失败，外层还能正常提交？—— 因为回滚走的是保存点分支（`:826`），
  分支里 `return` 了，**不会执行 `:845` 的 `doSetRollbackOnly`**，共享事务上没挂 rollback-only 标记。
  换成 `REQUIRED` 就会挂上，外层 catch 住也照样 `UnexpectedRollbackException`。
- `NESTED` 和 `REQUIRES_NEW` 都能让「内层失败、外层继续」，怎么选？——
  看两件事：**内层要不要看见外层未提交的数据**（要就 `NESTED`），
  **内层要不要独立提交**（要就 `REQUIRES_NEW`）。
  代价方面 `REQUIRES_NEW` 多 `begin` 一次、多一条连接、多一次挂起恢复；`NESTED` 只多一个保存点。
- `NOT_SUPPORTED` 有什么坑？—— 它**不报错**，只是挂起外层、用 autocommit 连接跑，
  所以内层写的东西当场落地，外层回滚带不走。要「拒绝事务」用 `NEVER` 更安全，至少它会吵。
- `@Transactional` 写在接口方法上算数吗？—— 算。第 2 步的 find 语义会顺着接口往上找，
  JDK 代理和 CGLIB 代理都读得到（实测 `begin` 都是 1）。团队规范仍建议写实现类，但那是可读性问题，不是生效问题。
- 父类方法上有 `@Transactional`，子类重写之后还有事务吗？—— 有。实测 `begin=1`，
  属性是顺重写链捞上来的。和「重写就失效」的流行说法相反。
- 那什么写法会真的失效？—— **类级注解写在子类、方法却是从父类继承的**。
  第 3 步问的是 `specificMethod.getDeclaringClass()`，也就是「方法声明在哪个类」。
- protected 方法上写 `@Transactional` 有用吗？—— 没用。`publicMethodsOnly` 默认 true，
  而且 5.3 这个类没有 setter；就算关掉开关，private 方法 CGLIB 也拦不到（W06 实测）。
- `readOnly = true` 能防住写吗？—— Spring 只负责把 `setReadOnly(true)` 下发到连接，
  拦不拦看数据库。H2 2.2.224 完全不拦，MySQL 会拦，**换库必须重测**。
- 事务属性的缓存键是什么？—— 方法 + 目标类（`MethodClassKey`）。少一个就会串味，
  因为同一个接口方法配不同实现类，读出来的属性可能是不同的。
- 怎么保证这些结论没过期？—— 写成断言。`day5/BoardCheck` 60 条，跑一遍 `exit=0` 才算数；
  它是回归用例，不是笔记的附件。换 Spring 版本时最先红的就是它。
- 面试被问「`@Transactional` 有哪些坑」，怎么答不像背的？—— 按「链条断开的位置」分类答：
  引用不是代理（自调用 / 非 public / final）→ 进了但不滚（受检异常）→ 滚不到对方（传播）→
  压根没读出来（类级注解写在子类）。每一类都能说出计数器的读数，比列十条坑有说服力。

## 六、一句话总结

> **事务这条链只有四段：引用是不是代理 → 属性读没读出来 → 异常认不认 → 滚的时候换不换连接。
> 四段各自断掉，症状都是「数据不对」，但计数器的读数完全不同 —— 这就是为什么值得装电表。**
>
> 四天的数字收在这几处：`begin` 1 次 vs 2 次决定传播；`ask=0`、`begin=0` 是两种不同的失效；
> 受检异常下 `begin=1 commit=1` 说明「不滚」是主动提交；`NESTED` 全靠 JDBC 层的
> `setSavepoint` / `releaseSavepoint`，管理器那层一次都不多调；
> 而 60 条断言（`day5/BoardCheck`）把这一切钉住，以后谁改坏了都会当场变红。

---

## 每日打卡（每天 60 分钟：复习 10 + 核心 35 + 输出 15）

| 日期 | 星期 | 学习内容 | 用时 | 产出物 | ✅ |
| :--- | :--- | :--- | ---: | :--- | :--: |
| 12-01 | 二 | 事务最小闭环 / 8 个失效形态 / REQUIRED vs REQUIRES_NEW | 65 min | `w07/day1/` 10 文件 + `day1-result.txt`(185 行) + 源码对照 11 段 | ✅ |
| 12-02 | 三 | 隔离级别实测（脏读 / 不可重复读 / 幻读 / 丢失更新 / 写偏斜）+ `isolation` 的落点 | 68 min | `w07/day2/` 3 文件 + `day2-result.txt`(111 行) + 源码对照 8 段 | ✅ |
| 12-03 | 四 | 嵌套事务 `NESTED`（savepoint）+ `MANDATORY`/`NEVER`/`NOT_SUPPORTED` 实测 | 62 min | `w07/day3/` 4 文件 + `day3-result.txt`(177 行) + 源码对照 8 段 | ✅ |
| 12-04 | 五 | 注解查找顺序（17 种摆法）+ 两种代理的运行时对照 + `readOnly` 的落点 | 63 min | `w07/day4/` 5 文件 + `day4-result.txt`(233 行) + 源码对照 6 段 | ✅ |
| 12-07 | 一 | 封板：把四天结论写成 60 条断言，逐格对撞七格知识点 | 66 min | `w07/day5/BoardCheck` + `day5-result.txt`(146 行)，60/60 | ✅ |
|  | 三 |  |  |  |  |
|  | 四 |  |  |  |  |
|  | 五 |  |  |  |  |
|  | 六 |  |  |  |  |
|  | 日 |  |  |  |  |

---

## 参考要点（先自己答，再对照）

**Q1 · 自调用为什么失效，为什么有时数据又没事？**
注解不是元数据，是**注册指令**：`@EnableTransactionManagement` 装一个后处理器，它在 Bean 初始化后把真身换成代理。
代理只在「被别人调用」时介入。`this.pay()` 是 `invokevirtual`，落在真身上，`ask=0`。
但「没事务」不等于「脏数据」：如果外层方法自己有事务，内层的 SQL 挂在那条连接上，外层回滚照样带走。
实测：`TxShapeRecheck` S1 三行全留（外层 `checkout` 也没标注解），S0 对照两行全滚。

**Q2 · 受检异常为什么不回滚？**
`TransactionAspectSupport:670` 只有一句判断 `rollbackOn(ex)`，默认实现是
`ex instanceof RuntimeException || ex instanceof Error`（`DefaultTransactionAttribute:186`）。
不满足就走 `else`（`:684-689`），那里**明确调用 `commit()`**。
所以「不回滚」是个主动决定，不是遗漏。实测 S4：`begin=1 commit=1`，受检异常抛出，数据留下。

**Q3 · `REQUIRES_NEW` 到底做了什么？**
`AbstractPlatformTransactionManager:427` 起的那个分支：先 `suspend(transaction)`（把 `ConnectionHolder`
从 `TransactionSynchronizationManager` 上解绑并暂存），再 `startTransaction` 开新的。
新的那个拿的是**另一条连接**，所以看不到外层未提交的数据（P2：内层数到 2 行，P1 数到 3 行），
自己提交后外层也带不走（P2：库里剩 `[1, 2, 22]`）。

**Q4 · `UnexpectedRollbackException` 怎么来的？**
内层 `REQUIRED` 失败时它是「参与型」，`processRollback` 走 `else` 分支，只能
`doSetRollbackOnly`（`:839-845`）—— 它没有自己的连接，没资格回滚。
外层即使 `catch` 住异常、也正常返回，提交时 `processCommit` 发现标记还在，抛
`UnexpectedRollbackException`（`:867-873`）。实测 P3：两行全没了，异常出现在提交时刻。

**Q5 · 为什么 `TransactionTemplate` 和 `@Transactional` 对受检异常行为相反？**
两套 `catch`：模板是 `catch (Throwable)`（`TransactionTemplate:147`）所以什么都滚；
注解是 `rollbackOn(ex)` 白名单（只认运行时/Error）所以受检不滚。**同一个 `IOException`，一个滚一个提交。**
混用时必须明确「边界由谁划」，否则会出现「局部回滚、整体提交」这种最难查的组合。

**Q6 · 四个隔离级别，用一句话说清差别。**
差别只有一个：**「快照什么时候建立」**，以及「读写要不要互相等」。

- `READ_UNCOMMITTED`：不建快照，直接看别人正在改的值。实测能读到 c1 未提交的 999，
  c1 回滚后又变回 1000 —— 脏读。
- `READ_COMMITTED`（H2 默认）：**每条语句**建一次快照。所以同一事务里两次读可能不同：
  实测 c1 先读 1000，c2 改成 555 提交，c1 再读 555；幻读同理，`2 行 → 3 行`。
- `REPEATABLE_READ`：**事务第一次读**建一次快照，之后都看这一份。实测 `1000 → 1000`、`2 行 → 2 行`，
  连幻读也一并挡了 —— 这是快照的功劳，不是级别名字的功劳。
- `SERIALIZABLE`：在 H2 上行为和 RR 一样（快照 + 写写冲突检测），**写偏斜照样过**。

代价那一面：RC 下 c1 用旧值覆盖了 c2 刚提交的 555（丢失更新）；RR / SER 下同样的写会抛 `40001`，
事务被回滚。**级别越高，越容易把「数据悄悄错」换成「接口偶发 500」**，所以真正决定选型的是「你的写能不能重试」。

> 一句话给面试官：隔离级别不是安全等级，是「愿意为了一致性付多少重试成本」。

**Q7 · `@Transactional(isolation = ...)` 写了却没生效，有几种形态？**
三种，而且都不报错：

1. **代理没进来**：自调用 / `final` 方法 / 方法不在接口里。这时连 `getTransaction` 都没人问，`ask=0`
   （Day 1 的 S1 / S2 / S3），级别自然是空谈。
2. **进来了但只是参与**：外层已有事务，内层 `REQUIRED` 走的是参与分支
   （`AbstractPlatformTransactionManager:493` 第三个参数 `false`），不进 `doBegin`，
   于是没人调 `setTransactionIsolation`。实测外层默认 2、内层写 SER 还是 2。
   要让它变成错误，得打开 `validateExistingTransaction`（默认 `false`）。
3. **压根没开事务**：比如 `SUPPORTS` 且外部没有事务，Spring 只留一句 warn
   （`:382`「isolation level will effectively be ignored」），然后什么都不做。

补一个容易忽略的第四条：**默认级别是「不下指令」，不是「设成 READ_COMMITTED」**。
连接上如果残留了别人改过的级别，`@Transactional`（不写 isolation）不会帮你改回来 ——
`DataSourceUtils:208` 那个 `if` 只在显式写了级别时才进。

**Q8 · `NESTED` 到底做了什么？为什么电表上看不出它在干活？**

它只做一件事：在**已有事务的同一条连接上**打一个保存点（`Connection.setSavepoint`）。
`prepareTransactionStatus(definition, transaction, false, false, ...)` 里第三个参数是 `false`，
意思是「这不是一个新事务」，所以 `doBegin` 不会被调（电表 `begin` 不动）；
内层「提交」走 `processCommit:732` 的 `releaseHeldSavepoint()`，「回滚」走 `processRollback:826`
的 `rollbackToHeldSavepoint()`，`doCommit` / `doRollback` 一次都不调。
所以在事务管理器这一层，`NESTED` 和「什么都没发生」长得一样 —— 想看见它，只能往 JDBC 层装表。

实测 S1：`begin=1 commit=1 rollback=0`，但 JDBC 层是
`setSavepoint=1 release=1 rollback(sp)=1 commit=1`。

**Q9 · `NESTED` 和 `REQUIRES_NEW` 都做到了「内层失败、外层继续」，差别在哪？**

结果一样，过程完全相反。

- `REQUIRES_NEW`：**换连接、另开事务**（`begin=2 suspend=1`）。内层看不见外层的未提交数据，
  自己提交的东西外层带不走 —— 这是它唯一能「留痕」的原因，也是它多占一条连接的代价。
- `NESTED`：**同一条连接、同一个事务**，只打保存点。内层看得见外层未提交数据，
  内层「提交」其实只是释放保存点，真正落地要等外层。

实测 S1 与 S3 库里都是 `[1, 2, 11, 12]`，但 S1 是 `begin=1`、始终 `conn#1`；
S3 是 `begin=2 suspend=1`、`conn#1` + `conn#2`。
选型口径：**要独立提交选 `REQUIRES_NEW`，只是局部失败不影响主流程选 `NESTED`。**
另外一个必须知道的限制：**外层自己也要滚的时候，`NESTED` 一定白干**（S2，内层先释放保存点，
外层 `rollback()` 一路到底）。

**Q10 · `@Transactional` 写在哪一层才算数？**

四步查找（`AbstractFallbackTransactionAttributeSource:165-201`）：
`allowPublicMethodsOnly` 一票否决 → 具体方法 → 具体方法的声明类 → （仅当具体方法 ≠ 原方法时）原方法 → 原方法的声明类。

但真正决定结果的不是这四步的顺序，而是**第 2 步那个「找」是往上爬的**：
`findTransactionAttribute(method)` 走的是 Spring 的 find 语义
（`AnnotationsScanner:238-252` → `processMethodHierarchy(..., includeInterfaces=true)`），
会顺着「重写的父类方法」和「实现的接口方法」逐层找。所以：

- **接口方法上的注解生效**（JDK / CGLIB 都读得到，P1 / P2 都是 `begin=1`）；
- **父类方法上的注解，子类重写后也生效**（P3 的 `begin=1`）；
- **唯一会丢的**是「类级注解写在子类、方法继承自父类」——第 3 步问的是
  `specificMethod.getDeclaringClass()`，方法声明在父类，就只问父类（I 段 `null`，I2 段 `REQUIRED`）。

两条实测的补充：

1. **非 public 一票否决**，且 `publicMethodsOnly` 在 5.3 没有 setter，只能换构造器；
   就算关了，private 方法代理也拦不到。「查得出来」和「拦得到」是两层事。
2. **属性读不出来时，连代理都不会造**（P4 取出来的是真身，`begin=0`）。
   所以排查「事务没生效」先看 Bean 是不是代理，再看方法是不是 public，最后才看异常类型。

**Q11 · 为什么封板要写成断言，而不是把笔记再看一遍？**

因为「讲得出」和「钉得住」是两件事。讲得出靠理解，钉得住靠把期望值写下来。
这一周里已经有五次「先写结论后跑」被抓回（`includeInterfaces`、`bppSecond` 那类），
每一次都是靠输出和预期对不上才发现的 —— 说明**认知会漂，输出不会**。

断言还顺手干掉了三件事：

1. **换版本时有人替你报警**。60 条里任何一条变红，就说明某个数字过期了；
   读笔记永远读不出「Spring 6 把 `setNestedTransactionAllowed` 默认改了」这种变化。
2. **逼你把「大概」变成「确切」**。写「内层会挂起外层」的时候自己觉得懂了；
   写 `expect suspend == 1` 的时候，才会发现自己连电表漏抄一个字段都没注意。
3. **把实验变成回归用例**。以后动一行实验代码，不用重看 146 行输出，跑一遍看颜色就够。

配套的三条纪律（都是踩出来的）：
不断言会抖的值（`$ProxyN`、`$$<hash>`、时间戳、连接编号以外的自增值）；
每个「0 次」配一个「1 次」对照，否则分不清「没命中」和「没生效」；
每个 case 之前把库和电表都归零，不然上一段替这一段付账。
