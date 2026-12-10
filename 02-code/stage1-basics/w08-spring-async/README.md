# W08 · Spring 异步 ⭐

> M2 的第四周，也是最后一个重点周。W07 问的是「这次调用有没有事务」，
> W08 问的是另一件事：**调用被扔到另一个线程之后，原来那些东西还在不在？**
>
> 第一天先不碰事务，只做一件事：把「`@Async` 凭什么生效」这条链接回 W06 的代理。
> 因为异步和事务一样，失效的样子（数据不对、日志不全）长得像，断的位置却完全不同。

## 一、怎么跑（本机没有 Maven）

`lib/` 里 **12 个 jar**：前 11 个和 W07 一模一样，Day 3 补了第 12 个 `spring-web`（`RequestContextHolder` 在它里面）。

| jar | 大小 | 本周用得上吗 |
| :--- | ---: | :--- |
| `spring-core` | 1,490,485 B | 要（`SimpleAsyncTaskExecutor` 就在这里，`AsyncExecutionAspectSupport` 在 spring-aop） |
| `spring-beans` | 706,684 B | 要（`TaskExecutor` Bean 的查找） |
| `spring-context` | 1,276,093 B | 要（`@EnableAsync` / `AsyncAnnotationAdvisor` / `ThreadPoolTaskExecutor`） |
| `spring-expression` | 294,249 B | 带上，context 依赖它 |
| `spring-aop` | 385,322 B | 要（`AsyncExecutionInterceptor`） |
| `spring-jcl` | 25,161 B | 要（日志，Day 1 那条 INFO 就是它打出来的） |
| `javax.annotation-api` | 26,586 B | 带上（JDK 11+ 没有 `javax.annotation`） |
| `aspectjweaver-1.9.7` | 2,087,074 B | 带上（切点解析） |
| `spring-tx` | 333,512 B | Day 2 起用（异步 + 事务的边界） |
| `spring-jdbc` | 428,714 B | Day 2 起用 |
| `h2-2.2.224` | 2,614,933 B | Day 2 起用（要用真库量「`ThreadLocal` 断了」） |
| `spring-web` | 1,660,324 B | **Day 3 新加**（`RequestContextHolder` / `RequestAttributes`；不引 servlet-api） |

```bash
export PATH="/c/Program Files/Java/jdk-17/bin:$PATH"   # 必须先固定 17
./run.sh AsyncShapes         # Day 1：四种形态，谁会真的换线程
./run.sh DefaultExecutor     # Day 1：不指定 executor 时，活交给谁
./run.sh AsyncTx             # Day 2：三种接法，事务到底跟没跟过去
./run.sh AsyncErrors         # Day 2：void 的异常去哪了
./run.sh ContextProbe        # Day 3：上下文过不过得去（三种变量，三张读数）
./run.sh AsyncBoard          # Day 3：封板自检，20 条断言，FAIL 即 exit=1
```

## 二、目录

```text
w08-spring-async/
├── lib/                                12 个 jar（W07 的 11 个 + spring-web）
├── src/main/java/com/newt/java48/w08/day1/
│   ├── AsyncShapes.java                四种形态 + 三个读数汇总表
│   ├── DefaultExecutor.java            四组容器：没有池 / 一个池 / 两个池 / 两个池+Primary
│   ├── app/
│   │   └── Job.java                    被测对象（不实现接口 → 只能 CGLIB）
│   └── support/
│       └── Beat.java                   一条时间线 + 线程名 + 按显示宽度补空格（Day 2 复用）
├── src/main/java/com/newt/java48/w08/day2/
│   ├── AsyncTx.java                    三种接法：事务中间发 / 提交后发 / 异步自带事务
│   ├── AsyncErrors.java                void 的异常去哪了（日志 / Future / 回滚）
│   ├── app/
│   │   ├── OrderService.java           发起方（有事务的那一侧，三个时机各一个方法）
│   │   └── AsyncWorker.java            被测对象（@Async 侧，进来先抄四个读数）
│   └── support/
│       ├── AppCfg.java                 @EnableAsync + @EnableTransactionManagement + 2 条线程的池
│       ├── Db.java                     H2 内存库 asyncdb（orders 表）
│       ├── TxMeter.java                事务电表：begin/commit/rollback 记线程名
│       ├── ConnTag.java                给连接发稳定编号 conn#N（哈希每次跑都变，不能用）
│       └── Reading.java                一次异步调用的四个读数
├── src/main/java/com/newt/java48/w08/day3/
│   ├── ContextProbe.java               上下文过不过得去（普通 / 可继承 / 请求上下文 / 装饰器）
│   ├── AsyncBoard.java                 封板自检：20 条断言，FAIL 即 exit=1
│   ├── app/
│   │   └── CtxJob.java                 三个变量各一个读法，返回「值 + 线程名」
│   └── support/
│       ├── CtxCfg.java                 对照组：配了池，但没有任何传递上下文的补丁
│       ├── FreshCfg.java               同一个池，线程前缀换成 fresh-（为了区分「是不是同一条线程」）
│       ├── DecoCfg.java                补丁组：TaskDecorator 抓 / 放 / 清
│       ├── ReqAttrs.java               最小可用的 RequestAttributes（九个方法，不引 servlet）
│       └── Read.java                   一次读变量的结果：值 + 读它的线程名
├── day1-result.txt                     实测快照（91 行，两个入口）
├── day1-spring-source.txt              源码对照（8 段，行号与输出对撞）
├── day2-result.txt                     实测快照（108 行，两个入口）
├── day3-result.txt                     实测快照（221 行，ContextProbe + 20/20 断言）
└── day3-spring-source.txt              源码对照（9 段：两个 holder / 装饰点 / JDK 继承三处）
```

