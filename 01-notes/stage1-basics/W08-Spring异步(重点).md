# W08 · Spring 异步 ⭐ 重点周

> **第一阶段 · 打基础（W01–W12）** ｜ 预计投入 ≈ 7 小时（每天 60 分钟）
> 状态：🟩 已封板（Day 3 完成 12-10；七格里勾了六格，最后一格留给真实项目）　｜　开始日期：2026-12-07　｜　完成日期：2026-12-10

> 💡 研究场景：Controller → 事务 → @Async → 任务执行 → 失败日志。自己验证：为什么事务不会简单地「跨线程继承」？

---

## 一、本周知识点

- [x] @Async
- [x] 线程池
- [x] 代理
- [x] 异步事务
- [x] 事务边界
- [x] 为什么事务不跨线程继承
- [ ] 接入自己的项目（Day 3 给了清单和判断标准，真工程还没接 —— 这一格不硬勾）

> Day 1（12-07）勾前三格。`@Async` / 线程池 / 代理 三格是同一条链上的三个位置：
> **后处理器装不装**（代理）→ **拦截器进不进**（代理）→ **活交给谁**（线程池）。
> Day 2（12-09）勾中间三格：用真库量了「事务到底跟没跟过去」，三种接法各一个读数。
> Day 3（12-10）补最后一条原理（上下文为什么过不去），并把七条结论压成 20 条断言；
> 最后一格「接入自己的项目」本机没有真实工程，只写了清单，**不硬勾**。
>
> **第一格 `@Async`**：它和 `@Transactional` 走的是同一条机制，只换了两个零件 ——
> 事务那边是 `TransactionInterceptor` + 属性源，异步这边是 `AsyncExecutionInterceptor` + 一个切点
> （`AsyncAnnotationAdvisor:162-176`，类级与方法级各一个 `AnnotationMatchingPointcut`）。
> 检验方式：不开 `@EnableAsync` 时 `proxy=false`、方法体在 main 线程跑，注解退化成注释。
>
> **第二格 `线程池`**：不指定 executor 时，Spring 找的是「容器里唯一的 `TaskExecutor`」，
> 找不到就找名叫 `taskExecutor` 的 Bean，再找不到就 `new SimpleAsyncTaskExecutor()`
> （`AsyncExecutionInterceptor:158`）—— **一个任务一条线程，跑完就死，没有池**。
> 这一格真正的坑不是「默认是谁」，而是**配了池却没用上**（多个执行器又没标 `@Primary` 时静默回落）。

## 二、核心问题（能用自己的话脱稿讲出来，才算学会）

1.
2.
3.

## 三、代码 / 实验

- 代码目录：`02-code/stage1-basics/w08-spring-async/`
- 本周动手内容：

```text
Day 1（已完成 12-07）  工具链：从 .gitkeep 建工程；lib/ 直接沿用 W07 的 11 个 jar，本周无新增
                       AsyncShapes：四种形态 + 三读数汇总表
                         A 没开 @EnableAsync（容器里没有那个后处理器）
                         B 外部调用（对照组：调用即返回，活干在别的线程）
                         C 同类内部调用 this.fast()（外面是代理，里面是真身）
                         D final 方法 + @Async（拦截器没地方挂，且跑在 CGLIB 空壳上）
                         + measure()：一次调用同时抄 proxy / callMs / doneAtCall / 方法体线程
                         + warmup()：先把冷启动那 100ms 挤出去，否则「调用即返回」测不出来
                       DefaultExecutor：四组容器 × 8 个任务，看线程名与线程数
                          A 没有 TaskExecutor bean        → SimpleAsyncTaskExecutor-1..8，死后为 0
                          B 唯一 TaskExecutor（2 线程）    → biz-1 / biz-2，常驻 2 条
                          C 两个都没叫 taskExecutor        → 静默回落上面那种 + 一句 INFO
                          D 两个 + 一个 @Primary           → pri-1 / pri-2
                       + app/Job：被测对象，故意不实现接口（只能 CGLIB，才能演示 final 失效）
                       + support/Beat：一条时间线 + 线程名 + 按显示宽度补空格的 pad()
Day 2（已完成 12-09）  无新增依赖；开真库（H2 asyncdb），事务电表改成「记线程名」
                       AsyncTx：三种接法一张表
                         A 事务中间发异步（外层随后失败）→ 异步 active=false、回滚带不走它
                         B 提交后（afterCommit）再发      → 异步能读到已提交数据
                         C 异步方法自己带 @Transactional   → begin/commit 都落在 async-1 上
                       AsyncErrors：void 的异常三个去向
                         E1 void       → SimpleAsyncUncaughtExceptionHandler 一条 ERROR
                         E2 Future     → get() 抛 ExecutionException（cause 是原始异常）
                         E3 自带事务   → 回滚发生在子线程，402 不在库里
                       + app/OrderService：发起方，三个时机各一个方法
                       + app/AsyncWorker：被测对象，进来先抄四个读数（线程/active/事务名/绑定连接）
                       + support/{AppCfg,Db,TxMeter,ConnTag,Reading}
Day 3（已完成 12-10）  lib/ 11 → 12 个 jar：新增 spring-web-5.3.39（RequestContextHolder 在它里面）
                       ContextProbe：上下文过不过得去（三种变量，三张读数）
                         A 普通 ThreadLocal      → 异步读到 null；子线程自己 set 又读得到
                         B InheritableThreadLocal → 建线程时抄一次；池复用后读到上一条任务的脏值
                         C RequestContextHolder   → 默认 null；改 inheritable 也只在建线程那一刻有效；
                                                    TaskDecorator 才稳（提交时抓、执行时放、跑完清）
                       AsyncBoard：20 条断言（FAIL 即 exit=1）
                         S1 四种形态 4 / S2 默认执行器 4 / S3 事务边界 6 / S4 异常去向 3 / S5 上下文 3
                       + app/CtxJob：三个变量各一个读法，返回「值 + 线程名」
                       + support/{CtxCfg,FreshCfg,DecoCfg,ReqAttrs,Read}
```

