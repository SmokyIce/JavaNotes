# W08 · Spring 异步 ⭐ 重点周

> **第一阶段 · 打基础（W01–W12）** ｜ 预计投入 ≈ 7 小时（每天 60 分钟）
> 状态：🟨 进行中（Day 1 完成 12-07）　｜　开始日期：2026-12-07　｜　完成日期：____-__-__

> 💡 研究场景：Controller → 事务 → @Async → 任务执行 → 失败日志。自己验证：为什么事务不会简单地「跨线程继承」？

---

## 一、本周知识点

- [x] @Async
- [x] 线程池
- [x] 代理
- [ ] 异步事务
- [ ] 事务边界
- [ ] 为什么事务不跨线程继承
- [ ] 接入自己的项目

> Day 1（12-07）勾前三格。`@Async` / 线程池 / 代理 三格是同一条链上的三个位置：
> **后处理器装不装**（代理）→ **拦截器进不进**（代理）→ **活交给谁**（线程池）。
> 后四格都建立在「线程换了」这个前提上，留到 Day 2 用真库量。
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
```

**实测快照**：`day1-result.txt`（91 行，两个入口）
**源码对照**：`day1-spring-source.txt`（8 段：切点 / 拦截器入口 / 兜底 `new` / executor 缓存 /
　　　　　　　查找三步 / `doSubmit` 分三种返回类型 / `SimpleAsyncTaskExecutor.doExecute` / 线程命名）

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

## 四、踩坑与 Bug 复盘

| 现象 | 原因 | 排查过程 | 解决 | 底层原理 |
| :--- | :--- | :--- | :--- | :--- |
| 第一次测「调用即返回」得到 `callMs=105ms` | 第一次调用要建拦截器、建线程、加载一堆类 | 加了 warmup 再测，降到 0ms | 计时前先跑一遍不记账 | 冷启动成本不能算进「调用耗时」，否则「异步」看起来像「慢」 |
| `final` 方法 `callMs=1ms`、`isDone=true`，像是异步成功了 | 跑在 CGLIB 空壳上，`this.cost` 读到默认值 0 | 方法体里把 `this.cost` 打出来，看到 0 | 判据改成「方法体在哪个线程」 | CGLIB 覆写不了 final → 拦截器装不上；空壳上构造器没跑，字段全默认值 |
| 没开 `@EnableAsync` 时 `callMs≈330`，不是 300 | Windows 的 sleep 精度约 15.6ms，300ms 常睡成 310~330 | 连跑两次都是 310~330 | 只比「≈0 vs ≈300」这个量级 | 拿标称值去扣「异步开销」是自欺；毫秒级结论必须做多轮 |
| 两个 `TaskExecutor` 的容器里，8 个任务开了 8 条新线程 | `getBean(TaskExecutor.class)` 抛 `NoUniqueBeanDefinition`，找 `taskExecutor` 也失败 → 回落 | 线程名不是 `aaa-/bbb-` 而是 `SimpleAsyncTaskExecutor-` | 多执行器必须 `@Primary` 或把其中一个起名 `taskExecutor` | 查找顺序写死在 `:233/:239`，回落是静默的，只有一句 INFO |
| `@EnableAsync` 写了但容器里没有执行器，8 个任务反而比 2 线程池「快」 | 无池无上限，8 条线程并行；池只有 2 条要分 4 批 | 152ms vs 577ms | 结论按「线程数」下，不按「耗时」下 | 速度差的方向和「配置生效」的方向可以完全相反 |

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

## 六、一句话总结

>

---

## 每日打卡（每天 60 分钟：复习 10 + 核心 35 + 输出 15）

| 日期 | 星期 | 学习内容 | 用时 | 产出物 | ✅ |
| :--- | :--- | :--- | ---: | :--- | :--: |
| 12-07 | 一 | `@Async` 的四种形态（没开后处理器 / 自调用 / final）+ 默认执行器实测 | 64 min | `w08/day1/` 4 文件 + `day1-result.txt`(91 行) + 源码对照 8 段 | ✅ |
|  | 二 |  |  |  |  |
|  | 三 |  |  |  |  |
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