## 三、Day 1（2026-12-07）· `@Async` 从哪儿开始

### 1. 判据只有三个，一个都不能少

| 判据 | 怎么看 | 能测出什么 |
| :--- | :--- | :--- |
| 引用是不是代理 | `AopUtils.isAopProxy(bean)` | 容器有没有装后处理器（没开 `@EnableAsync`） |
| 调用方多久拿到控制权 | `callMs`（≈0 还是 ≈300） | 活有没有被交出去 |
| 方法体在哪个线程 | 方法体里 `Thread.currentThread().getName()` | **唯一不会说谎的判据** |

只写前两个会漏掉一种情况：`final` 方法。它在 CGLIB 空壳上跑，`sleep(0)` 让 `callMs≈1ms`，
看着和真异步一模一样。**耗时可以被骗，线程名不会。**

### 2. 四种形态（`AsyncShapes`）

```text
case          proxy    callMs   done?   方法体线程                判定
A no-enable   false    322      true    main                      同步跑完（没换线程）
B external    true     0        false   SimpleAsyncTaskExecutor-2 真异步（换了线程）
C self-call   true     314      true    main                      同步跑完（没换线程）
D final       true     1        true    main                      同步跑完（没换线程）
```

- **A 没开 `@EnableAsync`**：`@Async` 退化成注释。`proxy=false` 是最先能看出来的那一格。
- **B 外部调用**：`callMs=0` + `isDone=false`，两层证据同向 —— 方法体在 `-2` 号线程上睡 300ms，
  调用方已经往下走了。（`-2` 不是 `-1`，因为 warmup 用掉了 1 号；序号连续本身就是证据，
  说明 executor 每个拦截器只有一个实例，缓存复用 —— `AsyncExecutionAspectSupport:106`。）
- **C 同类内部调用**：`this.fast()` 直接落在真身上。方法体里打了一句
  `AopUtils.isAopProxy(this)` = **false** —— 外面拿的是代理，里面看到的是真身，这个对照比讲十遍「自调用不走代理」有用。
- **D `final` 方法**：拦截器根本没装上去，而且 `this.cost` 读到 **0**（Objenesis 造的空壳，构造器没跑）。
  于是「睡 0ms」冒充成「异步生效」。这是 W07 那条坑的第二次出场：**final 方法跑在空壳上。**

### 3. 默认执行器是谁（`DefaultExecutor`）

每组分 8 个任务，每个任务睡 120ms：

| 容器里有什么 | 用到的线程 | 结束时还活着 | 结论 |
| :--- | :--- | --: | :--- |
| 没有 `TaskExecutor` | `SimpleAsyncTaskExecutor-1..8`，8 个不同线程 | 0 | 无池，一个任务一条线程，跑完就死 |
| 一个 `ThreadPoolTaskExecutor`（2 线程，前缀 `biz-`） | `biz-1`、`biz-2` | 2 | 复用，8 个任务分 4 批 |
| 两个 `TaskExecutor`，都没叫 `taskExecutor`，也没 `@Primary` | `SimpleAsyncTaskExecutor-1..8` | 0 | **静默回落**，配的池一个都没用上 |
| 两个 `TaskExecutor`，其中一个 `@Primary` | `pri-1`、`pri-2` | 2 | 用 Primary 那个 |