**实测快照**：`day1-result.txt`（91 行，两个入口）+ `day2-result.txt`（108 行，两个入口）
+ `day3-result.txt`（221 行，`ContextProbe` + 20/20 断言）
**源码对照**：`day1-spring-source.txt`（8 段：切点 / 拦截器入口 / 兜底 `new` / executor 缓存 /
　　　　　　　查找三步 / `doSubmit` 分三种返回类型 / `SimpleAsyncTaskExecutor.doExecute` / 线程命名）
+ `day3-spring-source.txt`（9 段：`RequestContextHolder` 两个 holder / set 与 get 的先后 / `TaskDecorator` /
`ThreadPoolTaskExecutor` 的装饰点 / 两条提交路径 / JDK 的 `Thread` 构造器 + `createInheritedMap` + `childValue`）

### Day 1 · 2026-12-07（周一）· 「`@Async` 凭什么生效，又凭什么不生效」

> 12-04 → 12-07 隔一个周末，按里程碑制的口径不补课。
> 今天不学用法，只回答一个问题：这个注解在哪一刻起作用、在哪一刻已经来不及了。

| 时间 | 做什么 | 产出 |
| -: | :--- | :--- |
| 10 分钟 | 复述 W07：四段链 + 三个 0 次 + `readOnly` 口径 | 口头过 |
| 15 分钟 | 从 `.gitkeep` 建 `w08-spring-async/`（`lib/` 沿 11 个 jar） | 工程骨架 + `run.sh` |
| 25 分钟 | 先证「不生效」：没开 `@EnableAsync` / 自调用 / `final` 各配对照 | `day1/AsyncShapes` |
| 10 分钟 | 查默认 executor：打印线程名、数不同线程数、数存活线程 | `day1/DefaultExecutor` |
| 5 分钟 | 快照 + 笔记 + `today.md` | 五份文件 |

#### 1. 先给结论：它和 `@Transactional` 是同一条链，只换了两个零件

W06 讲过代理是怎么套上的（`wrapIfNecessary:328`），W07 讲过拦截器进去之后怎么决定滚不滚。
异步把这两步照抄了一遍：

| | 事务 | 异步 |
| :--- | :--- | :--- |
| 谁来装后处理器 | `@EnableTransactionManagement` | `@EnableAsync` |
| 后处理器造什么 | `TransactionInterceptor` + 属性源 | `AsyncExecutionInterceptor` + 切点 |
| 切点长什么样 | 按注解匹配方法 | 类级 + 方法级两个 `AnnotationMatchingPointcut`（`AsyncAnnotationAdvisor:165-166`） |
| 拦截器做什么 | 开事务 / 提交 / 回滚 | **把这次调用打包成 `Callable` 交给 executor**（`AsyncExecutionInterceptor:113-129`） |

所以 W07 的排查顺序可以直接搬过来：**先看 Bean 是不是代理，再看方法能不能被覆写，最后才看业务。**

#### 2. 判据只有三个，一个都不能少

| 判据 | 怎么看 | 能测出什么 |
| :--- | :--- | :--- |
| 引用是不是代理 | `AopUtils.isAopProxy(bean)` | 容器压根没装后处理器（`@EnableAsync` 忘了写） |
| 调用方多久拿到控制权 | `callMs`：≈0 还是 ≈300 | 活有没有被交出去 |
| 方法体在哪个线程 | 方法体里 `Thread.currentThread().getName()` | **唯一不会说谎的判据** |

前两个都写着「异步成功」，第三个才拆穿：`final` 方法的 `callMs=1ms`、`isDone=true`，
看着比真异步还干净 —— 它是空壳上的 `sleep(0)`。**耗时能被骗，线程名不会。**
（W04 量线程池时也是这个口感：时间看着对，线程名不对，那结论就一定是错的。）

#### 3. 四种形态

```text
case          proxy    callMs   done?   方法体线程                判定
A no-enable   false    322      true    main                      同步跑完（没换线程）
B external    true     0        false   SimpleAsyncTaskExecutor-2 真异步（换了线程）
C self-call   true     314      true    main                      同步跑完（没换线程）
D final       true     1        true    main                      同步跑完（没换线程）
```

**A · 没开 `@EnableAsync`**：注解还在类上，但容器里没有那个后处理器，Bean 就是普通对象。
`proxy=false` 是最早能看出来的一格 —— 比看日志快得多。

**B · 外部调用（对照）**：调用方 0ms 拿到 `Future`，`isDone=false`；
方法体在 `SimpleAsyncTaskExecutor-2` 上睡了 300ms。两句话要一起看：
`callMs≈0` 说明调用方没等，`isDone=false` 说明活真的还没干完。少一个都可能误判。

**C · 同类内部调用**：`this.fast()` 落在真身上。方法体里打了一句
`AopUtils.isAopProxy(this)` = **false** —— 同一个对象，外面拿的是代理，里面看到的是真身。
这个对照比背十遍「自调用不走代理」都实在。

**D · `final` 方法**：CGLIB 靠「生成子类 + 覆写」工作，final 覆写不了，拦截器没地方挂。
而且它跑在 Objenesis 造的空壳上，构造器没跑，`this.cost` 读到 **0** —— 所以「睡 0ms」冒充成了「异步生效」。
这是 W07 那条坑的第二次出场：**final 方法在 CGLIB 下是在空壳上跑的**，读字段一律是默认值。

四种形态断的位置各不相同，症状却都是「没异步」：

| 形态 | 断在哪一层 | 读数特征 |
| :--- | :--- | :--- |
| A 没开 `@EnableAsync` | 容器 | `proxy=false` |
| B 自调用 | 引用 | `proxy=true` 但 `callMs≈300`、线程是 main |
| D final | 方法 | `proxy=true`、`callMs≈0`，线程仍是 main（空壳骗人） |

#### 4. 默认执行器：文档没说错，坑在「配了不等于用了」

四组容器，每组 8 个任务，每个睡 120ms：

