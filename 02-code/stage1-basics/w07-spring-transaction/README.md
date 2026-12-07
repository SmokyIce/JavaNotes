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
./run.sh IsolationLevels     # Day 2：四种隔离级别 + 五种读现象 + 矩阵
./run.sh IsolationWiring     # Day 2：isolation 写在注解 / 模板 / 连接上的区别
./run.sh NestedTx            # Day 3：NESTED（保存点）+ 三种「拒绝型」传播
./run.sh AttributeLookup     # Day 4：只查属性，不开事务也不碰库
./run.sh ProxyLookup         # Day 4：放进真容器，JDK / CGLIB 两种代理各跑一遍
./run.sh BoardCheck          # Day 5：封板自检 60 条断言，任一条不成立即 exit=1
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
├── src/main/java/com/newt/java48/w07/day2/
│   ├── IsolationLevels.java         A~F  脏读 / 不可重复读 / 幻读 / 丢失更新 / 写偏斜 / 矩阵
│   ├── IsolationWiring.java         A~E  级别写在注解、模板、连接上的差别
│   └── support/Iso.java             按级别开连接 + 读数 + 按显示宽度对齐的 pad()
├── src/main/java/com/newt/java48/w07/day3/
│   ├── NestInner.java               内层：只换 propagation，方法体都一样
│   ├── NestOuter.java               外层：四种组合 + 三种拒绝型传播
│   ├── NestedTx.java                两块电表 + 汇总表 + 关掉开关的报错
│   └── support/SavepointMeter.java  包 DataSource，数 setSavepoint / release / rollback(sp)
├── src/main/java/com/newt/java48/w07/day4/
│   ├── LookupCases.java             所有「注解摆在哪」的靶子（嵌套类，一个文件看全）
│   ├── AttributeLookup.java         A~L  17 行查找规则，带「预期 / 判定」列
│   ├── ProxyLookup.java             P1~P7 放进真容器，JDK 与 CGLIB 两种代理各跑一遍
│   └── support/
│       ├── Attr.java                属性压成一行 + 按显示宽度补空格的 pad()
│       └── RoMeter.java             包 DataSource，记账 setReadOnly / setAutoCommit 的调用序列
├── src/main/java/com/newt/java48/w07/day5/
│   └── BoardCheck.java              封板自检：60 条断言（S1~S7），FAIL 即 exit=1
├── day1-result.txt                  三个入口的完整输出（185 行）
├── day1-spring-source.txt           11 段源码对照（行号与输出对撞）
├── day2-result.txt                  两个入口的完整输出（111 行）
├── day2-spring-source.txt           8 段源码对照（行号取自 sources jar 原文）
├── day3-result.txt                  一个入口的完整输出（177 行，8 个 case + 汇总表）
├── day3-spring-source.txt           8 段源码对照（保存点从打上到释放的整条链）
├── day4-result.txt                  两个入口的完整输出（233 行，17 行属性表 + 7 段运行时）
├── day4-spring-source.txt           6 段源码对照（查找四步 / find 语义 / 开关 / readOnly 落点）
├── day5-result.txt                  封板自检的完整输出（146 行，60 条断言全绿）
└── (Day 5 没有新增源码对照 —— 断言里引用的行号都来自前四天那五份 source 文件)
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

## 四、Day 2 做了五段实验：两个事务互相能看见多少

Day 1 回答「有没有事务、滚不滚」，Day 2 换方向：**两个事务同时跑，彼此看得见对方多少东西。**
四条连接轮着用，全部是「自己开连接 + 关自动提交」，一条连接就是一个会话。

### 四级别 × 五现象（`IsolationLevels`）

```text
现象          RU      RC      RR      SER
脏读          发生    挡住    挡住    挡住
不可重复读    发生    发生    挡住    挡住
幻读          发生    发生    挡住    挡住
丢失更新      发生    发生    挡住    挡住
写偏斜        发生    发生    发生    发生
```

每一格都是跑出来的：五个探针各跑四遍，返回布尔值，矩阵只负责排版。要点四条：