第三行是这一节的重点：**你配了池，不等于池被用上了**。它只在日志里留一句 INFO
（`AsyncExecutionAspectSupport:256-257`），然后安心地去 new 线程。
从数字上看甚至「更快」（153ms vs 577ms），因为压根没限流 —— 拿速度当证据就会得出完全相反的结论。

顺带确认了文档那句话：默认确实是 `SimpleAsyncTaskExecutor`
（`AsyncExecutionInterceptor:158` 兜底 `new`），线程名 `类短名 + 递增序号`
（`CustomizableThreadCreator:173-174`），所以**看到线程名前缀就能反推类型**，不用反射偷字段。

## 四、Day 2（2026-12-09）· 线程换了，事务还在不在

Day 1 证明「活确实换了个线程」。Day 2 量代价：事务、连接、`ThreadLocal` 全都绑在原来那条线程上，
换线程就是换了一份。今天不讨论「怎么让事务跟过去」，只把「跟不过去」这件事量清楚。

### 1. 判据从三个变成四个

| 判据 | 怎么看 | 能测出什么 |
| :--- | :--- | :--- |
| 方法体在哪个线程 | `Thread.currentThread().getName()` | 换没换线程（唯一不会说谎的） |
| 脚下有没有事务 | `isActualTransactionActive()` | 当前线程的 `ThreadLocal` 里有没有事务 |
| 事务叫什么名 | `getCurrentTransactionName()` | 有事务时是「类名.方法名」，能反查是不是自己那个 |
| 绑的是哪条连接 | `getResource(dataSource)` → `conn#N` | `active=true` 但连接不是同一条，那是**另一个事务** |

第四项是今天加的：只看 `active` 会把「异步方法自己开的事务」误读成「外层事务跟过来了」。

### 2. 三种接法，一张表

```text
接法              异步里 active  begin 线程   commit 线程  rollback 线程  账本
A 事务中间发      false          main         -            main           [1, 2, 201]
B 提交后再发      false          main         main         -              [1, 2, 102, 202]
C 异步自带事务    true           async-1      async-1      -              [1, 2, 301]
```

三行读下来只有两句话：

1. **A / B 两行**：异步里 `active=false`、绑定连接 `null`，begin / commit 全在 `main` 上 ——
   事务根本没跟过去。异步写的那行是「自己开 `conn#2` + 自动提交」，所以外层回滚带不走它。
2. **C 行**：同一个方法上两个注解时，**异步在外层、事务在内层**，
   begin 和 commit 都落在 `async-1` 上 —— 事务是真的，只是换了个线程开。

### 3. 逐段看

**A · 事务中间发异步**（`placeThenAsync`）：外层在 `conn#1` 上写了 101 还没提交，
子线程拿 `conn#2` 去读，看到的是 `[1, 2]` —— **未提交的那行它根本看不见**。
子线程写 201 后立刻提交，外层再抛异常回滚：101 没了，201 还在。

**B · 提交之后再发**（`placeThenAfterCommit`）：`afterCommit` 回调里读库已经能看到 102，
说明这个时点数据是「不可回滚」的。发消息、发异步任务就该放这儿 —— 这是唯一能保证
「消息发出去，数据一定在」的位置。

**C · 异步方法自己开事务**（`ownTx`）：调用方 `active=false`（本来就没事务），
异步进来 `active=true`、`事务名=…AsyncWorker.ownTx`、绑定连接就是自己写入的那条 `conn#5`。
**`@Async` 和 `@Transactional` 写在一个方法上，事务是真的** —— 因为
`AsyncAnnotationBeanPostProcessor` 的构造器里 `setBeforeExistingAdvisors(true)`（`:91-93`），
异步 advisor 被插到 advisor 链的**第 0 位**（`AbstractAdvisingBeanPostProcessor:76-77`），
所以调用顺序是「先换线程，再开事务」，而不是反过来。

### 4. `void` 的异常三个去向（`AsyncErrors`）

| 返回类型 | 异常去哪 | 数据结果 |
| :--- | :--- | :--- |
| `void` | `SimpleAsyncUncaughtExceptionHandler` 打一条 ERROR（`AsyncExecutionInterceptor:123-125` 的 catch） | 没有事务 → 已写的那行留在库里，没人知道出过错 |
| `Future` | 塞进 FutureTask，`get()` 抛 `ExecutionException`，cause 才是原始异常 | 同上；**不 get 就永远没人知道** |
| `Future` + `@Transactional` | 同上 | 回滚在子线程发生（`begin`/`rollback` 都在 `async-1`），402 不在库里 |