| 容器里有什么 | 用到的线程 | 结束时还活着 | 结论 |
| :--- | :--- | --: | :--- |
| 没有 `TaskExecutor` | `SimpleAsyncTaskExecutor-1..8`（8 个不同线程） | 0 | 无池，一任务一线程，跑完就死 |
| 一个 `ThreadPoolTaskExecutor`（2 线程，前缀 `biz-`） | `biz-1`、`biz-2` | 2 | 复用，8 个任务分 4 批 |
| 两个 `TaskExecutor`，都没叫 `taskExecutor`、也没 `@Primary` | `SimpleAsyncTaskExecutor-1..8` | 0 | **静默回落**，配的池一个都没用上 |
| 两个 + 一个 `@Primary` | `pri-1`、`pri-2` | 2 | 用 Primary 那个 |

第三行是今天最值钱的一条：**配了池，不等于池被用上了。**
它只在日志里留一句 INFO（`AsyncExecutionAspectSupport:256-257`：
「More than one TaskExecutor bean found… none is named 'taskExecutor'」），然后安心去 new 线程。
从数字上看甚至更快（153ms vs 577ms），因为压根没限流 —— **拿速度当证据会得出完全相反的结论**。

查找顺序在 `AsyncExecutionAspectSupport:227-263` 三行里写完了：
`getBean(TaskExecutor.class)`（:233）→ 失败就 `getBean("taskExecutor", Executor.class)`（:239）→ 还失败就返回 null，
由 `AsyncExecutionInterceptor:158` 兜底 `new SimpleAsyncTaskExecutor()`。

顺便确认了两件小事：

1. 默认确实是 `SimpleAsyncTaskExecutor`，**线程名就是类型证据** ——
   名字是「类短名 + 递增序号」（`CustomizableThreadCreator:173-174`），
   所以看到 `SimpleAsyncTaskExecutor-7` 就知道是谁在干活，不用反射偷字段。
2. executor 每个拦截器只有一个实例并缓存（`AsyncExecutionAspectSupport:164` + `:106` 的 `SingletonSupplier`），
   所以序号跨调用连续 —— B 段线程号是 `-2` 而不是 `-1`，因为 warmup 先占掉了 1 号。

#### 5. 和 W04 的 `commonPool` 摆在一起

W04 量过 `CompletableFuture` 不指定 executor 时用的是 `ForkJoinPool.commonPool()`：
并行度 = CPU 核数 - 1，线程名以 `ForkJoinPool.commonPool-worker-` 开头，池子共享、线程常驻。
`@Async` 的默认完全相反：**不共享、不池化、线程数没有上限**。同样是「异步」，默认值一个抠一个放。

这也解释了为什么线上该显式配：`SimpleAsyncTaskExecutor` 没有上限，
一个循环里 `for (int i = 0; i < 10000; i++) service.asyncJob(i)` 就是 10000 条线程，
轻则线程创建把 CPU 吃满，重则 `OutOfMemoryError: unable to create native thread`。

#### 6. 线上怎么按顺序查

1. `AopUtils.isAopProxy(bean)` —— false 就别往下查了，先找 `@EnableAsync` 在不在。
2. 方法是不是 `public`、是不是 `final`、是不是从 `this` 调进来的 —— 这三个是「代理在但进不去」。
3. 线程名 —— 前缀是 `SimpleAsyncTaskExecutor` 就该警觉：池没生效，或者压根没配。
4. 最后才看业务和事务。**前三步没走完，讨论事务边界是没有意义的。**

---

### Day 2 · 2026-12-09（周三）· 「线程换了，原来那些东西还在不在」

> 12-07 → 12-09 隔一天（12-08 是周一的时间盒，没排），按里程碑制不补课。
> Day 1 证明「活真的换了个线程」，今天量代价：事务和连接都绑在线程上，换线程就是换了一份。

| 时间 | 做什么 | 产出 |
| -: | :--- | :--- |
| 10 分钟 | 复述 Day 1：三个判据 + 查找链三个岔口 | 口头过 |
| 25 分钟 | 开真库量「异步里的事务在不在」，电表改成记线程名 | `day2/AsyncTx`（A 段） |
| 15 分钟 | 三种接法对照：事务中间发 / 提交后发 / 异步自带事务 | 同上（B、C 段） |
| 10 分钟 | `void` 的异常去哪了：handler vs `Future.get()` vs 回滚 | `day2/AsyncErrors` |

#### 1. 判据从三个变成四个

| 判据 | 怎么看 | 能测出什么 |
| :--- | :--- | :--- |
| 方法体在哪个线程 | `Thread.currentThread().getName()` | 换没换线程（唯一不会说谎的） |
| 脚下有没有事务 | `isActualTransactionActive()` | 当前线程的 `ThreadLocal` 里有没有事务 |
| 事务叫什么名 | `getCurrentTransactionName()` | 有事务时是「类名.方法名」，能反查是不是自己那个 |
| 绑的是哪条连接 | `getResource(dataSource)` → `conn#N` | `active=true` 但连接不是同一条，那是**另一个事务** |

第四项是今天加的。只看 `active` 会把「异步方法自己开的事务」误读成「外层事务跟过来了」——
C 段就是这么被拆穿的：`active=true`、事务名是 `…AsyncWorker.ownTx`，不是外层那个 `…OrderService.placeThenAsync`。

#### 2. 三种接法，一张表

```text
接法              异步里 active  begin 线程   commit 线程  rollback 线程  账本
A 事务中间发      false          main         -            main           [1, 2, 201]
B 提交后再发      false          main         main         -              [1, 2, 102, 202]
C 异步自带事务    true           async-1      async-1      -              [1, 2, 301]
```

两句话读完：

1. A / B 两行：异步里 `active=false`、绑定连接 `null`，`begin`/`commit` 全在 `main` 上 ——
   事务根本没跟过去。异步写的那行是「自己开 `conn#2` + 自动提交」，外层回滚带不走。
2. C 行：`begin` 和 `commit` 都落在 `async-1` 上 —— 事务是真的，只是换了个线程开。

#### 3. A 段：子线程看不见未提交的那行

外层在 `conn#1` 上写 101，本连接能看到 3 行（2 条底数 + 自己那条）；
子线程 `async-1` 拿到的是 `conn#2`，读出来是 `[1, 2]` —— **101 它根本看不见**。
这不是隔离级别的功劳，是「两条不同的连接」的直接结果。

