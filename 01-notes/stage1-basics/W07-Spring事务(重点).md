# W07 · Spring 事务 ⭐ 重点周

> **第一阶段 · 打基础（W01–W12）** ｜ 预计投入 ≈ 7 小时（每天 60 分钟）
> 状态：🟨 进行中（Day 1 完成 12-01）　｜　开始日期：2026-12-01　｜　完成日期：____-__-__

> 💡 重点链路：调用方 → Spring 代理 → 事务拦截器 → Service。这是非常值得重点投入的一周。

---

## 一、本周知识点

- [x] @Transactional
- [x] 事务传播
- [ ] 事务隔离
- [x] rollbackFor
- [x] REQUIRED / REQUIRES_NEW
- [x] 代理拦截链路

> Day 1 勾五格，`事务隔离` 留给 Day 2（要在 H2 里造脏读 / 不可重复读 / 幻读才敢勾）。
>
> **第一格 `@Transactional`**：能说清它不是一个「开关」，而是一条**属性记录 + 一个拦截器**。
> 属性由 `AnnotationTransactionAttributeSource` 从方法（找不到再看类）上读出来，
> 拦截器是 `TransactionInterceptor` → `invokeWithinTransaction`。
> 检验方式：把容器摘掉，用 `TransactionTemplate` 手写同样的 begin / commit / rollback —— 行为一致。
>
> **第二格 `事务传播`**：判据只有一个数字 —— **`begin` 的次数**。
> `REQUIRED` 嵌套时 `ask=2` 但 `begin=1`（加入），`REQUIRES_NEW` 是 `begin=2` + `suspend=1`（另开）。
>
> **第三格 `rollbackFor`**：能当场说出默认只滚 `RuntimeException | Error`（`DefaultTransactionAttribute:186`），
> 而且能指出「不滚」在源码里不是被忽略，是**明确地调了 `commit()`**（`TransactionAspectSupport:684-689`）。
>
> **第四格 `REQUIRED / REQUIRES_NEW`**：本质不是「新开一个事务」这么抽象，
> 而是**换了一条连接**。所以内层看不到外层未提交的数据，外层回滚也带不走内层已提交的数据。
>
> **第五格 `代理拦截链路`**：W06 只证到「拦截器进没进」；这一周补上后半段 ——
> 进去了之后滚不滚，由 `rollbackOn(ex)` 一个布尔值决定。两段合起来才是完整的链路。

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
```

**实测快照**：`day1-result.txt`（185 行，3 个入口全 exit=0，8/8 形态符合预期）
**源码对照**：`day1-spring-source.txt`（11 段，行号全部与输出对撞）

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

## 四、踩坑与 Bug 复盘

| 现象 | 原因 | 排查过程 | 解决 | 底层原理 |
| :--- | :--- | :--- | :--- | :--- |
| 三条「无法覆盖…被覆盖的方法为 final」 | `getTransaction` / `commit` / `rollback` 在 `AbstractPlatformTransactionManager` 里是 final | 想给事务管理器装电表，先覆写这三个 | 计数点下移一层，改覆写 protected 的 `doGetTransaction` / `doBegin` / `doCommit` / `doRollback` / `doSuspend` / `doResume` | Spring 不希望在三个对外入口上被做手脚；`doGetTransaction` 每次 `getTransaction` 都会调，正好当「询问次数」 |
| `final` 方法里 `NullPointerException: this.seq is null` | CGLIB 代理是 Objenesis 造的空壳，构造器没跑、字段没拷 | 先在 `auditThenFail` 里用 `seq.incrementAndGet()`，一调就炸 | 给 final 方法用的成员改 `static` | final 方法不被拦截 → 字节码直接在代理壳上执行 → 读的是壳自己的默认值 |
| 改完又 `IllegalArgumentException: No DataSource specified` | 同上，`this.ds` 也是 null | 第二次崩在 `DataSourceUtils.getConnection(null)` | `auditThenFail` 改用静态 `Db.ds()`，另加 `auditReadField` 专门保留这个坑作为证据 | 空壳上没有「注入」这回事 —— 注入发生在真身上 |
| 快照文件里中文全是乱码 | `-Dfile.encoding=UTF-8` 只管默认字符集，`System.out` 重定向时用的是控制台代码页（GBK） | `od -c` 看到 `351 224 231`（UTF-8 的「错」）与 GBK 字节混在一个文件里 | 生成快照时加 `-Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8` | JDK 17 的 `PrintStream` 用的是 `sun.stdout.encoding`，不是 `file.encoding` |
| `UnsupportedClassVersionError: class file version 67.0` | 全量重编那一步没有 `export PATH`，落到默认 JDK 23 编译 | 明明 `run.sh` 里写了 17 | 编译和运行分开的两条命令都要固定 17；用 `javap -v \| grep major` 验证是 61 | 编译产物版本由 `javac` 决定，跟 `run.sh` 里那个 `export` 无关（不同进程） |
| 输出写着 `id=22`，实际是 `201` | `InnerService` 用 `seq.incrementAndGet()` 生成 id，日志里却写死了 `id=22` | 快照里看到 `[1, 2, 201]` | 改成显式 id（22 / 33），再重新生成快照 | 先写文案再跑，必然对不上；日志里的数字要么来自变量，要么别写具体值 |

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

## 六、一句话总结

>

---

## 每日打卡（每天 60 分钟：复习 10 + 核心 35 + 输出 15）

| 日期 | 星期 | 学习内容 | 用时 | 产出物 | ✅ |
| :--- | :--- | :--- | ---: | :--- | :--: |
| 12-01 | 二 | 事务最小闭环 / 8 个失效形态 / REQUIRED vs REQUIRES_NEW | 65 min | `w07/day1/` 10 文件 + `day1-result.txt`(185 行) + 源码对照 11 段 | ✅ |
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