1. **H2 不会把 `READ_UNCOMMITTED` 降级**：设成 1 读回来还是 1，所以脏读真造得出来
   （c2 读到 c1 未提交的 999，c1 回滚后自己变回 1000）。很多库会降级成 RC，
   那种情况下「造不出脏读」不是代码写错，是库不支持。
2. **`REPEATABLE_READ` 把幻读一起挡了**：H2 的 RR 是快照隔离，第一次读就把快照定住。
   教科书里「RR 挡不住幻读」说的是 MySQL 用行锁那一套 —— **同名不同实现，别互相搬结论。**
3. **级别越高，写冲突越容易变成异常**：RC 下 c1 用旧值 1100 覆盖了 c2 刚提交的 555（丢失更新）；
   RR / SER 下同样的写抛 `40001`，事务直接被回滚，库里留 555。
   所以「调高级别」的真实代价是「你的写必须能重试」。
4. **写偏斜四个级别全都没挡住**：两行各 100，两个事务各自读到总额 200、各扣 150，
   最终总额 `-100`。写的是不同的行，写写冲突检测不到。
   要挡只能 `SELECT ... FOR UPDATE` 或应用层加锁。

### 级别写在注解上，能不能走到 JDBC（`IsolationWiring`）

```text
A 模板写 RR      2 → 事务内 4（连接 + 线程变量）→ 事务后 2       落到了，也还原了
B 注解写 SER     事务内 8（连接 + 线程变量）→ 事务后 2           走同一条路
C 内层写 SER     外层 2、内层还是 2，不报错                      静默无效
D 打开校验开关    内层抛 IllegalTransactionStateException         才有人抱怨
E 连接残留 RU    事务内 1、事务后 1                              默认 = 不下指令
```

源码四行对撞（详见 `day2-spring-source.txt`）：

- `DataSourceUtils:208` 的 `if` —— 只有**显式写了**级别才进去设；`:216` 才是 `setTransactionIsolation`。
- `DataSourceUtils:246` —— 事务结束还原成「事务前那条连接的值」，不是「库的默认值」。
- `DataSourceTransactionManager:279` —— 注解和模板最后都落到同一个 `doBegin`。
- `AbstractPlatformTransactionManager:493` 第三个参数 `false` —— 参与型事务，**不进 `doBegin`**，
  所以内层写的级别没人执行；`:473` 那个校验开关默认 `false`，打开才抛。

> 顺带解释一个怪东西：D 段异常里写着 `(unknown)`。外层用默认级别时，
> 写进线程变量的是 `null`（`:532-534`），拼消息时走了 null 分支。
> **在 Spring 内部，「默认级别」等于「没有值」。**

## 五、Day 3 做了八段实验：savepoint 到底省了什么

Day 1 比了「一起死」和「换连接」，今天补第三种：**同一条连接、同一个物理事务，只在里面打一个保存点。**

难点是它几乎没有痕迹 —— 事务管理器那层一个动作都不多，所以今天装了**两块电表**：
`CountingTxManager`（数 `doBegin` / `doCommit` / `doRollback`）+
`SavepointMeter`（把 `DataSource` 包起来，数 `setSavepoint` / `releaseSavepoint` / `rollback(Savepoint)`）。
两块表写同一条时间线，`[jdbc]` 开头的行就是连接上真实发生的方法调用。

```text
case                           begin commit rollbk  susp   sp  rel rb(sp)  库里 id
S1 NESTED inner-fail               1      1      0     0    1    1      1  [1, 2, 11, 12]
S2 NESTED outer-fail               1      0      1     0    1    1      0  [1, 2]
S3 REQUIRES_NEW inner-fail         2      1      1     1    0    0      0  [1, 2, 11, 12]
S4 REQUIRED inner-fail             1      0      1     0    0    0      0  [1, 2]
S5 NESTED no-outer                 1      1      0     0    0    0      0  [1, 2, 22]
S6a MANDATORY no-outer             0      0      0     0    0    0      0  [1, 2]
S6b NEVER in-tx                    1      1      0     0    0    0      0  [1, 2, 11]
S6c NOT_SUPPORTED in-tx            1      0      1     1    0    0      0  [1, 2, 46]
```

S1 的时间线（顺序才是证据，绝对值每次跑都会变）：