然后把子线程的 201 写进库并提交，外层再抛异常回滚：
账本变成 `[1, 2, 201]` —— 101 没了，201 还在。**这就是线上「回滚了但多一条数据」的来源。**

#### 4. B 段：`afterCommit` 是「不可能再回滚」的时点

在 `afterCommit` 回调里读库，已经能看到 102；此时发异步，异步再写 202，也没人能回滚它。
发消息、发异步任务就该放这儿 —— 这是唯一能保证「消息发出去，数据一定在」的位置。

**但这里有个读数陷阱**：`afterCommit` 里 `isActualTransactionActive()` 打出来还是 `true`。
因为资源清理（`cleanupAfterCompletion`）排在回调**之后**。
单看这个布尔值会以为「事务还开着」，得配合「已经能读到 102」一起看。
今天第二次栽在「读数对、含义错」，都是靠再加一个读数拆开的。

#### 5. C 段：两个注解写在一个方法上，事务是真的

调用方 `active=false`（本来就没事务）；异步进来 `active=true`、
事务名 `…AsyncWorker.ownTx`、绑定连接就是自己写入的那条 `conn#5`，写之前能看到自己没提交的行（2 行底数）。

顺序问题在源码里写得很直白：

- `AsyncAnnotationBeanPostProcessor` 的构造器：`setBeforeExistingAdvisors(true)`（`:91-93`）；
- 基类据此把异步 advisor 插到链**第 0 位**：`advised.addAdvisor(0, this.advisor)`（`AbstractAdvisingBeanPostProcessor:76-77`）。

所以调用顺序是「先换线程，再开事务」。反过来如果异步在内层，事务会在 `main` 上开、
子线程里只有一个空壳 —— 那才是「事务真的没了」。
**这条结论不靠背，靠 begin 那行的线程名。**

#### 6. `void` 的异常三个去向

| 返回类型 | 异常去哪 | 数据结果 |
| :--- | :--- | :--- |
| `void` | `SimpleAsyncUncaughtExceptionHandler` 打一条 ERROR（catch 在 `AsyncExecutionInterceptor:123-125`） | 没有事务 → 已写的那行留在库里，调用方无感 |
| `Future` | 塞进 FutureTask，`get()` 抛 `ExecutionException`，cause 才是原始异常 | 同上；**不 get 就永远没人知道** |
| `Future` + `@Transactional` | 同上 | 回滚在子线程发生（`begin`/`rollback` 都在 `async-1`），402 不在库里 |

栈上能对上：`lambda$invoke$0(AsyncExecutionInterceptor.java:115)` 是 `invocation.proceed()` 那行**调用点**，
`:123-125` 的 `catch (Throwable)` 才把异常交给 handler —— 从那一刻起就没人接了。

#### 7. 为什么事务不能「跨线程继承」

`TransactionSynchronizationManager` 的上下文全是 `ThreadLocal`：连接、事务名、`readOnly` 标记、同步器列表。
`ThreadLocal` 的语义就是「每条线程一份」，新线程第一次 `get()` 拿到初始值 `null` ——
不是「被清空了」，是**从来没设过**。

所以「异步里没有事务」不是 Spring 的疏忽，是线程模型的直接结果。要跨线程只有三条路：
`TaskDecorator` 显式复制上下文 / 事务提交后再发（B 段）/ 异步自己开事务（C 段）。没有第四条。

---

### Day 3 · 2026-12-10（周四）· 收尾：七条结论压成 20 条断言

> 12-09 → 12-10 是连着两天，不涉及补课。前两天都在「看输出下结论」，
> 今天反过来：先写期望值，再让程序指出哪条不成立。

| 时间 | 做什么 | 产出 |
| -: | :--- | :--- |
| 10 分钟 | 复述 Day 1 / Day 2 的七条结论，逐条问「能不能写成断言」 | 口头过 |
| 20 分钟 | 补上下文的量化：普通 ThreadLocal / 可继承的 / 请求上下文 / `TaskDecorator` | `day3/ContextProbe` |
| 25 分钟 | 写 20 条断言：形态 4 / 执行器 4 / 事务 6 / 异常 3 / 上下文 3 | `day3/AsyncBoard` |
| 5 分钟 | 快照、笔记、题库 +2、`PROGRESS` 改 8/48、开 W09 | 六份文件 |

#### 1. 先说为什么值得补这一块

Day 2 讲的是「事务过不去」，但事务只是**一个** `ThreadLocal`。真正让人踩坑的是这句话被说成特例：
「`@Async` 里拿不到事务」听起来像是框架的毛病，实际上同一个原因会让**所有**线程本地的东西一起消失 ——
`SecurityContext`、MDC 里的 traceId、`RequestContextHolder`、自己写的 `ThreadLocal` 缓存，全一样。

所以今天把「上下文」单独拿出来量一遍，把「特例」还原成「定义」。

#### 2. 三种变量，三种命运

```text
变量                    新线程刚建就写     池复用之后        能不能靠它传上下文
ThreadLocal             null               null              不能
InheritableThreadLocal  建线程那一刻的值   上一条任务的脏值  不能，而且更危险
RequestContextHolder    null               null              不能（要配 TaskDecorator）
```

三条读数的来历：

- **A 段**：main 上 `PLAIN.set("订单#42")`，同线程读得到，异步线程读到 `null`；
  接着在异步线程里自己 `set` 一次，又读得到 —— **null 不是「被清空」，是这条线程从来没设过**。
  这个对照很关键：不然后面所有「为什么会丢」都容易被理解成「值被抹了」。
- **B 段**（纯 Java，不拉 Spring）：`InheritableThreadLocal` 在**新建线程**时能抄到（`B1` 读到 `main-v1`），
  但池线程**先建好再 set** 就抄不到（`B2` 读到 `null`）；
  更麻烦的是 `B3`：池里第一个任务在 `task-1` 时建线程，main 后来改成 `task-2`，
  第二个任务读到的还是 **`task-1`** —— 脏值。
  这比 `null` 危险：`null` 会当场报错，脏值会安静地把 A 用户的 traceId 写进 B 用户的日志。