所以「异步方法要不要 try-catch」不是风格问题：返回 `void` 又不自己兜住，就等于把错误交给一条日志。

### 5. 一个容易误判的读数

`afterCommit` 里打的是 `active=true` —— 因为资源清理排在回调**之后**。
单看这个布尔值会以为「事务还开着」，得配合「已经能读到 102」一起看。
今天出现过两次类似的「读数对、含义错」，都是靠再加一个读数拆开的。

### 6. 为什么事务不能「跨线程继承」

事务的上下文是 `TransactionSynchronizationManager` 的四个 `ThreadLocal`：
连接、事务名、`readOnly` 标记、同步器列表。`ThreadLocal` 的语义就是「每条线程一份」，
新线程第一次 `get()` 拿到的是初始值 `null` —— 不是「被清空了」，是**从来没设过**。
所以「异步里没有事务」不是 Spring 的疏忽，是线程模型的直接结果。
要跨线程，只能显式传（`TaskDecorator` 复制上下文 / 事务提交后再发 / 异步自己开），没有第四条路。

## 五、Day 3（2026-12-10）· 上下文过不过得去

前两天已经证明「事务不会跨线程」。今天不学新注解，只把这件事还原成本质：
**`ThreadLocal` 按线程存，换线程就是换了一份** —— 事务只是它的一个受害者。

### 1. 三种变量，三种命运（`ContextProbe`）

```text
变量                    新线程刚建          池复用之后        能不能靠它传上下文
ThreadLocal             null                null              不能
InheritableThreadLocal  建线程那一刻的值    上一条任务的脏值  不能，而且更危险
RequestContextHolder    null                null              不能（要配 TaskDecorator）
```

- **A 段**：main 上 `set("订单#42")` → 同线程读得到，异步线程读到 `null`；
  在异步线程里自己 `set` 一次又读得到 —— 说明 **`null` 是「从来没设过」，不是「被清空」**。
- **B 段**（纯 Java，不拉 Spring）：`B1` 先 set 再 `new Thread` 能抄到；`B2` 池线程先建好再 set 就抄不到；
  `B3` 池复用读到上一条任务的 `task-1` —— **脏值**，比 `null` 危险，因为它不报错。
- **C 段**：`RequestContextHolder` 默认 holder 是 `NamedThreadLocal`（`:50-51`），读完是 `null`；
  改成 `setRequestAttributes(attrs, true)` 走可继承那个（`:53-54`），但池线程已建好照样 `null`（`C2`）；
  只有「线程还没建」时能抄到（`C3`，前缀换成 `fresh-` 才看得出是另一条线程）；
  `TaskDecorator` 稳（`C4`，连跑两次都是 `req-45`，不串味）。

### 2. 装饰器为什么能成

`ThreadPoolTaskExecutor.initializeExecutor:252-272` 造 `ThreadPoolExecutor` 时把 `execute()` 覆写了：
先 `taskDecorator.decorate(command)`，再 `super.execute(decorated)`。
`decorate()` 在**提交任务的那条线程**上跑，所以能抓住提交方的上下文；包装体在工作线程里执行。
三步缺一不可：抓（`decorate` 里读）/ 放（工作线程 `set`）/ 清（`finally` 里 `reset`）。
`submit()` 最后也走 `execute()`（`:376`），所以 `@Async` 返回 `Future` 同样会被装饰。

### 3. 封板：20 条断言（`AsyncBoard`）

| 段 | 条数 | 断什么 |
| :--- | --: | :--- |
| S1 四种形态 | 4 | 没开 `@EnableAsync` / 外部调用 / 自调用 / `final`，判据只有方法体线程名 |
| S2 默认执行器 | 4 | 无池 / 唯一池 / 两池无 `@Primary` / 两池有 `@Primary`，判据是线程名前缀 + 不同线程数 |
| S3 事务边界 | 6 | `active` / 绑定连接 / 账本里谁在谁不在 / `begin`·`commit` 的线程名 |
| S4 异常去向 | 3 | `void` 进日志 / `Future` 进 `get()` / 自带事务在子线程回滚 |
| S5 上下文 | 3 | 普通 `ThreadLocal` / 请求上下文 / `TaskDecorator` |