```text
 +44.3 ms  [jdbc] setSavepoint     conn#1 (SAVEPOINT_1)   <- 进入内层方法之前就打好了
 +52.6 ms  inner NESTED 进入       conn#1 看得到 3 行      <- 看得见外层未提交的 11
 +53.3 ms  [jdbc] rollback(sp)     conn#1                 <- 内层「回滚」只回到保存点
 +53.8 ms  [jdbc] releaseSavepoint conn#1                 <- 回滚顺手把保存点释放掉
 +54.2 ms  outer catch 住内层异常，继续插 id=12
 +55.0 ms  [jdbc] commit           conn#1                 <- 整个 case 只有这一次 commit
```

四条要点：

1. **NESTED 不动 `begin`，也不自己 `commit`。** 内层「提交」在 JDBC 层是 `releaseSavepoint`，
   真正的 `commit` 只有外层那一次（`processCommit:732` 的 `if (status.hasSavepoint())` 分支）。
2. **内层「回滚」是 `rollback(savepoint)`，一次 `rollback()` 都没有**（`processRollback:826`）。
   这个分支一旦命中就 `return`，走不到 `:845` 的 `doSetRollbackOnly` —— **所以它不往共享事务上挂
   rollback-only 标记，外层才敢继续提交**。这行源码就是「NESTED 能局部回滚」的全部秘密。
3. **保存点不是保护罩，是断点。** S2 里内层成功只是把它 `release` 掉，外层一炸照样 `rollback()` 一路到底
   —— 内层白干。NESTED 只在「内层失败、外层 catch 住继续走」这个形态里才有价值。
4. **和 REQUIRES_NEW 比，结果一样、代价不同**：S1 与 S3 库里都是 `[1,2,11,12]`，
   但 S3 是 `begin=2 + suspend=1`、`conn#2`（换连接、另开事务），S1 是 `begin=1`、始终 `conn#1`。
   选型口径由此变成一句话：**要不要看见外层的未提交数据、要不要能独立提交**。

### 三种「拒绝型」传播，只有两种会报错

```text
S6a MANDATORY 无外层   IllegalTransactionStateException: No existing transaction found ... 'mandatory'（:363）
S6b NEVER 有外层       IllegalTransactionStateException: Existing transaction found ... 'never'（:414）
S6c NOT_SUPPORTED      不报错，挂起外层，用 autocommit 的连接跑（:417）
```

`NOT_SUPPORTED` 比 `NEVER` 危险得多：`NEVER` 是**明确拒绝**，`NOT_SUPPORTED` 是**默默放行**。
S6c 里内层插的 46 在 autocommit 下当场落地（`commit()` 调用 0 次，数据照样在），
外层随后回滚只带走自己的 11 —— 库里剩 `[1, 2, 46]`。

### 一个被推翻的假设：`nestedTransactionAllowed` 默认到底开不开

计划里写着「默认 false，直接写 NESTED 大概率先拿到 `NestedTransactionNotSupportedException`」。
实测 `isNestedTransactionAllowed() = true`，因为：

```text
AbstractPlatformTransactionManager:120   private boolean nestedTransactionAllowed = false;   <- 抽象基类确实关着
DataSourceTransactionManager:136         setNestedTransactionAllowed(true);                  <- 构造器里打开了
```

所以「默认不让用」只对抽象基类成立。想让报错原文出现（S7），得手动 `setNestedTransactionAllowed(false)`，
拿到的是 `Transaction manager does not allow nested transactions by default - specify 'nestedTransactionAllowed' property with value 'true'`
—— 异常抛在进入内层方法之前，外层那行一起回滚，JDBC 层一个保存点都没打。

## 六、Day 4 做了两段实验：注解写在哪一层才算数

今天的问题只有一句话：**同一个 `@Transactional`，写在方法上、类上、接口方法上、父类方法上，谁算数？**

拆成两段，是因为这两件事可以完全分开看：

| 入口 | 有没有容器 / 代理 / 数据库 | 回答什么 |
| :--- | :--- | :--- |
| `AttributeLookup` | 都没有，只有查找规则 | 喂一个 `Method` + 一个目标类，读出什么属性 |
| `ProxyLookup` | 都有 | 读出来之后，代理有没有真的开事务、数据落不落库 |