- **C 段**（`RequestContextHolder`，今天新下了 `spring-web`）：
  默认那个 holder 是 `NamedThreadLocal`（`RequestContextHolder.java:50-51`），子线程读 `null`；
  改成 `setRequestAttributes(attrs, true)` 会走 `NamedInheritableThreadLocal`（`:53-54`），
  但**池线程已经建好了**照样读不到（`C2`）—— 只有「线程还没建」时能抄到（`C3`，换成 `fresh-1` 才看清是另一条线程）；
  真正稳定的是 `TaskDecorator`（`C4`，读到 `req-45`，第二次跑也不串味）。

一句话：**继承是「建线程那一刻」的一次性动作，而线程池的线程是复用的。**
所以「用 `InheritableThreadLocal` 自动继承」在池化场景下等于随机数。

#### 3. `TaskDecorator` 为什么能成，代价是什么

能成的原因在源码里只有一处：`ThreadPoolTaskExecutor.initializeExecutor:252-272` 里，
造 `ThreadPoolExecutor` 时把 `execute()` 覆写了 —— 先 `taskDecorator.decorate(command)`，再 `super.execute(decorated)`。
`decorate()` 是在**提交任务的那条线程**上跑的，所以它能顺手抓住 main 身上的上下文；
包装后的 `Runnable` 在**工作线程**里执行，负责「放进去、跑、清干净」。

代价是这三步都得自己写：

1. **抓**：`decorate()` 里读 `RequestContextHolder.getRequestAttributes()`；
2. **放**：包装体开头 `setRequestAttributes(captured)`；
3. **清**：`finally` 里 `resetRequestAttributes()` —— 少这一步，池子一复用就把这次请求的 traceId 留给下一个任务，
   正好复现上面 `B3` 那个脏值。

顺带记一条：`submit()` 最后也走 `execute()`（`ThreadPoolTaskExecutor.java:376`），
所以 `@Async` 返回 `Future` 的写法同样会被装饰，不用为了「装饰器没生效」再换返回类型。

#### 4. 20 条断言怎么分段

写断言不是为了「再跑一遍输出」，而是把「我记得」换成「不成立就 `exit=1`」。五段：

| 段 | 条数 | 断什么 | 判据 |
| :--- | --: | :--- | :--- |
| S1 四种形态 | 4 | 没开 `@EnableAsync` / 外部调用 / 自调用 / `final` | `isAopProxy` + **方法体线程名** |
| S2 默认执行器 | 4 | 无 executor / 唯一池 / 两池无 `@Primary` / 两池有 `@Primary` | 线程名前缀 + 不同线程数 + 存活数 |
| S3 事务边界 | 6 | `active` / 绑定连接 / 账本里谁在谁不在 / `begin`·`commit` 的线程名 | 四个读数 + 库里的 id |
| S4 异常去向 | 3 | `void` / `Future` / `Future` + 自带事务 | 有没有异常回到调用方 + 库里那行在不在 |
| S5 上下文 | 3 | 普通 `ThreadLocal` / 请求上下文 / `TaskDecorator` | 值 + 对照 |

`S1-4` 有个小设计值得记：这一格把 `cost` 设成 **300ms**。
如果 `final` 方法真被异步了，调用当场就不该完成；实测 `doneAtCall=true`、方法体在 `main`，
说明它跑在 CGLIB 空壳上、`this.cost` 是 0，于是「睡 0 毫秒」冒充了异步。
换了写法（不设大 `cost`）这一格就永远绿，什么都证明不了 —— **对照要贴着结论设计**。

#### 5. 接入自己的项目：三件事，一张清单

真工程还没接（本机没有），但判断标准已经能写死：

1. **先确认池生效**：容器里 `TaskExecutor` 只能有一个候选，或者把它命名成 `taskExecutor` / 标 `@Primary`。
   否则静默回落 `SimpleAsyncTaskExecutor`（Day 1 的 C 组，8 任务 8 线程），
   日志里只有一句 INFO，线上表现为「线程数抖动」。
2. **再确认上下文**：需要 traceId / 登录信息的地方，`TaskDecorator` 搬过去，`finally` 里清掉。
   不要在业务方法里 `ThreadLocal.get()` 之后判空兜底 —— 那是把「没搬」当成「没有」。
3. **最后确认事务**：要先提交再发（`afterCommit`），或者让异步方法自己带 `@Transactional`。
   绝不允许「事务里直接发、指望它跟着回滚」—— 账本会是 `[1, 2, 201]`（Day 2 A 段）。

清单可以直接当 `code review` 的三问：**池生效了吗 / 上下文搬了吗 / 事务谁开**。

---

## 四、踩坑与 Bug 复盘