实测 **20/20**、`exit=0`、连跑三遍一致。`S1-4` 特意把 `cost` 设成 300ms ——
如果 `final` 方法真被异步了，调用当场就不该完成；实测 `doneAtCall=true`、线程仍是 `main`，
说明它是空壳上的 `sleep(0)`。**不设这个对照，这一格永远绿，什么都证明不了。**

> ⚠️ 断言里不写会抖的值：`SimpleAsyncTaskExecutor-2` 的序号、`conn#N`、毫秒数、CGLIB 哈希类名。
> 能断言的只有「相等 / 不相等 / 前缀 / 是否包含」这类稳定事实。

## 六、坑

| 现象 | 原因 | 怎么发现的 | 结论 |
| :--- | :--- | :--- | :--- |
| `callMs` 第一次测出 105ms，看着不像「调用即返回」 | 第一次调用要建拦截器、建线程、加载一堆类 | 加了 warmup 再测，降到 0ms | 计时前先跑一遍；冷启动不能算进调用耗时 |
| `final` 方法 `callMs=1ms`、`isDone=true`，像是异步成功了 | 跑在 CGLIB 空壳上，`this.cost` 是默认值 0 | 方法体里把 `this.cost` 打出来，看到 0 | **判据必须是线程名**；耗时会被 `sleep(0)` 冒充 |
| 没开 `@EnableAsync` 时，`callMs≈330` 而不是 300 | Windows 的 sleep 精度约 15.6ms，300ms 常睡成 310~330 | 连跑两次都是 310~330 | 别拿 300 当基准去扣「异步开销」；只有「≈0 vs ≈300」这个量级差有意义 |
| 两个 `TaskExecutor` 的容器里，8 个任务开了 8 条新线程 | `getBean(TaskExecutor.class)` 抛 `NoUniqueBeanDefinition`，找 `taskExecutor` 也没有 → 回落 | 线程名不是 `aaa-/bbb-` 而是 `SimpleAsyncTaskExecutor-` | 多个执行器时必须 `@Primary` 或把其中一个起名 `taskExecutor` |
| Day 2：读数想用「实例字段」带出异步方法，结果读出来是 `null` | `OrderService` 被 CGLIB 代理，通过代理引用读字段读到的是 Objenesis 空壳上的默认值 | 一开始就知道会这样，改用 `AtomicReference` 参数传 | 代理对象的字段不能当「传值通道」；`Future.get()` 才是 |
| Day 2：`afterCommit` 里 `isActualTransactionActive()` 返回 `true` | 资源清理排在回调之后，`ThreadLocal` 还没清 | 同时看「库里已经能读到 102」才发现事务其实已经提交 | 一个读数不够时，加一个「只能有一种解释」的读数 |
| Day 2：`conn@1a2b3c` 这种打印没法复述 | identityHashCode 每次跑都变 | 换成 `ConnTag` 发 `conn#1/conn#2` | 快照里只留可复述的读数（和 `$ProxyN`、`$$<hash>` 同一条纪律） |
| Day 3：初版 B2 / B3 都读到 `main-v1`，像「继承一直生效」 | B1 那段 `itl` 用完没 `remove()`，池线程在 warmup 时抄走了它 | 单独打印「池线程什么时候建」才看出来 | 每段之前 `remove()`；B2 用先建池的顺序，B3 换全新池 |
| Day 3：`read()` 一开始打的是 `Beat.who()`，每行都显示 `main` | 打的是「打印结果的线程」，不是「读变量的线程」 | 输出和结论明显对不上 | 让被调方把「值 + 线程名」一起返回（`Read`）；读数和结论必须是同一处 |

## 七、待办

- [x] Day 2：异步 + 事务的边界 —— 子线程里 `TransactionSynchronizationManager` 是空的，用真库量
- [x] Day 2：`void` 返回值的异常去哪了（`SimpleAsyncUncaughtExceptionHandler` 只打一行 error）
- [x] Day 3：补 `ThreadLocal` / `RequestContextHolder` 的量化（同一个坑的另外两个受害者）+ 收尾封板（20/20）
- [ ] 接入自己的项目：池生效 / 上下文搬运 / 事务时机，三问清单已写进笔记，真实工程还没接
- [ ] `pom.xml` 仍未提供（本机无 Maven，`lib/` 手工维护），这条从 W05 挂到现在
- [ ] `readOnly` 只对 H2 成立，换 MySQL 要重跑 W07 的 S7（历史遗留，别当成通用结论）