`AttributeLookup` 调的 `getTransactionAttribute(Method, Class)` 就是拦截器内部用的那个方法，
所以它没有「近似」的问题 —— 它读出来的就是拦截器会拿到的那个属性。

### 17 行查找规则，5 行推翻了预期

先看结论表（完整 17 行在 `day4-result.txt`，每行都带「预期 / 判定」）：

```text
#    传进去的 method                  targetClass          结果               注解摆在哪
A    MethodOnly#pay                  MethodOnly           REQUIRED           只有方法上有
C    ClassReadOnly#pay               ClassReadOnly        REQUIRED/ro=false  类上只读 + 方法上默认 -> 方法赢
D1   Api#pay（接口方法）              ImplNoAnno           REQUIRED           接口方法有，实现类没有
D2   ImplNoAnno#pay（实现方法）        ImplNoAnno           REQUIRED           同上，只换了传进来的 Method
E    Api#pay（接口方法）              ImplClassReadOnly    REQUIRED/ro=false  接口方法压过实现类类级只读
I    PlainBase#pay                   ChildClassAnnotated  null               类级注解写在子类、方法继承自父类
I2   ClassAnnotatedBase#pay          ChildInherits...     REQUIRED           类级注解写在父类（方法也在父类）
J1   Guarded#pay（protected）         Guarded              null               非 public 一票否决
K    Guarded#pay（protected）         Guarded              REQUIRED           换 new AnnotationTransactionAttributeSource(false)
```

四步顺序是这样的（`AbstractFallbackTransactionAttributeSource:165-201`）：

```text
第 0 步  allowPublicMethodsOnly() && !public  ->  直接 null
第 1 步  specificMethod = AopUtils.getMostSpecificMethod(method, targetClass)
第 2 步  找 specificMethod 上的注解
第 3 步  找 specificMethod 的声明类上的注解
第 4 步  仅当 specificMethod != method：再找原方法、原方法的声明类
```

**第一版预期我是按「第 2 步只看当前方法」写的，结果 D2 / E / H1 / H2 / I 五处当场 NG。**
真正的原因是：第 2 步的 `findTransactionAttribute(method)` 用的是 Spring 的 find 语义，
它会顺着**重写链和接口**一路往上找（`AnnotationsScanner:238-252` 调
`processMethodHierarchy(..., includeInterfaces=true)`）。所以：

1. **注解写在接口方法上，一样生效** —— 而且 JDK 代理和 CGLIB 代理都能读到（P1 / P2 都是 `begin=1`）。
   流传很广的「`@Transactional` 必须写在实现类上」，在 Spring 5.3 上不成立。
2. **子类重写之后，父类方法上的注解没失效** —— P3 的 `begin=1`，属性就是顺重写链捞上来的。
   这一条和「重写就失效」的说法正好相反。
3. **真正会丢的是这个组合**：类级注解写在**子类**、方法却**继承自父类**。
   因为第 3 步问的是 `specificMethod.getDeclaringClass()` —— 方法声明在父类，问的就是父类，
   子类那个类级注解从头到尾没被问过（I 段 `null`，I2 段才 `REQUIRED`）。
4. **非 public 一票否决**：`publicMethodsOnly` 默认 true（`AnnotationTransactionAttributeSource:79-80`），
   而且 5.3 这个类**没有 setter**，只能换构造器。实际业务里没人这么干，
   所以「protected 方法上的 `@Transactional`」基本等于没写。

### 运行时那一段：连代理都不会造

`ProxyLookup` 七段（表在 `day4-result.txt`）：

```text
#    代理类型   begin  commit 库里 id          场景
P1   JDK          1      1    [1, 2, 51]     接口方法有注解，实现类没有
P2   CGLIB        1      1    [1, 2, 51]     同一个实现类
P3   CGLIB        1      1    [1, 2, 51]     父类方法有注解，子类重写无注解
P4   无代理        0      0    [1, 2, 51]     类级注解写在子类，方法继承自无注解的父类
P5   CGLIB        1      1    [1, 2, 51, 951] 子类重写并调 super
P6   JDK          1      1    [1, 2, 51]     实现类类级只读 vs 接口方法读写
P7   CGLIB        1      1    [1, 2, 51]     只读事务里写一行
```