| 现象 | 原因 | 排查过程 | 解决 | 底层原理 |
| :--- | :--- | :--- | :--- | :--- |
| 第一次测「调用即返回」得到 `callMs=105ms` | 第一次调用要建拦截器、建线程、加载一堆类 | 加了 warmup 再测，降到 0ms | 计时前先跑一遍不记账 | 冷启动成本不能算进「调用耗时」，否则「异步」看起来像「慢」 |
| `final` 方法 `callMs=1ms`、`isDone=true`，像是异步成功了 | 跑在 CGLIB 空壳上，`this.cost` 读到默认值 0 | 方法体里把 `this.cost` 打出来，看到 0 | 判据改成「方法体在哪个线程」 | CGLIB 覆写不了 final → 拦截器装不上；空壳上构造器没跑，字段全默认值 |
| 没开 `@EnableAsync` 时 `callMs≈330`，不是 300 | Windows 的 sleep 精度约 15.6ms，300ms 常睡成 310~330 | 连跑两次都是 310~330 | 只比「≈0 vs ≈300」这个量级 | 拿标称值去扣「异步开销」是自欺；毫秒级结论必须做多轮 |
| 两个 `TaskExecutor` 的容器里，8 个任务开了 8 条新线程 | `getBean(TaskExecutor.class)` 抛 `NoUniqueBeanDefinition`，找 `taskExecutor` 也失败 → 回落 | 线程名不是 `aaa-/bbb-` 而是 `SimpleAsyncTaskExecutor-` | 多执行器必须 `@Primary` 或把其中一个起名 `taskExecutor` | 查找顺序写死在 `:233/:239`，回落是静默的，只有一句 INFO |
| `@EnableAsync` 写了但容器里没有执行器，8 个任务反而比 2 线程池「快」 | 无池无上限，8 条线程并行；池只有 2 条要分 4 批 | 152ms vs 577ms | 结论按「线程数」下，不按「耗时」下 | 速度差的方向和「配置生效」的方向可以完全相反 |
| Day 2：`afterCommit` 里 `isActualTransactionActive()` 打出 `true`，看着像「事务还开着」 | 资源清理 `cleanupAfterCompletion` 排在回调之后 | 同时看「库里已经能读到 102」才发现事务其实已提交 | 结论写「提交之后」，不写「事务结束之后」 | 一个布尔值只回答「ThreadLocal 还在不在」，不回答「事务有没有提交」 |
| Day 2：`conn@1a2b3c` 这种打印没法写进笔记 | identityHashCode 每次跑都变 | 第一遍生成快照时就发现对不上 | 加了 `ConnTag`，统一发 `conn#1/conn#2` | 快照里只留可复述的读数（同 `$ProxyN`、`$$<hash>` 那条纪律） |
| Day 2：用 `CountDownLatch` 等 `void` 异步方法，结果日志还没打出来就去查库了 | `countDown` 在 `finally` 里，异常还没交给 handler 就先放了行 | 库里那行已经在，但 ERROR 日志晚了几十毫秒才出现 | 明确它是「发令枪」不是「完成信号」，后面补 400ms 再读日志 | `void` 方法没有完成信号，任何「等它跑完」都是近似 |
| Day 3：初版 B2 / B3 都读到 `main-v1`，看着像「继承一直生效」 | B1 那段用完没 `remove()`，池线程在 warmup 提交的那一刻就抄走了 `main-v1` | 把「池线程什么时候建」单独打一行才看出来 | 每段之前 `remove()`，B2 用先建池的顺序，B3 换一个全新的池 | 静态 / 线程级变量不归零，后一段就替前一段付账（老毛病第 N 次） |
| Day 3：`read()` 一开始打的是 `Beat.who()`，每一行都显示 `main` | 打的是「打印结果的那条线程」，不是「读变量的那条线程」 | 输出和结论明显对不上（异步里怎么会是 main） | 让被调方把「值 + 线程名」一起返回（`Read`） | 读数必须和结论来自同一处，中间不能换人转述 |
| Day 3：封板首跑就 20/20，反而更该怀疑 S1-4 写松了 | `final` 那格如果不把 `cost` 设大，无论同不同步都是绿的 | 把 `cost` 设成 300ms 之后再跑，仍然 `doneAtCall=true` | 保留 `cost=300` 当对照 | 断言要「有可能失败」才算证据，永远绿的断言只是装饰 |

## 五、面试会怎么问

- `@Async` 为什么在同类方法里调用不生效？—— 注解只被代理看见；`this.xxx()` 落在真身上，
  拦截器根本没进，方法体在原线程跑完（实测 `callMs≈300`、线程是 main）。
- 怎么判断一个 `@Async` 方法到底异步了没有？—— **看方法体在哪个线程**。
  耗时可以被 `sleep(0)`、被空壳、被冷启动骗过去；线程名不会。
- `@Async` 和 `@Transactional` 一起用，事务还在吗？—— 不在。事务是挂在**当前线程**连接上的，
  异步把活扔到另一个线程，那边 `TransactionSynchronizationManager` 是空的。
  所以「异步方法里写库」等于**没有事务**，除非在外层先提交再异步（Day 2 会用真库量）。
- `final` 方法上加 `@Async` 会怎样？—— 不报错、不打日志、不生效。
  更麻烦的是它跑在 CGLIB 空壳上，读注入字段全是 null/0，可能直接 NPE 或悄悄算错。
- 不指定 executor 时用的是什么？—— `SimpleAsyncTaskExecutor`，**一个任务一条新线程，没有池**。
  线程名形如 `SimpleAsyncTaskExecutor-7`，跑完就死。
- 那配了 `ThreadPoolTaskExecutor` 就一定生效吗？—— **不一定**。容器里有多个 `TaskExecutor` 又没标
  `@Primary`、也没一个叫 `taskExecutor` 时，Spring 会静默回落到 `SimpleAsyncTaskExecutor`，
  只留一句 INFO。线上表现为「线程数抖动、线程名不对」。
- 默认执行器查找顺序是什么？—— 唯一 `TaskExecutor` Bean → 名为 `taskExecutor` 的 `Executor` Bean →
  `new SimpleAsyncTaskExecutor()`（`AsyncExecutionAspectSupport:227-263` / `AsyncExecutionInterceptor:158`）。
- `@Async` 方法的返回值能是什么？—— `void` 或 `Future`（含 `CompletableFuture`、`ListenableFuture`）。
  返回 `void` 时异常不会传回调用方，只能靠 `AsyncUncaughtExceptionHandler` 记日志；
  返回 `Future` 时 `doSubmit` 走 `executor.submit`，异常随 `Future.get()` 一起抛出。
- 为什么线上要给异步单独配池？—— 默认无上限。一个万次循环就是一万条线程，
  轻则 CPU 被线程创建吃满，重则 `unable to create native thread`。
- 异步方法里 `ThreadLocal` 还在吗？—— 不在。`ThreadLocal` 是按线程存的，
  换线程就是换了一份。`SecurityContext`、`RequestContextHolder`、事务连接全都靠它，
  所以「异步 + 上下文」必须手动传（Day 2 量化这件事）。
- 事务方法里调 `@Async` 会发生什么？—— 子线程脚下没有任何事务：`active=false`、绑定连接 `null`。
  它自己开一条连接写库就自动提交了。所以外层回滚带不走它 —— 实测账本 `[1, 2, 201]`，
  外层写的 101 没了，异步写的 201 还在。这是「回滚了但数据没回滚」的典型。