P4 这一格最值得看：**属性一条都读不出来时，后处理器连代理都不造**（取出来的是真身，`begin=0`），
库里那行是 autocommit 当场落地的。所以「事务没生效」有时不是「拦住了但没滚」，
而是「压根没代理」—— 这两种在业务日志里长得一模一样，只能靠容器里那个 Bean 的类型分辨。

P5 补了 Day 1 的半个结论：父类方法上的注解会让**子类方法**也被代理（`begin=1`），
但方法体里那句 `super.pay()` 是直接调真身、不走代理，所以**没有第二次 `begin`**，两行落在同一个事务里。

### `readOnly=true` 在 H2 上测不出效果，这是库的问题不是 Spring 的问题

P7 装了第三块表 `RoMeter`，把连接上的调用序列记下来：

```text
setReadOnly(true) -> setAutoCommit(false) -> setAutoCommit(true) -> setReadOnly(false)
```

**指令确实发出去了**（第一项），收尾也还原了（第四项）。但方法体里 `conn.isReadOnly()` 读回来还是 `false`，
插一行也照样成功。单独验了一句裸连接：`setReadOnly(true)` 不抛异常、`isReadOnly()` 仍为 false、建表插入照样过
—— H2 2.2.224 把 `readOnly` 当摆设。

**这条结论不能搬到 MySQL。** MySQL 的只读事务是真会拒绝写的，换库必须重测。
笔记里凡是涉及 `readOnly` 的地方都只写「H2 上实测无效」，不写成通用结论。

## 七、Day 5 封板：把四天的结论写成 60 条断言

`day5/BoardCheck` 不产生新知识，只把口述过的结论钉住。任一条不成立就 `exit=1`：

```text
段            条数  断言什么
S1 属性查找     17  注解写在方法 / 类 / 接口 / 父类 / 三种非 public 上，读出来是什么
S2 运行时       12  读出来之后有没有开事务（begin + 是不是代理 + 库里有没有那行）
S3 失效形态      6  三个 0 次 + 受检异常「进了也照样提交」
S4 传播          4  判据只有 begin 的次数和 suspend
S5 嵌套          8  管理器层空转、动作全在 JDBC 层；关掉开关的报错原文
S6 隔离         11  四级别 × 五现象 + isolation 最终落到哪条连接
S7 readOnly      2  指令下发了、H2 不认
```

实测 **60 / 60**、`exit=0`、连跑三遍结果一致（`day5-result.txt` 146 行）。

写断言时踩的两个坑，都在**自己的脚手架**里，不在被测对象里：

1. **`invoke()` 漏抄了 `r.suspend = tm.suspendCount`**。电表本身数对了（`doSuspend` 确实进 1 次），
   抄进结果对象时漏一行，于是两条 `REQUIRES_NEW` 断言报 FAIL，而同一段的 `begin=2`、库里 `[1, 2, 22]` 全对。
   拿 `Propagation` 单独跑一遍才确认是断言写错 —— **断言失败先怀疑断言**。
2. **`List.contains("...")` 不是子串匹配**。`Trace` 每一行前面带毫秒时间戳，
   用 `contains` 找 `conn.readOnly=false` 永远等不到；要 `stream().anyMatch(l -> l.contains(...))`。

> 封板表最后留了一行 `[TODO]`：**readOnly 只对 H2 成立，换 MySQL 必须重跑 S7**。
> 它不是断言，是提醒 —— 写成一条绿色结论，下一个人换库就会当通用规律用。

## 八、这一周的坑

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
6. **`DriverManagerDataSource` 上看不到「还原」**：事务一结束连接就被关了，再读级别的报错是
   `The object is already closed`（90007）。要看「同一条连接被改了又改回来」，必须换
   `SingleConnectionDataSource(raw, true)` —— 它交出的是「关不掉」的代理。