- `@Async` 和 `@Transactional` 写在同一个方法上，哪个先？—— **异步在外层，事务在内层**。
  `AsyncAnnotationBeanPostProcessor` 构造器里 `setBeforeExistingAdvisors(true)`（`:91-93`），
  异步 advisor 插在第 0 位（`AbstractAdvisingBeanPostProcessor:76-77`）。
  实测 begin/commit 的线程名都是 `async-1`，事务是真的。
- 为什么事务不能跨线程继承？—— `TransactionSynchronizationManager` 的上下文（连接、事务名、
  `readOnly`、同步器）全是 `ThreadLocal`。新线程第一次 `get()` 拿到 `null`，不是被清空，是没设过。
- 异步任务要拿到事务里的数据，有几种写法？—— 三种：`TaskDecorator` 显式复制上下文 /
  在 `afterCommit` 里发（只有此时数据不可回滚）/ 异步方法自己开事务。没有第四条。
- `void` 的异步方法抛异常会怎样？—— 调用方一行都收不到，只有
  `SimpleAsyncUncaughtExceptionHandler` 打一条 ERROR；数据也不会回滚（除非方法自己带事务）。
  所以返回 `void` 的异步方法应该自己 try-catch。
- 异步方法里 `ThreadLocal` 还在吗？—— 不在。`ThreadLocal` 按线程存，换线程就是换了一份；
  更准确的说法是「新线程从来没设过」，所以读到的是初始值 `null`，不是被清空。
- 那用 `InheritableThreadLocal` 自动继承行不行？—— 不行。它只在**新建线程**那一刻抄一份父线程的值，
  线程池的线程是复用的，之后再也不会更新。实测：池里第一个任务读到 `task-1`，main 改成 `task-2` 之后
  第二个任务读到的还是 `task-1` —— 脏值比 `null` 更危险。
- 那上下文怎么带过去？—— `TaskDecorator`：提交任务时抓（`decorate()` 在提交方线程跑）、
  工作线程里放、`finally` 里清。少最后一步，池子一复用就串味。
  另外两条路是「提交之后再发」和「任务自己重新取一份」，没有第四种。

## 六、一句话总结

> **`@Async` 只换「哪条线程干活」，不搬任何东西 —— 事务、连接、请求上下文、`ThreadLocal`
> 全都挂在原来那条线程上。所以判断异步有没有生效，看方法体在哪个线程，别看耗时；
> 判断上下文还在不在，看它有没有被显式搬过去，别指望框架替你继承。**
>
> 三天里最硬的几个读数：`callMs=1` 但线程仍是 `main`（`final` 跑在空壳上）；
> 8 个任务开 8 条 `SimpleAsyncTaskExecutor-` 反而更快（配了池没用上）；
> 账本 `[1, 2, 201]`（外层回滚带不走异步写的行）；`begin#1 [async-1]`（同方法两注解时事务在子线程）；
> 池复用读到 `task-1`（继承只发生一次，脏值悄无声息）。

---

## 每日打卡（每天 60 分钟：复习 10 + 核心 35 + 输出 15）

| 日期 | 星期 | 学习内容 | 用时 | 产出物 | ✅ |
| :--- | :--- | :--- | ---: | :--- | :--: |
| 12-07 | 一 | `@Async` 的四种形态（没开后处理器 / 自调用 / final）+ 默认执行器实测 | 64 min | `w08/day1/` 4 文件 + `day1-result.txt`(91 行) + 源码对照 8 段 | ✅ |
|  | 二 |  |  |  |  |
| 12-09 | 三 | 三种接法量「事务跟没跟过去」+ `void` 的异常三个去向 | 62 min | `w08/day2/` 9 文件 + `day2-result.txt`(108 行) | ✅ |
| 12-10 | 四 | 上下文三种命运（普通 / 可继承 / 请求上下文）+ 20 条断言封板 | 66 min | `w08/day3/` 7 文件 + `day3-result.txt`(221 行) + 源码对照 9 段 | ✅ |
|  | 四 |  |  |  |  |
|  | 五 |  |  |  |  |
|  | 六 |  |  |  |  |
|  | 日 |  |  |  |  |

---

## 参考要点（先自己答，再对照）

**Q1 · `@Async` 凭什么生效？这条链和 `@Transactional` 差在哪？**

同一条链，只换了两个零件：

1. `@EnableAsync` 导入 `ProxyAsyncConfiguration`，注册 `AsyncAnnotationBeanPostProcessor`；
2. 后处理器给 Bean 套代理，用的切点是 `AsyncAnnotationAdvisor.buildPointcut`（`:162-176`）——
   类级 + 方法级两个 `AnnotationMatchingPointcut`，第三个参数 `true` 表示「继承来的注解也算」；
3. 命中后进 `AsyncExecutionInterceptor.invoke`（`:102-129`）：把这次调用包成 `Callable`，
   `determineAsyncExecutor`（`AsyncExecutionAspectSupport:163`）挑执行器，`doSubmit` 交出去，**立刻返回**。

和事务的差别只在第 3 步：事务拦截器在同一个线程里 `begin/commit/rollback`，
异步拦截器把活**搬到别的线程**。所以事务那套「连接绑在线程上」的假设，到这里第一次失效。

一句话：**`@Async` 不是一个「让方法变快」的开关，是一次「换线程执行」的搬运。**

**Q2 · 为什么「耗时」不能当异步的判据？**

因为有三个东西都能让耗时看起来是 0：

1. `final` 方法跑在 CGLIB 空壳上，`this.cost` 是默认值 0，`sleep(0)` 立刻返回 —— 今天 D 段实测 `callMs=1ms`；
2. 冷启动：第一次调用要建拦截器、建线程、加载类，`callMs` 反而会飙到 100ms 以上 —— 今天第一版就测出 105ms；
3. JIT 与 Windows 的 15.6ms 计时精度：300ms 的 sleep 会睡成 310~330，拿标称值去扣「开销」没有意义。

线程名没有这些问题：换没换线程是一个布尔事实，不受任何优化影响。
所以 `measure()` 里四个读数必须一起抄 —— **proxy / callMs / doneAtCall / 方法体线程**，缺一个就可能得出反向结论。

**Q3 · 不指定 executor 时用的到底是谁？配了池为什么还可能没用上？**

默认是 `SimpleAsyncTaskExecutor`：`AsyncExecutionInterceptor:158` 在找不到时直接 `new` 一个。
它的 `doExecute:244-247` 就是 `new Thread(task)` + `start()`，**没有池、没有上限、跑完线程就结束**
（实测 8 个任务 → 8 个不同线程名，结束后存活 0）。

配了池没生效，是因为查找顺序（`AsyncExecutionAspectSupport:227-263`）有三个岔口：

- `getBean(TaskExecutor.class)`（`:233`）—— 有多个候选时抛 `NoUniqueBeanDefinition`；
- `getBean("taskExecutor", Executor.class)`（`:239`）—— 名字不对就再失败；
- 两条都失败 → 返回 null → 兜底 `new SimpleAsyncTaskExecutor()`。

第二、三个岔口只留一句 INFO（`:256-257`），不抛异常、不影响功能，所以最难发现。
实测 C 段：8 个任务开了 `SimpleAsyncTaskExecutor-1..8`，结束存活 0 —— 配的两个池一次都没进。
**线上看到线程名前缀是 `SimpleAsyncTaskExecutor`，就先查这条查找链，别先怀疑业务。**

**Q4 · 事务方法里调 `@Async`，为什么会出现「明明回滚了，库里却多一条」？**

因为那条数据是在**另一个事务之外**写进去的。拆成三句话：

1. 事务的上下文（连接、事务名、同步器）绑在**发起调用的那条线程**上，`ThreadLocal` 一份；
2. `@Async` 把方法体搬到 `async-1`，那边 `isActualTransactionActive()` 是 `false`、
   `getResource(dataSource)` 是 `null` —— 脚下什么都没有；
3. 于是它写库走的是「自己开一条连接 + 自动提交」，一写完就落地了，外层再回滚也带不走。

实测 A 段：外层在 `conn#1` 上写 101（未提交），子线程拿 `conn#2` 读出来是 `[1, 2]` —— 连看都看不见；
子线程写 201 后提交，外层抛异常回滚，账本最后是 `[1, 2, 201]`。
101 被带走了，201 留下了。**这就是「回滚不彻底」的真身，不是 Spring 的 bug。**

反过来也有一种：如果在事务里发异步、又指望异步读到刚写的那行，那它永远读不到 ——
不是因为「事务没提交」，而是因为**它拿的是另一条连接，本来就看不见别人未提交的东西**。

**Q5 · `@Async` 和 `@Transactional` 写在同一个方法上，事务到底有没有？**

有，而且是真的 —— 但前提是顺序为「先换线程，再开事务」。

源码上只有两行：

- `AsyncAnnotationBeanPostProcessor` 构造器里 `setBeforeExistingAdvisors(true)`（`:91-93`）；
- 基类据此把异步 advisor 插到链的第 0 位：`advised.addAdvisor(0, this.advisor)`
  （`AbstractAdvisingBeanPostProcessor:76-77`）。

所以代理链是「异步（外）→ 事务（内）→ 方法体」。`begin` 自然落在子线程里。

实测 C 段：调用方 `active=false`；方法体里 `active=true`、事务名 `…AsyncWorker.ownTx`、
绑定连接就是自己写入的 `conn#5`；电表 `begin#1`/`commit#1` 的线程名都是 `async-1`。

这条结论容易背反：如果顺序反了（事务在外、异步在内），事务会在 `main` 上开，
子线程里只有一个空壳，`active` 是 `false` —— 那就变成「事务确实没了」。
判断方法只有一条：**看 begin 那行的线程名**，不要凭印象。

**Q6 · 异步里为什么拿不到 `ThreadLocal` / 请求上下文？「可继承」那个变量为什么也靠不住？**

先还原成本质：`ThreadLocal` 的语义是「每条线程一份」，新线程第一次读拿到的是**初始值 `null`**，
不是「值被清空了」。所以凡是挂在当前线程上的东西 —— 事务连接、`readonly` 标记、traceId、
`SecurityContext`、`RequestContextHolder` —— 换线程就一起没了。这不是 Spring 的特例，是线程模型的定义。

`InheritableThreadLocal` 看着像解法，实际只在**新建线程**那一刻抄一次父线程的值
（JDK `Thread.java:456-458` → `ThreadLocal.createInheritedMap`），而线程池的线程是复用的，
之后再也不更新。实测三种时机：

| 时机 | 读到什么 | 说明 |
| :--- | :--- | :--- |
| 先 set，再 `new Thread` | `main-v1` | 唯一正常工作的场景 |
| 池线程先建好，之后才 set | `null` | 建线程时父线程还没有值 |
| 池里两次任务之间改值 | `task-1`（旧的） | 脏值，永远不自己更新 |

`RequestContextHolder` 也一样：默认那个 holder 是 `NamedThreadLocal`（`:50-51`），
只有显式 `setRequestAttributes(attrs, true)` 才走可继承的那个（`:53-54`）；
但「池线程已经建好」时改也来不及（实测 `C2` 仍是 `null`），
只有「线程还没建」才抄得到（`C3`）——线上没有任何东西保证这件事。

稳定的做法只有一个：`TaskDecorator`。原理是 `ThreadPoolTaskExecutor` 在 `initializeExecutor:252-272`
里覆写了 `execute()`，先 `taskDecorator.decorate(command)` 再 `super.execute(...)`；
而 `decorate()` 是在**提交任务的线程**上跑的，所以能顺手抓住提交方的上下文。
包装体在工作线程里执行，三步缺一不可：

1. 抓：`decorate()` 里读 `RequestContextHolder.getRequestAttributes()`；
2. 放：`setRequestAttributes(captured)`；
3. 清：`finally { resetRequestAttributes(); }` —— 少这一步，下一次任务会读到这一次的残留。

一句话：**上下文不跨线程，要么在提交时显式搬（`TaskDecorator`），要么在提交后发（`afterCommit`），
要么让任务自己重新取一份；没有第四条。**