7. **`AnnotationConfigApplicationContext(TxCfg.class, ...)` 之后不要再 `refresh()`**：
   带类参数的构造器已经刷过一次，`GenericApplicationContext` 只允许一次。改成无参构造 + `register` + `refresh`。
8. **快照里不要留 CGLIB 的哈希类名**（`$$EnhancerBySpringCGLIB$$dc7de0f0`）：每次运行都变。
   要证明「这是个 CGLIB 代理」，打印 `AopUtils.isCglibProxy(svc)` 的布尔值就够了。
9. **`40001` 的文案是 `Deadlock detected`，但这不是死锁**：H2 把「并发写冲突」也归进这一族错误码。
   判断以错误码 + 「事务已被回滚」为准，别照着字面翻译去查死锁。
10. **造异常场景，初始值必须贴边界**：写偏斜第一版用两行各 1000，各扣 150 之后总额 1700，
    离 0 还远，四个级别全打「被挡住」—— 缺陷发生了也看不出来。改成各 100 才复现。

11. **两套时钟混在一张时间线上会造假顺序**：第一版让 `SavepointMeter` 用自己的 `t0`，
    结果快照里出现「`outer catch` 打在 `releaseSavepoint` 之前」的怪事 —— 跨两条时钟比大小没有意义。
    改成两边都写 `Trace` 的同一条线之后，顺序才和源码一致。
12. **表格里不要放中文标签**：`%-30s` 按字符数补空格，一个汉字占两格，八行全歪。
    汇总表改用 ASCII 标签（`S1 NESTED inner-fail`），中文留在上面正文里。
13. **`nestedTransactionAllowed` 的默认值要看子类**：抽象基类是 `false`，`DataSourceTransactionManager`
    构造器里改成了 `true`。查一个「默认值」时，先确认手上有的是哪个类 —— 只看父类会得出相反结论。
14. **`autocommit=true` 时没有 `commit()` 调用，但数据已经落地**：S6c 的 `commit` 计数是 0，
    库里却有 46。用「commit 次数」判断「有没有写入」是错的。
15. **`findTransactionAttribute` 不是「只看当前方法」**：它顺着重写链和接口往上找。
    我按「只看当前方法」写预期，17 行里 5 行当场 NG —— 这是本月第六次「断言先于实测」，
    而且这次连源码都读过了，还是读漏了 `includeInterfaces` 那个参数。
16. **两个靶子共用了一个「其实带注解」的父类**：I 段和 P4 第一版都拿 `Base`（方法上有注解）当父类，
    测出来自然是 `REQUIRED`，看起来像「类级注解生效了」。**造对照组的父类必须真的一个注解都没有**，
    否则测的是别的变量。
17. **`getBean(接口.class)` 在代理上是按「代理实现的接口列表」匹配的**：P6 第一版拿
    `IfaceApi`（`pay(int)`）去取 `ImplClassReadOnly`（实现的是 `Api`，`pay()`），
    报 `NoSuchBeanDefinitionException`，原因是两个接口根本不是同一个。**靶子和取 Bean 用的类型要成对写**。
18. **`readOnly` 的效果依库而定**：H2 2.2.224 收下 `setReadOnly(true)` 既不抛也不记，写也不拦。
    这一周所有关于 `readOnly` 的结论都只对 H2 成立，换库必须重测。

## 九、待办

- [x] **Day 2：事务隔离**（2026-12-02）—— 四级别 × 五现象跑出矩阵，顺带把 `isolation` 的落点钉到源码行号
- [x] **Day 3：`PROPAGATION_NESTED`（savepoint）**（2026-12-03）—— 八段实验 + 两块电表，
      把「内层提交 = releaseSavepoint」「内层回滚 = rollback(savepoint)」钉到源码行号
- [x] **Day 4：`@Transactional` 打在类上 / 接口上 / 父类方法上**的三种读法（2026-12-04）——
      17 行查找规则全部对撞源码，其中 5 行推翻了「写在实现类上才算」「子类重写就失效」两条流传说法
- [x] **Day 5：W07 封板**（2026-12-07）—— `day5/BoardCheck` 60 条断言，60/60；
      `readOnly` 那条单独标了「换 MySQL 待复验」
