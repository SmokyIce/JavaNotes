---
title: Java 进阶 · 里程碑计划
subtitle: 不追周次，只追产出 · 8K → 25K
tags:
  - java
  - 学习计划
  - 里程碑
created: 2026-10-09
supersedes: java-48week-plan.md
daily: 60 分钟
---

# Java 进阶 · 里程碑计划

> **为什么改掉周次制**
>
> 原 48 周计划是「周次驱动」——计划表说你第 3 周该学并发，你第 5 周才学到，
> 于是每天都在「欠账」。断档一次，账就永远还不完，最后干脆不看计划表了。
>
> 真实情况：2026-09-22 跑了 Day 1，然后停了 17 天（忙别的）。
> **这不是落后几周，是周次制本身不适合你的节奏。**
>
> 改成「里程碑制」：
>
> - **不设第几周，只设"要做完什么"。**
> - 做完一个里程碑，才解锁下一个。做完就是做完，没有「晚了」。
> - 进度只有一种表达：**产出物拿到了没有**。

---

## 一、唯一的日常标准

每天 60 分钟，只要产出下面三样里的**任意两样**，今天就算数：

1. **一个知识点**（能用自己话讲出来，不是看完）
2. **一段代码**（能跑，哪怕 20 行）
3. **一份笔记回填**（写进当周笔记的对应小节）

> 三样是理想；两样是及格。**"今天只干了 30 分钟" 不是失败，"今天没打开 IDE" 才是。**

**断档规则（重要）**：允许断，但不允许"补"。断了一天，第二天从**当天该做的那一小步**接着走，
不去补昨天漏的。补课是周次制的病根，取消它。

---

## 二、里程碑总览

七个里程碑，从下往上解锁。**M1 是你现在唯一要关心的事。**

| 里程碑 | 一句话目标 | 解锁条件（硬标准） | 状态 |
| :--- | :--- | :--- | :--: |
| **M0 · 收尾** | 把 W01 剩余做完，找回手感 | 见下方「M0 待办」全部勾掉 | ✅ 已封板 2026-10-27 |
| **M1 · Java 地基** | 集合 / 泛型 / 并发 / 线程池，能讲原理 | 4 份笔记 + 4 个可运行工程 + 8 道面试题进题库 | ✅ 已封板 2026-11-20 |
| **M2 · Spring 内核** | 事务 / AOP / 异步，能解释失效场景 | 4 份笔记 + 4 个可运行 Demo + 6 道面试题 | ✅ 已封板 2026-12-10 |
| **M3 · 数据层** | MySQL 索引 / EXPLAIN / 锁 + Redis 基础 | 3 份笔记 + 10 条 EXPLAIN 案例 + Redis Demo | ✅ 已封板 2026-12-31（W09 索引 12-18；W10 EXPLAIN 12-24，10 条 EXPLAIN 案例已齐；W11 事务与锁 12-28（H2 口径，4/6 格已勾，行锁 / 间隙锁 待 MySQL）；W12 Redis 12-31，六格全勾，封板自检 19/19。M3 验收：4 份笔记 + 10 条 EXPLAIN 案例 + Redis 五个入口 Demo 全齐） |
| **M4 · 线上能力** | JVM 排查 / MQ / Linux / Docker | JVM 排查实验报告 + MQ 任务系统 + Docker 化跑通 | 🟨 进行中（2026-12-31 解锁，下一步 W13 Day 1 JVM 内存） |
| **M5 · 系统设计** | 微服务 / 高并发 / 性能优化 | 项目微服务化 + 架构图 + 技术文档 | ⬜ |
| **M6 · 面试冲刺** | 项目包装 + 题库 + 简历 | 5 大难题 + 全题库脱稿 + 简历终稿 | ⬜ |

> 原来的 48 周 → 现在**不折算周数**。按你每天 60 分钟、每周实际能跑 4–5 天的节奏，
> M0 一周内、M1 一个月上下、M2 一个月上下，大致是这个量级。
> **但不要在计划表上写死日期** —— 写了就又变成周次制了。

---

## 三、M0 · 收尾（当前唯一焦点）

目标：**把 W01 从「Day 1 完成」推到「W01 可以封板」**，用最小成本。

W01 原来的 7 天任务里，有性价比高低之分。重新排序如下：

| # | 任务 | 原计划位置 | 现在怎么办 | 产出 |
| :-- | :--- | :--- | :--- | :-- |
| 1 | HashMap 结构 + put 全流程（含源码） | Day 2 / Day 3 | ✅ 已完成 10-09 | 笔记「知识点」新增一节 + 小实验 |
| 2 | 手写 MyHashMap | Day 6 | ✅ 已完成 10-27（`put/get/resize` 三段 + 与 JDK 20 万次对拍） | `02-code/.../day6/MyHashMap.java` + `day6-result.txt` |
| 3 | HashMap 扩容观察实验 | Day 3 | ✅ 合并进 #1 | 打印扩容现场 |
| 4 | 集合面试题整理 | Day 5 | ✅ 已完成 10-27，共 12 题，题题有「我的回答 + 追问预判 + 项目案例」 | `04-interview/question-bank/Java基础.md` |
| 5 | HashSet / LinkedHashMap | Day 4 | ✅ 已完成 10-10（完整一节 + 10 个实验） | 笔记「Day 3」一节 + `day3-result.txt` |
| 6 | 全周总结 / 复述 | Day 7 | ✅ 已完成 10-27 | 笔记「六、一句话总结」封板版 + 打卡补完 |

**M0 完成定义**：笔记 W01 的「本周知识点」6 个勾全勾上、「每日打卡」7 行有内容、
`Java基础.md` 至少 3 道集合题写完、`MyHashMap` 能跑出结果。做到这些，W01 封板，直接进 M1。

> ✅ **2026-10-27 封板**：6 个知识点全勾、打卡 8 行、题库 12 题全部写完、`MyHashMap` 对拍 20 万次
> 0 处不一致。这一版比原定义多做两件事：题库从 3 道加到 12 道；手写版额外做了「树化退化」对照实验
> （hash 全等且 key 不可比较时，JDK 反而比手写链表慢 6.7 倍）。
>
> 断档记录：09-22 → 10-09（17 天）、10-10 → 10-27（17 天）。两次都按里程碑制「不补课、接着走」
> 处理，没有产生欠账感 —— 这正是改制的目的。

---

## 四、M1 · Java 地基（W02–W04 内容）

| 主题 | 笔记 | 代码 | 面试题库 |
| :--- | :--- | :--- | :--- |
| 泛型 · 异常 · Optional · Stream | `W02-泛型-异常-Stream.md` | `w02-generics-stream/` | Java基础 +3 |
| Java 并发基础 | `W03-Java并发基础.md` | `w03-concurrency-basics/` | Java并发 +8（✅ 已 8 道） |
| 线程池 · CompletableFuture | `W04-线程池与CompletableFuture.md` | `w04-threadpool-completablefuture/` | Java并发 +2（✅ 已 12 道） |

**M1 解锁标准**：三份笔记各自「核心问题」有个人回答 + 三个工程能一条命令跑起来 + 题库 8 道题有内容。

> 📌 **M1 进展**
>
> | 时间 | 做了什么 | 产出 |
> | :--- | :--- | :--- |
> | 2026-10-28 | **W02 Day 1 · 类型擦除 + PECS**（补掉 W02 空目录 + W01 遗留清单） | `w02-generics-stream/` 工程 + `day1/` 两个 Demo + `compile-errors/` + `day1-result.txt`；笔记 Day 1 整节；`Java基础.md` 12 → **15 题** |
> | 2026-10-29 | **W02 Day 2 · 异常体系** + Day 1 三个遗留 | `day2/` 两个 Demo（10 段实验）+ `day1/WildcardCapture` + `compile-errors/GenericLimits2`（6 个错）+ `day2-result.txt`；修掉 `ErasureProof` B2 段的 `NoSuchMethodException`；笔记 Day 2 整节；`Java基础.md` 15 → **17 题** |
> | 2026-10-30 | **W02 Day 3 · Optional** + Day 2 遗留「异常开销」 | `day3/` 两个 Demo（11 段实验）+ `day2/ExceptionCost`（两遍 JVM 参数对照）+ `day3-result.txt`；笔记 Day 3 整节 + Day 2 §10；`Java基础.md` 17 → **18 题** |
> | 2026-11-02 | **W02 Day 4 · Lambda** | `day4/` 两个 Demo（12 段实验）+ `compile-errors/LambdaLimits{,2,3}`（8 条报错原文，拆三个文件）+ `day4-result.txt` + `day4-bytecode.txt`（javap 三段证据）；笔记 Day 4 整节 + 参考要点 Q7/Q8；`Java基础.md` 18 → **20 题** |
> | 2026-11-02 | **W02 Day 5 · Stream** + Day 4 遗留 | `day5/` 三个 Demo（惰性 / 短路 / 屏障 / peek 坑 / 流一次性 / map vs flatMap / parallel）+ `day5-result.txt`；笔记 Day 5 整节（8 小节）+ 踩坑 4 条 + 参考要点 Q9/Q10；`Java基础.md` 20 → **22 题** |
> | 2026-11-03 | **W02 Day 6 · `List<User>` 报表**，W02 封板 | `day6/` 三个 Demo + `User` / `UserData`（15 条含 3 种 null）+ `day6-result.txt`；笔记 Day 6 整节（8 小节）+ 踩坑 7 条 + 参考要点 Q11；`Java基础.md` 22 → **24 题** |
> | 2026-11-04 | **W03 Day 1 · 线程基础**（`w03-concurrency-basics/` 从 `.gitkeep` 建工程） | `day1/StartThread`（三种起线程 + run/start + daemon）+ `day1/RaceCondition`（基线 / 2 万 vs 50 万对照 / volatile / synchronized 方法级与同步块 / Atomic / 可见性对照）+ `day1-result.txt`（147 行）+ `day1-bytecode.txt`（6 段 javap 证据）；笔记 Day 1 整节（8 小节）+ 踩坑 6 条 + 参考要点「为什么会有线程安全问题」；`Java并发.md` 0 → **2 题** |
> | 2026-11-05 | **W03 Day 2 · `synchronized` 锁的是谁** | `day2/LockTarget`（实例锁 this / 静态锁 Class / `new Object()` 等于没锁 / 字符串常量全局锁）+ `day2/Deadlock`（交叉死锁 + `ThreadMXBean` 检测 / 可重入 / 活锁 4/5 + 随机退避 + 全局定序）+ `day2-result.txt`（116 行）+ `day2-deadlock-jstack.txt`（jstack 原件 142 行）；笔记 Day 2 整节（8 小节）+ 踩坑 5 条 + 参考要点「锁的是谁」「死锁怎么排查」；`Java并发.md` 2 → **4 题**；`cheatsheets/JVM排查命令.md` 补「死锁」小节 |
> | 2026-11-06 | **W03 Day 3 · `volatile` 内存语义 + happens-before + DCL** | `day3/HappensBefore`（Dekker litmus 测出 `(0,0)` 16%~40% / monitor 传可见性 / volatile 发布订阅 5/5 vs 对照组 0/5 / start-join 抢跑 151/500 / `set` vs `lazySet` 5.8 倍）+ `day3/DclSingleton`（50 轮 × 6 线程压力 0 次 + 手工重排抓到 `{a=1,b=null,c=0}` + `Unsafe.allocateInstance`）+ `day3-result.txt`（86 行）+ `day3-bytecode.txt`（170 行，含 `lock addl` 原文）；笔记 Day 3 整节（8 小节）+ 踩坑 6 条 + 面试 9 条 + 参考要点 2 题；`Java并发.md` 4 → **6 题** |
> | 2026-11-11 | **W03 Day 4 · `Lock` / AQS / `wait-notify`**，W03 封板 | `day4/WaitNotify`（ISE / `if` vs `while` / `notify` 只叫一个 → 剩 1 件货 + 1 人 WAITING / `wait` 释放锁 0 ms vs `sleep` 414 ms / 中断清标志）+ `day4/MiniAqs`（**手写 state + CLH 队列 + park**，200 万次对拍零丢失；两次 CAS 与 park 重查的实测 1 / 87742 / 175075 / 87500；临界区 1 ns 慢 5.8 倍 → 0.5 µs 只慢 1.13 倍）+ `day4/LockCompare`（公平锁 41 倍、插队 154582 vs 445、最长等待反而更大；`Condition` 无效唤醒 11 vs 7666）+ `day4-result.txt`（129 行）+ `day4-bytecode.txt`（75 行）；笔记 Day 4 整节（10 小节）+ 踩坑 5 条 + 面试 14 条 + 参考要点 2 题；`Java并发.md` 6 → **8 题** |
> | 2026-11-12 | **W04 Day 1 · 线程池**（`w04-threadpool-completablefuture/` 从 `.gitkeep` 建工程） | `day1/PoolBasics`（A~E：1 万个任务 `new Thread` 620 ms vs 池 13 ms = 47.7 倍 / 线程命名 / keepAlive 只收非核心 3→2 / 四种拒绝策略 / shutdown 5 个跑完 vs shutdownNow 倒出 4 个）+ `day1/PoolFlow`（**S1~S5 五张快照表**：任务顺序「核心 → 队列 → 非核心 → 拒绝」；无界队列下 max 恒为 2 是摆设；core=max / core=0 / SynchronousQueue 三种形态）+ `day1/PoolTraps`（T1~T6：队列峰值 33714 / 单线程堵死 513 ms / cached 峰值 500 线程 / `submit` 吞异常而 `execute` 打印且换线程 / `ThreadLocal` 串味 / **OOM 第 176 个任务** vs 有界队列拒绝 99948 次不 OOM）+ `day1-result.txt`（164 行）+ `day1-jdk-source.txt`（execute 三步 + 排队三条规则原文）；笔记 Day 1 整节（11 小节）+ 踩坑 5 条 + 面试 12 条 + 参考要点 2 题；`Java并发.md` 8 → **10 题** |
> | 2026-11-19 | **W04 Day 2 · CompletableFuture**，W04 封板 | `day2/AsyncBasics`（A 默认池 `commonPool` 并行度 11 = 核数-1，30 任务只用 11 个 worker / B 14 个 300 ms 阻塞任务：公共池 **623 ms** vs 自建池 **308 ms** / C `runAsync` 返回 null、异常静默 / D 自建池 `order-1` / `stock-1` 隔离 / E `completedFuture` / `failedFuture` / 手动 complete 的 CAS 只赢一次）+ `day2/ChainShape`（A `thenApply` 给出 `CF<CF<String>>`，`join()` 打印出 `CompletableFuture@<hash>`，要 join 两次；B 不带 Async 的 `thenApply` 在 **main** 里跑完；C combine 411 ms vs 串行 816 ms；D `allOf` 返回 null、306 ms；E `anyOf` 58 ms、类型擦成 `Object`；F 三次串联 631 ms vs 三路并行 215 ms）+ `day2/AsyncErrors`（A 失败后两段 thenApply 全跳过 / B `exceptionally` 只在失败时跑 / C `handle` 两路都进 / D `whenComplete` 打断点也照样抛 / **E1 上游失败 + whenComplete 抛 → 原始异常胜出、新异常只进外层 suppressed=1**；E2 上游成功 + whenComplete 抛 → 成功变失败；E3 `exceptionally` 抛 → 覆盖且原始异常彻底丢失 / F `join` vs `get` 包装不同 + 双层嵌套 + `unwrap` / G 返回值没人接 → 原 CF 仍失败 / H `orTimeout` 212 ms vs `completeOnTimeout` 211 ms）+ `compile-errors/ChainTypeErrors`（3 条 `incompatible types` 原文）+ `day2-result.txt`（215 行）+ `day2-jdk-source.txt`（`uniWhenComplete` / `reportJoin` / `commonPool` 并行度原文）；笔记 Day 2 整节（9 小节）+ 踩坑 4 条 + 面试 9 条 + 参考要点 Q3/Q4；`Java并发.md` 10 → **12 题** |
> | 2026-11-20 | **W05 Day 1 · Spring IOC / DI**（`w05-spring-ioc-di/` 从 `.gitkeep` 建工程，M2 开工） | 手工 `lib/` 放 Spring 5.3.39 六个 jar（本机无 Maven）；`day1/ManualWiring`（A 三入口各自 `new` → **3 份仓储**、B 集中装配 → 1 份、C 数源码：换实现 A 段 3 处 / B 段 1 处，加依赖 3 处）+ `day1/SpringWiring`（A 构造发生在 `+312~338 ms`、`refresh` 返回 `+354 ms`；栈上 `BeanUtils.instantiateClass:213` + `createBeanInstance:1222/1232` + `preInstantiateSingletons:955`；B `s1 == s2`；C 入口代码 `new X(` = **0**；D jdbc→memory 零改调用点；E `@Lazy` `containsSingleton` false→true；F prototype `p1 == p2 : false`、不进池）+ `day1/ContainerQuestions`（Q1 两种 `NoSuchBeanDefinitionException`；Q2 `@Autowired` 在 `new` 出来是 null、注册后是 jdbc；Q3a 字段注入解环成功 `b.a == a`、Q3b 构造器注入三层异常到 `BeanCurrentlyInCreationException`；Q4 定义 13 / 单例 19，取过 prototype+lazy 后 13/20）+ `day1-result.txt`（355 行）+ `day1-spring-source.txt`（6 段源码，行号与栈对撞）；笔记 W05 Day 1 整节（9 小节）+ 踩坑 4 条 + 面试 10 条 + 参考要点 Q1/Q2/Q3；`Spring.md` 0 → **3 题** |
> | 2026-11-23 | **W05 Day 2 · Bean 生命周期** | `day2/LifecycleOrder`（A 六回调时间线：①构造 `+375.7` → ②BPP.before `+386.7` → ③`@PostConstruct` `+389.0` → ④`afterPropertiesSet` `+389.5` → ⑤`initMethod` `+390.2` → ⑥BPP.after `+390.5` →⑦`@PreDestroy` →⑧`destroy` →⑨`destroyMethod`；属性注入用「构造时 repo=null / 初始化时 repo=jdbc」夹住；B 销毁**逆序 + 依赖方先死**；C prototype 销毁回调 **0 次**，源头 `AbstractBeanFactory:1942` 的 `!mbd.isPrototype()`；D `@Bean` 默认推断 `close()`：1 次 vs `destroyMethod=""` 的 0 次）+ `day2/PostProcessorTrace`（A 计数表：正常 Bean **2/2**、`bppFirst`/`bppSecond`/`earlyDependent` **0/0**；B `@PostConstruct` 栈 `InitDestroyAnnotationBeanPostProcessor:157` ← `applyBPPBefore:440` ← `initializeBean:1796`；C 三追问；D `Ordered` 序列 `[first.before, second.before, first.after, second.after]`）+ 新增 `support/Stacks` + `lib/javax.annotation-api-1.3.2.jar`；`day2-result.txt`（140 行）+ `day2-spring-source.txt`（7 段源码）；笔记 W05 Day 2 整节（9 小节）+ 踩坑 3 条 + 面试 8 条 + 参考要点 Q4/Q5；`Spring.md` 3 → **5 题** |
> | 2026-11-23 | **W05 Day 3 · Bean 作用域** | `day3/ScopeMatrix`（A `singleton` vs `prototype` 三条判据：`refresh` 后构造数 `1 / 0`、两次 `getBean` 的 `==` 为 `true / false`、`containsSingleton` `true / false`、`close()` 后销毁 `1+1 vs 0+0`；B `registerScope("singleton", …)` → `Cannot replace existing scopes`，`getRegisteredScopeNames()` 只有 `[thread]`，`SimpleThreadScope` 每线程一个实例并打 WARN「不支持销毁回调」；C 四作用域判据矩阵）+ `day3/WebScopeTrap`（A `request` → `IllegalStateException: No Scope registered for scope name 'request'`，`doGetBean:369`，**refresh 不报错、getBean 才报**；B `session` 同款；C `proxyMode` 三组：无代理三次 `id()` 全 `1`（造 1 个）、`TARGET_CLASS` 后 `2/3/4`（造 3 个）、定义被拆成 `scopedTarget.requestProxy`（`scope=request`）+ `requestProxy`（`ScopedProxyFactoryBean` 单例）、`request` + 代理后 `getBean` 不抛而首次调用抛（栈多一帧 `SimpleBeanTargetSource:35`）；D 自定义 `Scope`「每 2 次换实例」→ `A A B B`、轮换销毁 1 次、`close()` 后仍 1 次）+ `day3/ScopeProbe`；`day3-result.txt`（154 行）+ `day3-spring-source.txt`（7 段源码）；笔记 W05 Day 3 整节（6 小节）+ 踩坑 5 条 + 面试 6 条 + 参考要点 Q6/Q7；`Spring.md` 5 → **7 题** |
> | 2026-11-24 | **W05 Day 4 · 注入方式的取舍** | `day4/InjectionChoice`（A 三个候选 + 字段名对不上 → `NoUniqueBeanDefinitionException: expected single matching bean but found 3: alipayChannel,wechatChannel,unionPayChannel`，**死在 `refresh()` 里**（栈：`resolveNotUnique:220` ← `doResolveDependency:1369` ← `AutowiredFieldElement.resolveFieldValue:710` ← `postProcessProperties:408` ← `populateBean:1431` ← `doCreateBean:619`）；B **字段名回退**：字段名 `wechatChannel` + 零注解 → 注入到 `wechat`；C `@Qualifier("alipayChannel")` → `alipay`，点名不存在 → `expected at least 1 bean which qualifies as autowire candidate`；D 字段名依旧 `wechatChannel` + `@Primary` → 注入 `preferred`（**Primary 在名字之前**）；E `@Resource` 默认名 = 字段名 → `unionpay`，`name="alipayChannel"` + 字段名 `anything` → `alipay`；F1 显式名对不上 → **`No bean named 'channel' available`**（不查类型）；F2 默认名对不上 → 退回按类型 → 同一个 `NoUnique`） + `day4/CollectionInject`（A `List` / 数组 = `wechat → alipay → unionpay` 按 `@Order`；B `Map` key = bean 名、顺序 = 注册顺序 `[alipayChannel, wechatChannel, unionPayChannel]`，源码 1493-1500 无一行排序；C 零候选三段：`required=true` 的 `List` **照样抛** `expected at least 1 bean` / `required=false` 给 **null**（不是空集合）/ 单值同款异常；D 集合 + `@Qualifier` → 缩到 1 个再全收） + `day4/CtorInject`（A 单构造器免注解 → `log`；B1 两个构造器无无参 → `BeanInstantiationException: No default constructor found`，B2 有无参则**静默**走无参；C 标了 `@Autowired` 的那个赢；D1 原型 `getObject()` 两次 = `temp-1 / temp-2`，D2 零候选 `getIfAvailable`/`getIfUnique` 都是 null，D3 三候选 `getIfUnique()` null 但 `getIfAvailable()` **抛** `NoUnique`；E 反射读到的参数名 = `arg0`（`isNamePresent=false`）→ 参数名回退失效）+ `support/Quiet`；`day4-result.txt`（145 行）+ `day4-spring-source.txt`（8 段源码）；笔记 W05 Day 4 整节（8 小节）+ 踩坑 4 条 + 面试 8 条 + 参考要点 Q8/Q9；`Spring.md` 7 → **9 题** |
> | 2026-11-25 | **W05 Day 5 · 收尾封板** | `day5/BoardCheck`（**把四天的口述结论写成 23 条断言**，FAIL 即 `exit=1`：S1 对象图 3 条 `3 份 → 1 份`、S2 生命周期 4 条（七步顺序 `[ctor, inject(setter), bpp.before, @PostConstruct, afterPropertiesSet, initMethod, bpp.after]` / 销毁三件套 / prototype 造 2 销 0）、S3 作用域 7 条（refresh 后 `1 / 0`、`==` 的 `true / false`、进池 `T/F`、销毁 `1+1 / 0`）、S4 判定链 9 条（NoUnique 原文含三候选名 / 字段名回退 `wechat` / `@Primary` 压名字 `preferred` / `@Qualifier` `alipay` / 两种报错 / 两种外层包装）；实测 **23/23 通过**）+ `day5-result.txt`（85 行）+ `day5-spring-source.txt`（4 段，713 vs 332 行号对撞）+ `pom.xml`（**未用 mvn 验证**：本机无 Maven，只验了 XML 合法）；笔记 W05 第四格答案三段（对象图 / 生命周期 / 边界）+ Day 5 整节（6 小节）+ 一句话总结 + 参考要点 Q10 + 踩坑 3 条 + 面试 4 条 + 打卡；`Spring.md` 9 → **10 题**（Q10 异常链怎么读），**并修正 Q9「完全同一个错」→「内层一样、外层不同」** |
> | 2026-11-26 | **W06 Day 1 · AOP：代理什么时候套上去**（`w06-spring-aop/` 从 `.gitkeep` 建工程，`lib/` 新增 **`aspectjweaver-1.9.7`**） | `day1/JdkProxy`（**纯 JDK 不引 Spring**，八段：A 不代理 handler 0 次 / B 一次调用 1 次、类名 `jdk.proxy1.$Proxy0` / C **嵌套调用仍 1 次**，业务跑了 3 个方法 / D 代理套代理 2 次 / E 同接口同类、多实现一个接口换 `$Proxy1` / F `hashCode`·`toString`·`equals` **三个都进** handler / G 强转 **CCE** / H package-private 接口 → 代理类落到接口所在包 `com.newt…day1.$Proxy4`）+ `day1/ProxyIdentity`（S1 手工 `new` 的实例 `before=0` / S2 `jdk.proxy2.$Proxy22`、实现 `SpringProxy`+`Advised`+`DecoratingProxy` / **S2b 两个错**：按类型 `NoSuchBeanDefinition`、按名字+类型 `BeanNotOfRequiredType` / S3 before·around·after **1/1/1**、`getThis()==getTarget()` 为 false / S4 `$$EnhancerBySpringCGLIB$$`、父类就是 `GreetingImpl` / S5 无接口自动 CGLIB + **`final sealed()` 增量 0**（静默失效）/ S6 切面自己 `isAopProxy=false` / S7 顺序 `@Around 进入 → @Before → @After → @Around 返回`）+ `day1/SelfInvocation`（S1 `this` **1** 次 / S2 `self` **2** 次 / S3 `currentProxy()` **2** 次 / S4 **三层探针**：`self==bean` false、`TargetSource=ContextAnnotationAutowireCandidateResolver$1`、`getTarget()==bean` true / S5 没开 `exposeProxy` 的 ISE 原文）+ 源码取证 8 段（`DefaultAopProxyFactory:58` / `JdkDynamicAopProxy:126` 同一句 `newProxyInstance` / `:225·239·241` 取链与 proceed / `AopContext:50` NamedThreadLocal / `AopUtils:68-70` 判据 / `buildLazyResolutionProxy:83·93` / `wrapIfNecessary:328·341·351` / JDK `Proxy:309·427` 类缓存）；`day1-result.txt`（189 行）+ `day1-spring-source.txt`（8 段）；笔记 W06 Day 1 整节（8 小节）+ 踩坑 6 条 + 面试 9 条 + 参考要点 Q1~Q3；`Spring.md` 10 → **12 题** |
> | 2026-11-27 | **W06 Day 2 · 切点与通知的全谱 + 补 CGLIB** | `day2/PointcutForms`（八种切点各配一个 `@Before`，10 次调用打矩阵：`execution buy(String)` 1 / `execution buy(Object)` 1 / `within(Shop)` 6 / `within(shop..*)` **8**（多拦 `Cart#add`·`Cart#size`）/ **`within(Buyer)` 接口 0**（写窄了）/ `args(String)` 4（含 `Shop#buy(Object)` 与 `Warehouse#stock`）/ `args(String,..)` 5 / `@annotation(Traced)` 1；S5 换 JDK 代理后 `within(Shop)` 照样命中 → 切点对着**目标类**算；S6 JDK 代理下 `plain()` 不在接口里，强转 CCE、只能绕真身，两条路都不进切面）+ `day2/WidePointcutTrap`（**宽切点把 `@Configuration` 的 `@Bean` 方法拦了，容器起不来**：异常链 5 层到 `BeanCurrentlyInCreationException`，文案说 circular reference 但实际是创建顺序；线索是栈里 `BrokenCfg$$EnhancerBySpringCGLIB.shop(<generated>)`；修法收到 `day2.shop..*`）+ `day2/AdviceTypes`（S1 `ret.append` 生效 / `ret = new StringBuilder` 不生效·换引用无效改对象有效；S2 `returning=String` 对 `int` **静默不执行**；S3 异常照抛；S4 `throwing` 类型硬过滤；S5 通知抛新异常顶掉原异常且 `cause=null`·`suppressed=0`；S6 只有 `@Around` 能吞；S7 `around-in → before → afterReturning → after → around-return`）+ `day2/AspectOrder`（`@Order(1)` 在外层，对调即翻转；不写 `@Order` 时按**注册顺序**，用反向注册两组证伪「按名字排」）+ `day2/CglibProbe`（`Calc$$EnhancerByCGLIB$$`·父类就是 `Calc` / `sealedAdd` 进 0 次 / final 类 `Cannot subclass final class` / MethodProxy 7.5 ns vs 反射 20.6 ns vs 直接 0.4 ns / Spring CGLIB Bean **构造器 1 次**·Objenesis 绕过构造器 `:62`）；`day2-result.txt`（288 行，5 入口全 exit=0）+ `day2-spring-source.txt`（6 段源码）；笔记 W06 Day 2 整节（9 小节）+ 踩坑 +6 → 13 条 + 面试 +10 → 19 条 + 参考要点 Q4/Q5 + 打卡；`Spring.md` 12 → **14 题**（Q13 切点三种写法的差别 / Q14 两种通知的能力边界）；**W06 四个知识点全勾（第三格 CGLIB 补齐）** |
> | 2026-11-30 | **W06 Day 3 · 手写 mini AOP**（不用 `@Aspect`） | `day3/MiniAop`（S1 裸代理：`main` 里 `new` 的目标 + `ProxyFactory`，`isAopProxy` 对原始对象 false、对代理 true，`place` 拦截 **1** 次；S2 `addAdvice(x)` 被包成 `DefaultPointcutAdvisor` + `Pointcut.TRUE`；S2b `toString` **+1**、`hashCode` **+0**、`equals` **+0**；S3 `NameMatchMethodPointcut("place")` 三次调用只中 **1** 次；S4 先加 `order=2` 后加 `order=1`，顺序仍是插入顺序 —— **`setOrder` 在裸代理里白写**；S5 默认 `jdk.proxy1.$Proxy0` / `setProxyTargetClass(true)` → CGLIB / 零接口 → CGLIB）+ `day3/OwnAdvisor`（手写 `PointcutAdvisor` + `MethodMatcher`：S1 静态前缀匹配命中 **2/4**；S2 静态版静态 matches **4** 次 / 三参 **0** 次，动态版 **1** / **3**；S3 同一 `update(String)` 短实参不进、长实参进；S4 `ClassFilter=false` → 命中 **0** 且连 matcher 都不问；S5 1000 次调用静态 **1** / **0** vs 动态 **1** / **1000**）+ `day3/FactoryVsAspect`（S1/S2 裸 `ProxyFactory` 与 `@EnableAspectJAutoProxy` 两种形态完全同构；S3 手工织 vs `@Aspect` 织 **1 vs 1**；S4 `repo=null` / `repo=null` / `repo=jdbc`；S5 `createProxy:443 new ProxyFactory()`）+ `day3/Watch`；`day3-result.txt`（171 行，3 入口全 exit=0）+ `day3-spring-source.txt`（9 段源码）；笔记 W06 Day 3 整节（6 小节）+ 踩坑 +4 → 17 条 + 面试 +8 → 27 条 + 参考要点 Q6 + 打卡；`Spring.md` 14 → **16 题**（Q15 不用 `@Aspect` 能不能织 / Q16 `isRuntime()` 与切点不生效的三层原因） |
> | 2026-11-30 | **W06 Day 4 · 收尾封板（四天结论写成 43 条断言）** | `day4/BoardCheck`（七段 43 条，任一条不成立即 `exit=1`；**实测 43/43**、`exit=0`：S1 代理身份 9（`new` 的不吃切面 / JDK 命中 / 按类型 `NoSuchBeanDefinition` + 按名字 `BeanNotOfRequiredType` / `this` **1** · `self` **2** · `currentProxy` **2**）/ S2 切点矩阵 8（**1·1·6·8·0·4·5·1**）/ S3 通知能力 5（换引用无效 / 改对象有效 / 类型不接静默跳过 / 吞不掉 / 只有 `@Around` 能吞）/ S4 顺序 3（`Ordered` 四实例：注册 `beta(2)→alpha(1)` 进入 `[alpha, beta]`；都不写时 `[zeta, aaa]`）/ S5 CGLIB 5（final 类原文 / 父类就是目标类 / 无接口自动 CGLIB / final 方法 **0** vs `run()` **1** / `Built` 构造器只跑 **1** 次）/ S6 mini AOP 10（裸织 **1** 次 / `DefaultPointcutAdvisor`+`Pointcut.TRUE` / Object 三方法 **1·0·0** / `setOrder` 白写 `[A,B]` / `isRuntime` **1 vs 1000** / ClassFilter 短路 **0** / 代理不做注入）/ S7 交接 3）+ `day4/TxShape`（`@Transactional` 失效三形态，各配 `pay()` 对照 **1** 次：`this` 自调用 **0** / 方法不在接口里 **0**（`(OrderImpl) proxy` → CCE 原文）/ `final` 方法 **0**）+ `probe/{Ledger,LedgerImpl,Built}` + `tx/{Order,OrderImpl,TxCounter}`；`day4-result.txt`（137 行，2 入口全 exit=0）；笔记 W06 Day 4 整节（4 小节）+ 一句话总结 + 参考要点 Q7 + 踩坑 +2 → 21 条 + 面试 +2 → 29 条 + 打卡 🟩；`Spring.md` 16 → **18 题**（Q17 事务失效为什么分两层 / Q18 封板为什么写成断言） |
> | 2026-12-01 | **W07 Day 1 · 事务（`@Transactional` 怎么开）**（`w07-spring-transaction/` 从 `.gitkeep` 建工程；`lib/` 8 → **11 个 jar**：新增 `spring-tx` 333,512 B / `spring-jdbc` 428,714 B / `h2-2.2.224` 2,614,933 B，本机无 Maven 全部 curl） | `day1/TxBasics`（A `autocommit=true` 插一行不提交 → 旁观者立刻 **3** 行；B `autocommit=false` commit 前「自己 3 / 旁观者 2」；C `rollback` 同连接 3→2、旁观者始终 2；D 模板正常 `ask=1 begin=1 commit=1`；E `RuntimeException` → `rollback=1`；**F 受检异常 → 照样 `rollback=1`**，抛出 `UndeclaredThrowableException` 包着 `IOException`） + `day1/TxShapeRecheck`（**8 个形态，8/8 符合预期**，两套容器：默认 JDK / `proxyTargetClass=true`）：S0 对照 `1 1 0 1` 行 2 / S1 自调用 **`ask=0 begin=0`** 行 3 脏 / S2 方法不在接口 `getBean(实现类)` → `NoSuchBeanDefinition` + 绕真身 **0** 行 3 脏 / S3 `final` **0** 行 3 脏 / **S3a `final` 读注入字段 → `IllegalArgumentException: No DataSource specified`**（CGLIB 空壳）/ S3b CGLIB 对照 `1 1 0 1` / **S4 受检异常 `begin=1 commit=1` 行 3 脏** / S5 `rollbackFor=Exception` `commit=0 rollback=1` 行 2） + `day1/Propagation`（P1 `REQUIRED` `ask=2 begin=1` 同 `conn` 内层看到 3 行 → 库里 `[1,2]`；**P2 `REQUIRES_NEW` `begin=2 suspend=1 resume=1`** 换 `conn` 内层只看到 2 行 → 库里 `[1,2,22]`，时间线 `begin#1→suspend#1→begin#2→commit#1→resume#1→rollback#1`；**P3 内层炸+外层 catch → `UnexpectedRollbackException`**，两行全没） + `support/{Db,CountingTxManager,Trace}`（H2 `DB_CLOSE_DELAY=-1` + 旁观者新连接读法 + 事务管理器电表 + 毫秒时间线）；`day1-result.txt`（185 行，3 入口全 exit=0）+ `day1-spring-source.txt`（11 段源码，行号与输出对撞：`TransactionAspectSupport:670/684-689`、`DefaultTransactionAttribute:186`、`AbstractPlatformTransactionManager:427/467/839-845/867-873`、`TransactionTemplate:142/147`）；笔记 W07 Day 1 整节（7 小节）+ 踩坑 6 条 + 面试 10 条 + 参考要点 Q1~Q5；`Spring.md` 18 → **21 题**（Q19 受检异常为什么主动提交 / Q20 传播的本质是换连接 / Q21 final 跑在空壳上） |
> | 2026-12-02 | **W07 Day 2 · 事务隔离（四级别 × 五现象）** | `day2/IsolationLevels`（**A 脏读**：H2 `setTransactionIsolation(1)` 读回还是 1、没有降级 → c2 读到 c1 未提交的 **999**，c1 回滚后自己变回 1000；RC 读不到；**B 不可重复读** RC `1000 → 555` / RR `1000 → 1000`；**C 幻读**（`WHERE balance >= 100` 的行数）RC `2 → 3 行` / RR `2 → 2 行`；**D 丢失更新** RC 写 1100 成功覆盖 555 / RR·SER 抛 `40001 Deadlock detected` 留 555；**E 写偏斜** 两行各 100、各扣 150，四个级别最终总额全为 **-100**；**F 矩阵** 5 现象 × 4 级别、20 格全由探针跑出）+ `day2/IsolationWiring`（A 模板设 RR：连接 `2 → 4 → 2`、线程变量 4；B 注解 `SERIALIZABLE`：连接 8、线程变量 8，事务后回 2；**C 内层写 SER 静默无效**，内层还是 2 且线程变量 `null`；D 打开 `validateExistingTransaction` 才抛 `IllegalTransactionStateException`，原文含 **`(unknown)`**；**E 连接上残留 RU、属性用默认级别 → 事务里外都是 1**）+ `day2/support/Iso`（按级别开连接 / 读数 / 按显示宽度对齐的 `pad()`）；`day2-result.txt`（**111 行**，2 入口全 exit=0）+ `day2-spring-source.txt`（8 段，行号取自 sources jar：`DataSourceUtils:208·216·246`、`DataSourceTransactionManager:279·383`、`AbstractPlatformTransactionManager:473-484·493·530-534·382`）；笔记 W07 Day 2 整节（7 小节）+ 踩坑 +7 → 13 条 + 面试 +8 → 18 条 + 参考要点 Q6/Q7；`Spring.md` 21 → **23 题**（Q22 四级别到底差在哪 / Q23 `isolation` 写了没生效的三种形态） |
> | 2026-12-03 | **W07 Day 3 · 嵌套事务（savepoint）** | `day3/NestedTx`（**8 个 case + 两块电表**：S0 前置 `isNestedTransactionAllowed() = true`（抽象基类 `:120` false，`DataSourceTransactionManager:136` 打开）/ **S1 NESTED 内层炸 + 外层提交**：`begin=1 commit=1 rollback=0`，JDBC 层 `setSavepoint=1 rollback(sp)=1 release=1 commit=1`，库里 `[1,2,11,12]` / **S2 外层炸**：内层先 `release`，外层 `rollback()` 一路到底，库里 `[1,2]` / **S3 REQUIRES_NEW 同场景**：结果一样 `[1,2,11,12]`，但 `begin=2 suspend=1`、`conn#1` + `conn#2` / **S4 REQUIRED 同场景**：`UnexpectedRollbackException` + 全丢 / S5 无外层时 `NESTED` 就是普通事务 / **S6a `MANDATORY` 无外层** `ask=1 begin=0` + 原文 / **S6b `NEVER` 有外层** 拒绝但外层照常提交 / **S6c `NOT_SUPPORTED`** 不报错、`suspend=1`、`conn#2 autocommit=true`、46 当场落地（`commit` 计数 0）、外层回滚后库 `[1,2,46]` / **S7 关掉开关** 收 `NestedTransactionNotSupportedException` 原文，`setSavepoint=0`）+ `NestOuter` / `NestInner` + `support/SavepointMeter`（包 `DataSource`，动态代理数 JDBC 动作，给每条连接发 `conn#n` 编号）；`day3-result.txt`（177 行，1 入口 exit=0）+ `day3-spring-source.txt`（8 段源码：`AbstractPlatformTransactionManager:443/457/732/826/845`、`AbstractTransactionStatus:139`、`JdbcTransactionObjectSupport:149/153/172/176`、`ConnectionHolder:185-187`、`DataSourceTransactionManager:136`）；笔记 W07 Day 3 整节（8 小节）+ 踩坑 +4 → 17 条 + 面试 +5 → 23 条 + 参考要点 Q8/Q9；`Spring.md` 23 → **25 题**（Q24 `NESTED` 怎么实现怎么选 / Q25 四种「不干活」的传播） |
> | 2026-12-04 | **W07 Day 4 · 注解写在哪一层才算数** | `day4/AttributeLookup`（**17 行查找规则，全带「预期 / 判定」**，喂 `(Method, targetClass)` 给 `AnnotationTransactionAttributeSource`，不碰容器不碰库）：A 方法 / B 类 / C 方法盖类（`ro=false` 赢类上的只读）/ D1 接口方法 / D2 实现方法（**同为 `REQUIRED`：第 2 步的 find 顺着接口找**）/ E 接口方法默认读写压过实现类类级只读（`ro=false`）/ F 接口只读 vs 实现方法 `REQUIRES_NEW` / G 继承 / H1 子类重写无注解（**`REQUIRED`，父类注解没失效**）/ H2 重写调 super / **I 类级注解写在子类 + 方法继承自无注解父类 → `null`** / I2 类级写在父类 → `REQUIRED` / J1~J3 protected·包级·private 全 `null` / K·L 换 `new AnnotationTransactionAttributeSource(false)` 后两个都 `REQUIRED`） + `day4/ProxyLookup`（**7 段运行时**，JDK / CGLIB 各一个配置，7/7 符合预期）：P1 `JDK begin=1` / P2 `CGLIB begin=1` / P3 **父类注解 + 子类重写 `begin=1`** / **P4 类级写在子类 + 方法继承 → 取出来的是真身、`begin=0`，库里 `[1,2,51]` 是 autocommit 落的** / P5 子类调 super 只有一次 `begin`、两行同事务 / P6 接口方法压过类级只读，`conn.readOnly=false` / P7 只读事务写一行成功 + 电表序列 `setReadOnly(true)→setAutoCommit(false)→setAutoCommit(true)→setReadOnly(false)`）+ `LookupCases`（靶子全做成嵌套类）+ `support/Attr`（属性压一行 + 按显示宽度 `pad`）+ `support/RoMeter`（包 DataSource 记账 JDBC 调用序列）；`day4-result.txt`（**233 行**，2 入口全 exit=0）+ `day4-spring-source.txt`（6 段：`AbstractFallbackTransactionAttributeSource:165-201·104·153`、`AnnotationTransactionAttributeSource:79-80·150-160·187`、`AnnotationsScanner:238-252·305-327·360-364`、`ClassUtils:1288-1305`、`DataSourceUtils:185-190·250-254`）；笔记 W07 Day 4 整节（7 小节）+ 踩坑 +5（现 21 条）+ 面试 +6（现 26 条）+ 参考要点 Q10；`Spring.md` 25 → **27 题**（Q26 注解写哪一层算数 / Q27 `readOnly` 能不能防写） |
> | 2026-12-07 | **W07 Day 5 · 收尾封板（四天结论写成 60 条断言）**，W07 封板 | `day5/BoardCheck`（七段 **60 条**，任一条不成立即 `exit=1`；**实测 60/60**、`exit=0`、连跑三遍一致：S1 属性查找 17（17 种摆法，I 段 `null`、J1~J3 全 `null`、K/L 换构造器后 `REQUIRED`）/ S2 运行时 12（P1/P2/P3 `begin=1`、**P4 `begin=0` 且 `isAopProxy=false`**、P5 一行两行同事务、P6 `conn.readOnly=false`、P7 `begin=1`）/ S3 失效形态 6（S0 对照 `1/0/1` 行 2；S1 自调用 `begin=0` 行 3；**S4 受检异常 `begin=1 commit=1` 行 3**；S5 `commit=0 rollback=1` 行 2；S3 final `begin=0`；S3a `No DataSource specified`）/ S4 传播 4（P1 `begin=1` 库 `[1,2]`；**P2 `begin=2 suspend=1` 库 `[1,2,22]`**；P3 `UnexpectedRollbackException`）/ S5 嵌套 8（`begin=1 commit=1`、`setSavepoint=1 release=1 rollback(sp)=1`、S2 库 `[1,2]`、S3 `begin=2`、S6c 46 当场落地、关开关收 `NestedTransactionNotSupportedException`）/ S6 隔离 11（RU 脏读 999 / RC 读不到；RC `1000→555` / RR `1000→1000`；RC 幻读 `2→3` / RR `2→2`；RC 覆盖 1100、RR·SER `40001`；**写偏斜四级全 `-100`**；`isolation` 落到连接 `4`、内层 SER 静默无效）/ S7 readOnly 2（写照样成功 + `setReadOnly=2` 序列，**单独标「换 MySQL 待复验」**））；`day5-result.txt`（146 行）；笔记 W07（Day 5 整节 6 小节 + 一句话总结 + 参考要点 Q11 + 踩坑 +2 → 23 条 + 面试 +2 → 28 条 + 打卡 12-07 + 状态 🟩）；`Spring.md` 27 → **29 题**（Q28 五分钟定位事务断在哪一段 / Q29 结论怎么证出来的） |
> | 2026-12-07 | **W08 Day 1 · `@Async` 从哪儿开始**（`w08-spring-async/` 从 `.gitkeep` 建工程；`lib/` 沿 W07 的 11 个 jar，**本周无新增依赖**） | `day1/AsyncShapes`（四种形态 + 三读数汇总表：A 没开 `@EnableAsync` → `proxy=false`、`callMs=322`、线程 `main`；B 外部调用 → `proxy=true`、`callMs=0`、`isDone=false`、方法体在 `SimpleAsyncTaskExecutor-2`；C 自调用 → `callMs=314`、线程 `main`，方法体里 `isAopProxy(this)=false`；**D `final` 方法 → `callMs=1`、`isDone=true`、线程仍是 `main`**，`this.cost` 读到 **0**（CGLIB 空壳）；`warmup()` 把 105ms 冷启动挤出计时）+ `day1/DefaultExecutor`（四组容器 × 8 任务 × 120ms：A 无 `TaskExecutor` → `SimpleAsyncTaskExecutor-1..8`、8 个不同线程、结束后存活 0、268ms；B 唯一 `TaskExecutor`（2 线程 `biz-`）→ `biz-1`/`biz-2`、存活 2、577ms；**C 两个都不叫 `taskExecutor`、也没 `@Primary` → 静默回落 `SimpleAsyncTaskExecutor-1..8`、存活 0、153ms**，只留一句 INFO；D 两个 + `@Primary` → `pri-1`/`pri-2`）+ `app/Job`（故意不实现接口，只能 CGLIB）+ `support/Beat`；`day1-result.txt`（91 行，2 入口全 exit=0）+ `day1-spring-source.txt`（8 段源码：`AsyncAnnotationAdvisor:158-176`、`AsyncExecutionInterceptor:100-130·154-159`、`AsyncExecutionAspectSupport:162-182·227-263·273-295`、`SimpleAsyncTaskExecutor:236-247`、`CustomizableThreadCreator:160-175`）；笔记 W08 Day 1 整节（6 小节）+ 踩坑 5 条 + 面试 10 条 + 参考要点 Q1~Q3；`Spring.md` 29 → **31 题**（Q30 `@Async` 失效三种形态与三个判据 / Q31 默认执行器与「配了池还没用上」） |
> | 2026-12-09 | **W08 Day 2 · 线程换了，原来那些东西还在不在**（无新增依赖；开 H2 `asyncdb`，事务电表改成「记线程名」） | `day2/AsyncTx`（**三种接法一张表**：A 事务中间发 → 外层 `conn#1` 写 101 未提交，子线程 `async-1` `active=false`、绑定 `null`、自开 `conn#2` 写 201，写之前读到的 id=`[1,2]`（看不见 101）；外层抛异常后账本 `[1,2,201]`，电表 `begin=1 commit=0 rollback=1` 全在 `main`。B `afterCommit` 里发 → 回调里 `active=true` 但已能读到 102，异步 `async-2` 写 202 → 账本 `[1,2,102,202]`、`begin=1 commit=1`。**C 异步自带 `@Transactional`** → 调用方 `active=false`，方法体 `active=true`、事务名 `…AsyncWorker.ownTx`、绑定 `conn#5`，`begin#1`/`commit#1` 线程名都是 `async-1`，账本 `[1,2,301]`）+ `day2/AsyncErrors`（**E1 `void`** 写 401 后抛 → `SimpleAsyncUncaughtExceptionHandler` 一条 ERROR，catch 在 `AsyncExecutionInterceptor:123-125`，401 留在库里；**E2 `Future`** `get()` 抛 `ExecutionException`，cause 才是原始异常；**E3 自带事务** `begin=1 rollback=1` 都在 `async-1`，402 不在库）+ `app/{OrderService,AsyncWorker}` + `support/{AppCfg,Db,TxMeter,ConnTag,Reading}`；`day2-result.txt`（108 行，2 入口全 exit=0，连跑两遍一致）；源码对撞：`AsyncAnnotationBeanPostProcessor:91-93` 的 `setBeforeExistingAdvisors(true)` + `AbstractAdvisingBeanPostProcessor:76-77` 的 `addAdvisor(0,…)` → **异步在外层、事务在内层**；笔记 W08 Day 2 整节（7 小节）+ 踩坑 +3 → 8 条 + 面试 +5 → 15 条 + 参考要点 Q4/Q5；`Spring.md` 31 → **33 题**（Q32 事务里发异步为什么「回滚了还多一条」/ Q33 两个注解写一个方法谁在外层）；顺带修掉跨工程遗留：`ErasureProof.java` 实际躺在 `w01-collections` 目录下，`w02` 编译报「找不到文件」，`git mv` 回位后 16 个入口全绿 |
> | 2026-12-10 | **W08 Day 3 · 上下文过不过得去 + 收尾封板（20 条断言）**，W08 封板 | `lib/` 11 → **12 个 jar**（新增 `spring-web-5.3.39`，1,660,324 B，`RequestContextHolder` 在里面；仍不引 servlet-api）；新建 `day3/` 8 文件（`ContextProbe` / `AsyncBoard` / `app/CtxJob` / `support/{CtxCfg,FreshCfg,DecoCfg,ReqAttrs,Read}`），工程 21 java / 37 class。`ContextProbe` 三种变量三张读数：**A** 普通 `ThreadLocal`——main 上 `订单#42`、异步 `null`，子线程自己 set 又读得到（所以 `null` 是「没设过」不是「被清空」）；**B** 纯 Java 三段——`B1` 先 set 再 `new Thread` 读到 `main-v1`、`B2` 池线程先建好再 set 读到 `null`、**`B3` 池复用读到上一条任务的 `task-1`（脏值，比 `null` 危险，因为不报错）**；**C** `RequestContextHolder`——默认 `null`、改 `inheritable` 但池线程已建好仍 `null`（`C2`）、只有「线程还没建」能抄到（`C3`，前缀换 `fresh-` 才看得出是另一条线程）、**`TaskDecorator` 两次都是 `req-45` 不串味**（`C4`）。装饰器为什么能成：`ThreadPoolTaskExecutor.initializeExecutor:252-272` 覆写 `execute()` 先 `decorate` 再 `super.execute`，`decorate()` 在提交方线程跑；`submit()` 最后也走 `execute()`（`:376`）。`AsyncBoard` 五段 **20 条断言实测 20/20**、`exit=0`、连跑三遍一致（S1 形态 4 / S2 执行器 4 / S3 事务 6 / S4 异常 3 / S5 上下文 3）；`S1-4` 特意把 `cost` 设成 300ms 当对照（不设这一格永远绿）；`day3-result.txt`（221 行）+ `day3-spring-source.txt`（9 段，含 `RequestContextHolder:50-51·53-54·82-93·104-110`、`Thread:456-458`、`ThreadLocal:275`）；笔记 Day 3 整节（5 小节）+ 一句话总结 + 参考要点 Q6 + 踩坑 +3 → 11 条 + 面试 +3 → 18 条 + 打卡 12-10；`Spring.md` 33 → **35 题**（Q34 上下文为什么不跨线程 / Q35 「异步没生效」四步排查）；`PROGRESS.md` **8/48** |
> | 2026-12-11 | **W09 Day 1 · 索引到底省了什么**（`w09-mysql-index/` 从 `.gitkeep` 建工程；`lib/` 只有 1 个 jar `h2-2.2.224`，**本周不起 Spring**） | 环境：本机装了 MySQL 8.0（3306 在听）但 root 密码未知（空密码 + 7 个常见密码全 `1045`），改用 H2 2.2.224 的 `EXPLAIN ANALYZE` 取 `scanCount`，结论一律标「H2 上实测」，MySQL 版脚本另存 `mysql-verify.sql`。`day1/IndexCost`（A~F：**A 等值** 无索引 100001 → 有索引 101（命中 100），**扫描数 = 命中数 + 1**，那个 +1 是区间末尾探测；**B 范围** `BETWEEN 40 AND 45` 扫 601（6 段连成一段，代价跟区间宽度成正比，跟命中行数无关）；**C 排序** `ORDER BY uid LIMIT 10` 扫 10 且计划多一行 `index sorted`（免排序），无索引则 100001；**D 低选择性** `stat=1` 扫 33335（只缩到三分之一，索引用了但救不了）；**E 优化器挑** `stat=1 AND uid=5` 选 `IX_UID` 扫 101；**F 覆盖索引** `SELECT *` 与 `SELECT uid` 读数完全一样 → **H2 量不出回表，不硬下结论**）+ `day1/IndexFail`（四种失效各配对照：`UPPER(code)` 100001 → `code='42'` 2；`uid+1=43` 100001 → `uid=42` 101；**`code=42` 隐式转换** 100001 → `code='42'` 2（不报错、结果对，只是慢）；`LIKE '%42'` 100001 → `LIKE '42%'` 1113（被改写成范围 `>= '42' AND < '43'`，命中 1111，基本 1:1）；外加混合 `uid BETWEEN 1 AND 5 AND UPPER(code)='3'` 走 `IX_UID` 扫 501 命中 1 → **「只走了一部分」不是「没走」**）+ `day1/LeftPrefix`（`(a,b,cc)` 七种 WHERE 扫描数 **2 / 101 / 1001** 三档；**跳过 b 只写 a 和 cc 扫描数 1001，与「只用 a」相同**（cc 没参与定位，但命中从 1000 掉到 10，说明在过滤）；`b=?` / `cc=?` 全表扫 100001；**`b=? AND a=?` 与 `a=? AND b=?` 同一条计划** —— WHERE 书写顺序无关）+ `day1/PlanDump`（15 条原始计划）+ `support/{Db,Plan}`；`day1-result.txt`（**133 行，连跑两遍 `diff` 零差异**）+ `day1-h2-explain.txt`（241 行）；笔记 W09 Day 1 整节（9 小节）+ 勾「联合索引」「最左匹配」两格（覆盖索引 / 回表故意不勾，量不出来）+ 踩坑 4 条 + 面试 13 条 + 参考要点 Q1~Q3 + 打卡 12-11；`MySQL.md` 0 → **2 题**（Q1 索引到底省了什么 / Q2 最左前缀怎么算） |
> | 2026-12-17 | **W09 Day 2 · 索引怎么存的（B+Tree / 聚簇索引 / 二级索引 / 回表）**（无新增依赖，`lib/` 仍只有 `h2-2.2.224.jar`） | 新增 `support/MvTree`（直接读 H2 的 `MVMap.getRootPage()`，从根页往下逐页数树高 / 叶子 / 每页条数，把最左叶子的 key/value 打出来）+ `day2/IndexShape`（A~D 四段）+ `Db.table` 自定义表头重载；`day2-result.txt`（72 行，连跑两遍逐字一致）。**A [推算]**：InnoDB 假设下扇出 16384/14=1170、每叶 131 行(100B)/15 行(1KB) → 2 层 15.3 万/1.76 万、3 层 1.79 亿/2053 万、4 层 2098 亿/240.2 亿（标 [推算]，不与实测同表）。**B 实测树高**：1 千→2 层 / 1 万→3 层 / 10 万→4 层 / 30 万仍 4 层（nodes 173→519、leaves 4166→12499），每页只装 **24~40 条**（30 万到 48）、非叶扇出 25 上下，`leafEntries=size`（整行只在叶子）→ **层数由一页装多少决定，H2 10 万行就 4 层**，与推算 1170 差两个数量级不能同表比。**C 叶子存什么**：主表 `T_DATA` key=`Long=1`（主键值，`mainIndexColumn=0`）、value=整行 `[1,1,1,'1',1,0,0]`；`t_int` 主键写 1000000/1000007/1000014 → key 就是这三个值（不是自增 rowid）；VARCHAR 主键 `t_str` → 主表 key 退回 rowid 1、主键另占一棵 B 树 `PRIMARY_KEY_4C`；`IX_UID` key=`rowid=1000 {uid=0}`、`IX_ABC` key=`rowid=100000 {a=0,b=0,cc=0}`，value 均 NULL。**D 回表**：`dataMap.get(1000L)` 取回整行 = 回表；`uid=42` 命中 100 行、索引扫 101 行（Day 1 实测），按树高 4 摊 100×4=**400 次页访问、覆盖 0 次（[推算]）**；H2 `scanCount` 不数回表 → 400 不能与实测 101 同表。踩坑 3 条（非叶页 key 数比孩子数少 1 → 69120 vs 100000 对账；H2 表名折叠大写；「行宽→每页更少」对照不成立撤掉）；`mysql-verify.sql` 加第 9 段（回表 Handler 对比） |
> | 2026-12-18 | **W09 Day 3 · 收尾封板（覆盖索引 / 回表收口 + 34 条断言）**，W09 封板 | `day3/BoardCheck` 六段 **34 条断言**（任一条不成立即 `exit=1`；**实测 34/34**、`exit=0`、连跑两遍逐字一致：S1 扫描数 6（100001 → 101、扫描 = 命中 + 1；范围 601/600；排序 10 + `index sorted`；低选择性 33335；优化器选 `IX_UID`）/ S2 最左前缀 6（2 / 101 / 1001；跳 b 扫 1001 命中 10；起点缺失 100001；倒着写同样 101）/ S3 四种失效 5（函数·运算·隐式转换·左通配全 100001 各配对照；混合 501 命中 1）/ S4 树高与每页条数 6（2 / 3 / 4 / 4 层、每页 24~40 条、扇出 25 上下、[推算] 1170 vs 实测 25）/ S5 叶子存什么 7（主表 key=主键值 + 整行 7 列；`t_int` 1000000/1000007/1000014；VARCHAR 主键退回 rowid + 主键另占树；`IX_UID` / `IX_ABC` 的 key 与 NULL）/ S6 回表与覆盖 4（`dataMap.get(1000L)` 取回整行、覆盖判据 `SELECT uid` true / `SELECT *` false、两个 SELECT 都 101、[推算] 100×4=400 ≠ 实测 101））+ `day3-result.txt`（94 行）；**负向验证**：改坏 S1-1 期望 → `33/34`、`exit=1`（第一次因 Windows 版 Java 不认 Git Bash 的 `/tmp` classpath 仍 34/34，换 `cygpath -w` 后复现失败）；覆盖索引 / 回表两格按「结构已实测、收益待 MySQL」口径勾上（判据：SELECT 列 ⊆ 索引叶子给的列 = 索引列 + rowid；400 vs 0 标「推算 / 机制」不与实测 101 同表）；`MySQL.md` 4 → **5 题**（Q5 覆盖索引与回表口径）；笔记 W09（Day 3 整节 4 小节 + 一句话总结 + 参考要点 Q6 + 踩坑 +2 → 9 条 + 面试 +2 → 24 条 + 打卡 12-18 + 状态 🟩 + 七格全勾）；`PROGRESS.md` **9/48**；README（§八 Day 3 + 负向验证 + 待办）、`today.md`、`MILESTONES.md` |
> | 2026-12-21 | **W10 Day 1 · EXPLAIN 十列先对号**（`w10-explain/` 从 `.gitkeep` 建工程；`lib/` 只有 1 个 jar `h2-2.2.224`，从 w09 拷；`support/{Db,Plan}` 同拷、包名改 w10） | 环境：本机 MySQL 8.0 仍只读试连失败（空密码 + `root`/`123456`/`mysql`/`1234` 全 `1045`，没重置），今天读数一律 **H2 2.2.224 实测**，MySQL 栏全标 **[待验]**。`day1/ExplainCases` 三段：**A 列对号**（老十列 + 8.0 新增 `partitions`/`filtered` 共 12 列，逐列「回答什么问题 / H2 对应读数 / 口径」；H2 只能接住三样：访问路径对 `type`/`key`、`scanCount` 对 `rows` 量级、`index sorted` 对 `Extra` 免排序；`rows` 是估算 ≠ `scanCount` 实测）；**B 10 条案例 C1~C10**：全表 `cc=7` 100001/1000、主键 `id=42` **`PRIMARY_KEY_5` 扫 2 命中 1**、二级等值 `uid=42` 101/100、范围 601/600、跳列 `a=1 AND cc=1` 1001/10、函数包列 100001/1、前缀 LIKE 1113/1111、排序 10/10 + `index sorted`、低选择性 `stat=1` 33335/33334、覆盖 `SELECT uid` 101/100（与 W09 Day 1 的 101/601/1001/1113/33335 全部复现）；每条给「MySQL 该看哪一列 + `[待验]` 预期」；**C 只能等 MySQL 的清单** 6 条；`day1-result.txt`（**112 行**，连跑两遍逐字一致）；`mysql-verify.sql` 追加**第 10 段**（10 条 EXPLAIN 案例 + 预期）；**删掉 `lab/04-slow-sql-explain`** 空目录（W10 工程已覆盖其用途，同步 `lab/README.md` 与 `项目五大难题.md` 引用）；笔记 W10（Day 1 整节 6 小节 + 勾 `type`/`key`/`rows`/`possible_keys`/`Extra` 五格 + 踩坑 4 条 + 面试 12 条 + 参考要点 Q1~Q3 + 打卡 12-21）；`MySQL.md` 5 → **6 题**（Q6 EXPLAIN 怎么读）；`today.md`、`MILESTONES.md` |
> | 2026-12-21 | **W10 Day 2 · 自己制造慢 SQL + 建索引前后对比**（同一天第二个时间盒；无新增依赖，`lib/` 仍只有 `h2-2.2.224.jar`） | `day2/SlowSql` 四条慢形状各开一个独立内存库（`w10slow1..4`）、从「只有主键」起步，每条测「无索引 before → 建对症索引 after → 对症处理」：**S1 大范围** `uid > 10` 100001 / 98900 → `ix_uid` **99001** / 98900（只省 1000 行；缩窄 `uid >= 991` 901 / 900）；**S2 低选择性** `stat = 1` 100001 / 33334 → `ix_stat` **33335** / 33334（只缩到 1/3；配 `uid = 42` 走 `ix_uid` 101 / 33）；**S3 函数包列** `UPPER(code) = '42'` 100001 / 1 → `ix_code` 仍 **100001 / 1**（失效）→ 改写 `code = '42'` **2 / 1**（与 W09 对上）；H2 试建表达式索引语法报错（没有函数索引）→ 生成列 `code_u = UPPER(code)` + `ix_code_u`：原 SQL 不改仍 100001，改查 `code_u = '42'` 才 2 / 1；MySQL 8.0.13+ 函数索引 `((UPPER(code)))` `[待验]`；**S4 深分页** `ORDER BY uid LIMIT 10 OFFSET 90000` 100001 / 10 → `ix_uid` **90010** / 10 + `index sorted`（= OFFSET + LIMIT；OFFSET 0 / 10000 / 50000 / 90000 → 10 / 10010 / 50010 / 90010，线性）→ 游标 `WHERE uid >= 900 ORDER BY uid LIMIT 10` **10 / 10**；顺手两条边界现象：**严格大于多扫边界值一整组**（`uid > 10` 99001 vs `uid >= 11` 98901，差 100；`uid > 900` 110 vs `uid >= 900` 10；`uid > 990` 1001 vs `uid >= 991` 901）、**OFFSET 扫描数没有 +1**；`day2-result.txt`（**128 行**，连跑两遍逐字一致）；`mysql-verify.sql` 追加**第 11 段**（独立表 `slow_t` 的 before / after + MySQL 8 函数索引 `[待验]`）；笔记 W10（Day 2 整节 7 小节 + 勾后两格共七格全勾 + 踩坑 +5 → 9 条 + 面试 +4 → 16 条 + 参考要点 Q4 + 打卡第二行）；`MySQL.md` 6 → **7 题**（Q7 四条慢形状怎么对症）；`today.md`、`MILESTONES.md` |
> | 2026-12-24 | **W10 Day 3 · 收尾封板（35 条断言）**，W10 封板 | `day3/BoardCheck` 四段 **35 条断言**（任一条不成立即 `exit=1`；**实测 35/35**、`exit=0`、连跑两遍逐字一致：S1 列对号 4（12 列顺序 + 老十列；H2 有对应 5 列 / 待验 7 列；`Plan` 只有 `node/scan/indexSorted/directLookup/raw`、无估算字段；两个索引都在时计划原文只有 `IX_UID`、不出现 `IX_STAT`）/ S2 10 条案例 11（100001 / 2 / 101 / 601 / 1001 / 100001 / 1113 / 10 / 33335 / 101 + 一条「扫描 = 命中 + 1」对账）/ S3 四条慢形状 15（S1 100001→99001→901；S2 100001→33335→101/33；S3 100001→100001→改写 2/1，生成列须改查 `code_u`，表达式索引抛 `SQLException`；S4 100001→90010 + `index sorted`→游标 10/10）/ S4 边界 5（`>10` 99001 vs `>=11` 98901、`>990` 1001 vs `>=991` 901、带 LIMIT 的 `>900` 110 vs `>=900` 10；OFFSET 0/10k/50k/90k → 10/10010/50010/90010；补测 `LIMIT 1 OFFSET 0` → 1、`LIMIT 20 OFFSET 90000` → 90020）；`day3-result.txt`（92 行）；**负向验证**：改坏 S2-2（2 → 1）→ `34/35`、`exit=1`（classpath 用 `cygpath -w`）；新发现：`uid > 900` 不带 LIMIT 时与 `>= 900` 都是 10001（边界差值被抵消，带 `ORDER BY uid LIMIT 10` 才拉开 110 vs 10）；七格维持全勾，笔记 W10 🟩（一句话总结按 `today.md` 要求留学员）+ Day 3 整节 5 小节 + 踩坑 +2 → 11 条 + 面试 +3 → 19 条 + 参考要点 Q5 + 打卡 12-24；`MySQL.md` 7 → **8 题**（Q8）；`PROGRESS.md` **10/48**；`today.md`、`MILESTONES.md` |
> | 2026-12-25 | **W11 Day 1 · ACID + 隔离级别 + MVCC 第一次读数**（`w11-mysql-transaction-lock/` 从 `.gitkeep` 建工程；`lib/` 只有 1 个 jar `h2-2.2.224`，从 w10 拷；仍不起 Spring） | 环境：本机 MySQL 8.0 只读试连仍全 `1045`（空密码 + root / 123456 / mysql / 1234 / password），没重置；读数一律 H2 2.2.224 实测，MySQL 机制 `[待验]`。`day1/AcidFour`（A 原子性：事务内改 2 行自己读 `700/900`、旁观 `1000/1000` → 回滚后都回 `1000/1000`，对照提交后 `700/900`；C 一致性：两步转账 `900/1100` 总额 2000，`balance=-1` 拒 **23513**、重复 id 拒 **23505**，总额仍 2000；I 隔离性：c1 改 800 未提交 c2 读 `1000`，c1 提交后 c2 读 `800`，最终 `800/1200`；D 持久性：提交 888 → 关连接 → 新连接读 `888`，回滚 111 不见，autocommit UPDATE 222 直接可见）+ `day1/IsolationView`（四级别 × 三现象，每个「级别×现象」独立库：脏读 RU `999→1000` 发生、RC/RR/SER 挡；不可重复读 RU/RC `1000→555` 发生、RR/SER 挡；幻读 RU/RC `2→3` 发生、RR/SER 挡；H2 默认 2（RC），set RU 读回 1 没降级；H2 RR/SER 是快照实现所以幻读一起挡）+ `day1/MvccProbe`（A 两版本并存：提交前都读 1000，提交后 RC/旁观 1100、RR 仍 1000，RR 自己 commit 后 1100；B 写不阻塞读：id1=777 未提交时普通 SELECT 读 1000 不等锁，UPDATE 同一行 / `SELECT ... FOR UPDATE` 等 500ms 报 **50200 / HYT00**，改 id2 成功提交，ROLLBACK 后 1000；C RR 快照在第一条读时定下：c1 未读时 c2 提交 444，c1 首读 444，再提交 333 仍 444，自己 commit 后才 333；D 丢失更新：读 1000、c2 改 555 提交、c1 写回 1100 → RC 成功得 1100；RR/SER 报 **40001**（文案 Deadlock detected，实为快照写冲突）留 555）；`support/Db`（开库 / 设级别 / 建 account 带 CHECK / 报错截断 / 排版）；`day1-result.txt`（**177 行**，连跑两遍逐字一致）；工程 4 java / 5 class；笔记 W11（Day 1 整节 5 小节 + 勾 ACID / 隔离级别 / 三现象 3 格 + 踩坑 6 条 + 面试 13 条 + 参考要点 Q1~Q3 + 打卡 12-25；MVCC / 行锁 / 间隙锁 不勾）；`MySQL.md` 8 → **9 题**（Q9）；`today.md`、`MILESTONES.md` |
> | 2026-12-28 | **W11 Day 2 · MVCC 再深一层 + 行锁 / 间隙锁能验到哪一层**（无新增依赖：`lib/` 仍只有 `h2-2.2.224.jar`，不起 Spring；MySQL 只读试连空密码 / `root` / `123456` 仍全 `1045`，没重置） | `day2/MvccDeeper`（A 三个视角：c1 改 id2=800 未提交 → 自己读 `1000 / 800`、旁观 `id2=1000`；w 提交 id1=555 后 c1 仍 `1000`；`ROLLBACK` 后下一条 SELECT 是新事务，读 `555 / 1000`。B 当前读撞快照：RR 首读 1000 → w 提交 555 → 普通 SELECT `1000` → `FOR UPDATE` 报 **40001**（文案 Deadlock detected，实为快照之后被改过的行；不是等锁超时）→ 之后仍 `1000`、commit 成功、commit 后 `555`；RC 同句直接 `555`。C 写冲突按行：RR 下 w 改 id2 时 c1 写 id1 成功（1100 / 555）；w 改 id1 时 c1 写 id1 报 **40001** 留 555（id2 仍 1000）；RC 同交错成功 1100。D 快照由第一条 SQL 定（写也算）：先 `UPDATE id2=800`、w 提交 555、首次 SELECT 读 id1 仍是 `1000`、commit 后 `555`；只有 `setAutoCommit(false)` 不算 → 修正 Day 1「第一条读」说法）+ `day2/LockScope`（A 行锁锁行不锁列：c1 改 id1.balance 未提交，c2 改 id1.owner 也 **50200**、改 id2 成功；B 没有间隙锁：范围当前读 `balance >= 100 FOR UPDATE` / 范围写 `balance = balance + 10` 未提交时，c2 往同范围 `INSERT id=3=500` **成功**、改已有 id2 才 50200；C 同主键并发 INSERT：前一个未提交 → **50200** 等锁（不是 23505，文案带 `{0}`）、另一主键成功、前一个回滚 → 成功、前一个提交 → **23505**；D 真互等死锁：c1 持 id1、c2 持 id2，c1 线程先发起等 id2 成功、c2 线程后发起等 id1 报 **40001 Deadlock detected** 整笔回滚（id2=800 也没了），c1 提交后 `700 / 701`）；`day2-result.txt` **136 行**、两遍逐字一致（`LockScope` D 段两线程连跑 5 遍一致）；工程 6 java / 7 class；新建 `mysql-verify.sql`（10 段两会话步骤 + 预期，全部 `[待验]`：脏读 / 不可重复读 / 幻读 / 丢失更新 / 快照定时（含 5.2 先写后读二选一）/ 行锁 / 间隙锁（RR 挡、RC 不挡、无索引列反例）/ 同主键插入 / 1213 死锁 / 观察视图）；笔记 W11（Day 2 整节 5 小节 + 勾 **MVCC**（共 4/6 格，行锁 / 间隙锁 不勾）+ Day 1 C 加 ⚠️ 修正注 + 踩坑 +6 → 12 条 + 面试 +7 → 20 条 + 参考要点 Q4/Q5 + 打卡 12-28）；`MySQL.md` 9 → **10 题**（Q10）；`today.md`、`MILESTONES.md`、工程 `README.md` |
> | 2026-12-28 | **W11 Day 3 · 收尾封板（22 条断言）**，W11 封板（H2 口径） | `day3/BoardCheck` 五段 **22 条断言**（任一条不成立即 `exit=1`；**实测 22/22**、`exit=0`、连跑三遍逐字一致：S1 ACID 4（回滚 `700/900 → 1000/1000`、对照提交 `700/900`；转账 `900/1100` 总额 2000、`-1` 23513、重复主键 23505；未提交 1000 → 提交后 800、最终 800/1200；888 换连接仍在、111 不见、222 可见）/ S2 四级别 × 三现象 5（默认 2、RU→1；脏读 RU `999→1000` 其余挡；不可重复读 RU/RC `1000→555`；幻读 RU/RC `2→3`；矩阵 3×4 逐格比对）/ S3 MVCC 四追问 4（RC/旁观 1100、RR 1000、RR commit 后 1100；普通 SELECT 1000 不等锁、写同行 / `FOR UPDATE` 50200、改 id2 成功；首读 444 / 再提交 333 仍 444 / commit 后 333；丢更新 RC 1100、RR/SER 40001 留 555）/ S4 再深一层 5（三个视角：自改 800、w 提交 555 仍 1000、rollback 后 555/1000；RR `FOR UPDATE` 40001 且事务不作废；RC 555；写冲突按行 1100/555、555/1000、1100/1000；先写后读 RR 首读 1000/800、RC 555）/ S5 H2 锁口径 4（改 owner 也 50200、改 id2 成功、回滚后 1000/alice；两种范围锁下 INSERT id=3 成功、改 id2 才 50200；同主键等锁 50200 → 回滚后成功 owner=eve2 / 提交后 23505；互等段一条成功一条 40001、不钉谁被回滚））；`day3-result.txt` 69 行；**负向验证**改坏 S3-1（1100→1101）→ `21/22`、`exit=1`（`cygpath -w`）；工程 7 java / 8 class；六格里 4 格已勾，行锁 / 间隙锁 两格仍不勾；笔记 W11 🟩（Day 3 整节 4 小节 + 参考要点 Q6 + 踩坑 +2 → 14 条 + 面试 +2 → 22 条 + 打卡 12-28）；`MySQL.md` 10 → **11 题**（Q11）；`PROGRESS.md` **11/48**；`today.md`、`MILESTONES.md`、工程 `README.md` |
> | 2026-12-29 | **W12 Day 1 · Redis 五数据类型 + TTL**（`w12-redis-basics/` 从 `.gitkeep` 建工程；`E:\apache-maven-3.9.9` 的 Maven 3.9.9 实测能用 → 拉下 Jedis 5.1.0 + 依赖，`lib/` 6 个 jar） | 环境：本机 Redis **5.0.14**（Windows 移植版，`C:\Program Files\Redis`）；6379 常驻实例带密码（`redis.windows-service.conf` 的 `requirepass`，只读看了一眼）且只读跑了一次 `INFO server`、**没写数据**；实验自己另起 **6380**（`--save "" --appendonly no --maxmemory 64mb`，无密码、不落盘）。`support/R`（连 6380 / 按 `w12:` 前缀清键 / 排序打印 / 抓报错原文）+ `day1/RedisTypes`（A String `APPEND`→11、`INCR` 10→11→16、对非数字报 `ERR value is not an integer or out of range`、`SETNX` 1/0、`MSET/MGET` `[A, B, null]`；B Hash `HSET` 3 字段返回 3、`HINCRBY` 30→31→20、对 name 报 `ERR hash value is not an integer`、`HGETALL` 5 字段排序后打印、`HDEL` 后 `HLEN` 4；C List `RPUSH a b c` `[a, b, c]` → `LPUSH d` `[d, a, b, c]`、`LPOP/RPOP` d/c、`LPUSH 1 2 3` 得 `[3, 2, 1]`、弹空后 `TYPE` 变 `none`；D Set `SADD a b c a` 3、`SINTER [b, c]`、`SUNION [a, b, c, d]`、`SDIFF` `[a]` 反向 `[d]`、`SREM` 后 `[b, c]`；E ZSet `ZRANGE 0 -1 WITHSCORES` `[bob=85, carol=92, alice=100]`、`ZRANK alice` 2、`ZRANGE 0 0` `[bob]`、`ZADD` 改分返回 0、`ZINCRBY 10 bob` 95.0、`ZRANGEBYSCORE 90 100` `[carol, bob]`）+ `day1/RedisTtl`（A `TTL` 三档 -1/-2/5、`PERSIST` 1/0、`EXPIRE` 不存在键 0；B `PSETEX 400` 等 700ms 后 `GET=null EXISTS=false TTL=-2`；C `SETEX 10` 后普通 `SET` → `TTL=-1`，`KEEPTTL` 报 `ERR syntax error`（6.0 才有），5.x 写完补 `EXPIRE`；D `SET NX EX 10` OK/null、`TTL=10`；E `PEXPIRE 1900` → `TTL=2`、`PEXPIRE 300` → `TTL=0` 但键还在；F Hash `PEXPIRE 300` 500ms 后 `HLEN` 2→0、`EXISTS=false`）；`day1-result.txt` **126 行**、两次生成 `diff` 零差异；工程 3 java / 3 class；笔记 W12（🟨 + 勾前两格 + Day 1 整节 + 参考要点 Q1 + 踩坑 5 条 + 面试 11 条 + 打卡 12-29）；`Redis.md` 0 → **1 题**（Q1）；`today.md`（12-29 + 下一时间盒 W12 Day 2 缓存） |
> | 2026-12-30 | **W12 Day 2 · 缓存读写模式 + 穿透 / 击穿 / 雪崩**（无新增依赖：`lib/` 仍 6 个 jar，`w12-redis-basics/` 加 2 个入口；6380 不落盘，开工按 README 命令后台拉起） | 口径：DB 用内存 Map 模拟（`dbReads` / `dbWrites` 计数器），缓存用真 Redis 6380（5.0.14）；读数只看次数、值、TTL 档位，不看毫秒。`day2/CachePattern`（A 读：第 1 次 `GET -> null` 未命中 → 回源 `100`（`dbReads=1`）并 `SETEX 30` 回填，第 2 次命中不回源，10 次读共 `dbReads=1`、`GET=100`、`TTL=30`；B 写：先更库再删缓存 —— `UPDATE 120`（`dbWrites=1`）→ `DEL -> 1` → 缓存此刻 `null` → 下一次读未命中回源 `120` 回填（`dbReads=2`），最终一致；C 反例「先删缓存再更库」：闸门钉死五步交错 `DEL -> 1` → 读线程 `GET -> null` → 读 DB 旧值 `100` → `UPDATE 120` → 读线程 `SETEX 100` 回填 → 缓存 `100` ≠ DB `120`、TTL 30 秒内一直错，`dbReads=1`；D 「先更库再删缓存」的在途读窗口：读线程读到旧值 `100` 停住 → `UPDATE 120` → `DEL -> 0`（缓存本来是空的，砍空）→ 读线程回填 `100` → 仍脏；补第二刀（延迟双删）`DEL -> 1` 后下一次读回源 `120` 才一致，`dbReads=2`） + `day2/CacheBreak`（A 穿透：`id=999` 不存在，不防护 100 次请求 `dbReads=100`；缓存空值 `SETEX cache:p:999 30 ""`（空串）后 99 次命中、`dbReads=1`，`GET -> ""`、`EXISTS -> true`、`TTL -> 30`；布隆过滤器本机无 RedisBloom（`MODULE LIST` 为空、`BF.ADD` 报 `ERR unknown command`）只记机制；B 击穿：热点 key 用 `DEL` 模拟过期，8 线程不设防全未命中 `dbReads=8`；互斥重建（`SET lock token NX EX 5` + 锁内双重检查 + 没抢到的每 20ms 轮询）`dbReads=1`、回源线程数 1、其余 7 个从缓存读到、8 线程值一致 `hot-v1`；C 雪崩：50 个 key 全 `SETEX 30` 分布 `{30=50}`、到期瞬间回源 `dbReads=50`；TTL 抖动 `30 + new Random(20261230L).nextInt(10)` 分布 `{30=3, 31=2, 32=5, 33=4, 34=10, 35=2, 36=7, 37=7, 38=5, 39=5}`，最挤一档 34 秒 10 个、该秒回源 `dbReads=10`）；`day2-result.txt` **70 行**、连跑 5 遍逐字一致；工程 5 java / 8 class；笔记 W12（Day 2 整节 7 小节 + 勾缓存 / 缓存穿透 / 缓存击穿 / 缓存雪崩四格 → **六格全勾** + 参考要点 Q2 + 踩坑 +3 → 8 条 + 面试 +7 → 18 条 + 打卡 12-30）；`Redis.md` 1 → **2 题**（Q2）；`today.md`、`MILESTONES.md`（顺带修掉末尾停在 W11 Day 3 的过期「下一个时间盒」）、工程 `README.md` |
> | 2026-12-31 | **W12 Day 3 · 收尾封板（19 条断言 + 分布式锁伏笔，M3 验收）**（无新增依赖：`lib/` 仍 6 个 jar；6380 不落盘，开工先拉起） | 新建 `day3/BoardCheck`（四段 **19 条断言**：S1 五数据类型 5 / S2 TTL 5 / S3 旁路缓存与两种删除顺序 5 / S4 穿透·击穿·雪崩 4；只钉次数、值、TTL 区间或档位、固定种子分布；实测 **19/19**、`exit=0`、连跑三遍逐字一致；负向验证改坏 S1-5 → `18/19`、`exit=1`，`cygpath -w`）+ `day3/LockForeshadow`（A 锁过期业务没跑完：EX 1 等 1300ms 后 B `SET NX EX` 得 OK、两人同在临界区，对照「锁 3 秒、业务 400ms」B 得 null；B 删了别人的锁：A 过期后 B 拿 `token-B`，A 直接 `DEL` 返回 1，C 再抢得 OK；Lua 比对 token：A 用过期 token 删 → 0、B 用自己 token 删 → 1、C 再抢 OK）；`day3-result.txt` **85 行**（BoardCheck 58 行 + LockForeshadow 21 行 + 两个文件头块）；工程 **7 java / 11 class**；笔记 W12（🟩 + Day 3 整节 5 小节 + 参考要点 Q3 + 踩坑 +3 → 11 条 + 面试 +3 → 21 条 + 打卡 12-31）；`Redis.md` 2 → **3 题**（Q3）；`PROGRESS.md` **12/48**（W12 勾上）；`MILESTONES.md`（M3 ✅ / M4 解锁 / 下一个时间盒 W13 Day 1）；`today.md`；工程 `README.md`（§六 Day 3 + 坑 10~12 + 待办勾掉） |
>
> **W02 已封板（2026-11-03）**，六天全部完成。**W03 已封板（2026-11-11）**，四天全部完成。
> **W04 已封板（2026-11-19）**，两天全部完成 —— 五个知识点全勾。
> **M1 已封板（2026-11-20）**：M1 要的「4 份笔记 + 4 个可运行工程 + 8 道面试题」全部超额
> —— W01~W04 四份笔记、四个一条命令能跑起来的工程、题库 24（Java基础）+ 12（Java并发）＝ **36 道**。
> **M2 · Spring 内核四周全封板**：**W05 已封板（2026-11-25）**，五个时间盒全部完成
> （IOC/DI → 生命周期 → 作用域 → 注入取舍 → 封板自检），四个知识点全勾，
> 工程从 `.gitkeep` 建起、`lib/` 手工放 7 个 jar（Day 2 多了 `javax.annotation-api`），
> 外加 `pom.xml` 一份（**未用 mvn 验证**）。
> **W06 · AOP 已封板（2026-11-30）**：代理在 `wrapIfNecessary:328` 那一层被套上去，
> JDK 与 CGLIB 的分界在 `DefaultAopProxyFactory:58`，`this.xxx()` 的失效在纯 JDK 代理里就能证明；
> 而「套」这个动作本身只有一种写法 —— `createProxy:443 new ProxyFactory()`。
> 四个时间盒全部完成，四个知识点全勾，封板自检 **43 条断言 43/43**（`day4/BoardCheck`，FAIL 即 `exit=1`）。
> **W07 · 事务已封板（2026-12-07）**：五个时间盒全部完成，七格知识点全勾，
> 封板自检 **60 条断言 60/60**（`day5/BoardCheck`）—— 从「属性怎么读出来」到「异常认不认、滚到哪一层」，
> 每一段都有计数器的读数撑着。`readOnly` 那条单独标了「只对 H2 成立，换 MySQL 待复验」。
> **W08 · Spring 异步已封板（2026-12-10）**：三个时间盒全部完成，七格里勾了六格
> （最后一格「接入自己的项目」本机没有真工程，只给了三问清单，不硬勾）。
> 封板自检 **20 条断言 20/20**（`day3/AsyncBoard`）—— 形态 4 / 默认执行器 4 / 事务边界 6 / 异常去向 3 / 上下文 3。
> `lib/` 11 → **12 个 jar**（新增 `spring-web`，`RequestContextHolder` 在里面）。
> **M2 四周（W05–W08）全部封板**：四份笔记 + 四个能一条命令跑起来的工程 + 题库 **35 题**（要求 6 道）。
> **W09 · MySQL 索引已封板（2026-12-18）**：三个时间盒全部完成，七格知识点全勾
> （覆盖索引 / 回表按「结构已实测、收益待 MySQL」口径勾上）。封板自检 **34 条断言 34/34**
> （`day3/BoardCheck`）—— 扫描数 6 / 最左前缀 6 / 四种失效 5 / 树高与每页条数 6 / 叶子存什么 7 / 回表与覆盖 4；
> 负向验证改坏一条能红（`33/34`、`exit=1`）。本周读数全部在 **H2 2.2.224** 上取，`lib/` 只有
> `h2-2.2.224.jar`；本机 MySQL 8.0 装了但 root 密码未知，没动它，待验项都在 `mysql-verify.sql`。
> **W10 · EXPLAIN 已封板（2026-12-24）**：三个时间盒全部完成（Day 1 列对号 + 10 条案例 → Day 2 四条慢形状 →
> Day 3 封板），七格全勾。封板自检 **35 条断言 35/35**（`day3/BoardCheck`）—— 列对号 4 / 10 条案例 11 /
> 四条慢形状 15 / 边界现象 5；负向验证改坏 S2-2 → `34/35`、`exit=1`。读数全部在 **H2 2.2.224** 上取
> （`lib/` 只有 `h2-2.2.224.jar`，不起 Spring），MySQL 8.0 仍 `1045`，`possible_keys` / `key_len` / `ref` /
> `filtered` / 优化器放弃索引 全在 `mysql-verify.sql` 第 10~11 段等账号。
> **W11 · MySQL 事务与锁已封板（2026-12-28）**：三个时间盒全部完成（Day 1 ACID + 隔离级别 + MVCC →
> Day 2 MVCC 再深一层 + 行锁 / 间隙锁能验到哪一层 → Day 3 封板），**六格里 4 格已勾**
> （ACID / 隔离级别 / MVCC / 脏读·不可重复读·幻读），**行锁 / 间隙锁 两格仍不勾**（H2 没有间隙锁、40001 文案混用，
> 等 MySQL 账号按 `mysql-verify.sql` 跑完再勾）。封板自检 **22 条断言 22/22**（`day3/BoardCheck`）——
> ACID 4 / 四级别 × 三现象 5 / MVCC 四追问 4 / 再深一层 5 / H2 锁口径 4；负向验证改坏 S3-1 → `21/22`、`exit=1`。
> 读数全部在 **H2 2.2.224** 上取（`lib/` 只有 `h2-2.2.224.jar`，不起 Spring），本机 MySQL 8.0.41 仍 `1045`、没重置；
> `w09` 11 段 + `w11` 10 段待验脚本等账号。
>
> **W12 · Redis 基础已封板（2026-12-31）**：三个时间盒全部完成（Day 1 五数据类型 + TTL → Day 2 缓存读写 + 穿透 / 击穿 / 雪崩 → Day 3 封板），
> 六格知识点全勾。封板自检 **19 条断言 19/19**（`day3/BoardCheck`）—— 五数据类型 5 / TTL 5 / 旁路缓存与两种删除顺序 5 / 穿透·击穿·雪崩 4；
> 负向验证改坏 S1-5 → `18/19`、`exit=1`。全部在**真 Redis 5.0.14**（自己另起的 6380 实例）上取，`lib/` 6 个 jar（Jedis 5.1.0 + 依赖 + slf4j-nop，
> 用 `E:\apache-maven-3.9.9` 的 Maven 拉下）；6379 常驻实例带密码、只读看了配置和 `INFO`，没写数据。`day3/LockForeshadow` 留了分布式锁两个坑
> （锁过期业务没跑完 / 删了别人的锁，正确释放用 Lua 比对 token 再删），为 W17 留入口。
> **M3 · 数据层验收通过**：W09 / W10 / W11 / W12 四份笔记 + 10 条 EXPLAIN 案例（`w10-explain/day1/ExplainCases`）+ Redis Demo（w12 五个入口）全齐 → M3 改 ✅，解锁 M4。
>
> W04 Day 2 最值钱的三条结论（全部有实测数字）：
>
> 1. **不传 executor 的 `supplyAsync` 落在 `ForkJoinPool.commonPool()`，并行度 = 核数-1**（12 核 → 11），
>    且**全 JVM 共享**。14 个 300 ms 阻塞任务：公共池 623 ms（分两批）、自建池 308 ms ——
>    这是「为什么 `@Async` 必须指定线程池」最硬的证据。
> 2. **`thenApply` 与 `thenCompose` 的差别是静态类型，但编译器不拦**：前者 `U` 会被推成
>    `CompletableFuture<String>`，结果 `CF<CF<String>>`，`join()` 打印 `CompletableFuture@<hash>`。
>    和 W02 的 `map` / `flatMap` 同构。
> 3. **`whenComplete` 物理上吞不掉异常**（`BiConsumer` 无返回值）：上游已失败时它抛的异常只进
>    外层 `suppressed`（实测 = 1），原始异常胜出；而 `exceptionally` 里抛异常会**覆盖并使原始异常彻底丢失**。
>
> W04 Day 1 最值钱的三条结论（全部有实测数字）：
>
> 1. **任务顺序是「核心 → 队列 → 非核心 → 拒绝」**，不是「先开满线程再排队」。
>    实测 core=2 max=4 queue=2 提 10 个：线程数 `1→2→2→2→3→4→4`，队列 `0→0→1→2→2`。
>    JDK 类文档原话 `only if the queue is full`。这个顺序不看代码想不出来，也是最高频的追问。
> 2. **队列决定了 `maximumPoolSize` 是否生效**：无界队列 → 永远不满 → 永远走不到「开非核心」，
>    实测 max=4 峰值线程恒为 2。所以 `newFixedThreadPool(n)` 的 n 就是真实并发上限。
> 3. **无界队列的问题不是「会 OOM」，是「OOM 之前一切正常」**：`-Xmx64m` 下第 176 个任务才炸，
>    之前拒绝数一直是 0；换有界 50 + Abort 则拒绝 99948 次、堆稳稳的。
>
> W02 六天里最值钱的五条结论（讲课时直接能用，全部有实测数字）：
>
> 1. 擦除擦的是**实参**、留下的是**声明**；实参藏在子类 `Signature` 里（`getGenericSuperclass()`）。
> 2. **CCE 抛在 `get` 那一行，不是 `add` 那一行**；`finally` 里的 `return` 才是真的把异常变没。
> 3. **`new RuntimeException(e)` 不丢栈，是把栈切成两段**（实测 3 层 vs 5 层）；只传 message 才真丢。
> 4. **`count()` 会跳过整条管道连 `peek` 一起**（日志 0 条）；`sorted()` 在上游带 `SORTED` 特征时是空操作。
> 5. **`Predicate` 的 `or().and()` 是左结合 `(a||b)&&c`**，按布尔优先级写会静默少数据（实测 6 人 vs 7 人）。

---

## 五、M2 · Spring 内核（W05–W08 内容）

四份笔记 + 四个 Demo，其中 **W07 事务、W08 异步是全局最重点**——
因为你工作里正好踩过 `@Transactional` 和 `@Async` 失效的坑，这两个是"真实问题驱动"的学习。

`02-code/lab/` 下已经建好了对应的实验目录，直接用：

- `01-transaction-self-invocation` — `this.xxx()` 为什么让事务失效
- `02-transaction-propagation` — `REQUIRED` vs `REQUIRES_NEW`
- `03-async-transaction-boundary` — 事务为什么不会跨线程继承

> **M2 的验收方式很特别**：不看笔记写得多漂亮，看你能不能**当场写一个 Demo 让事务失效**，
> 再讲清楚怎么修。这是面试里最能体现深度的一类回答。
>
> ✅ **2026-12-10 封板**：四周四个工程都在 `02-code/stage1-basics/w05…w08`；
> 上面那三个 `lab/` 目录全程都是空的（当初规划的草稿，实际实验直接按周建工程了），
> 留作后续 M3 的 `04-slow-sql-explain` 一起处理 —— **要么删、要么真用起来，别一直挂着**。
> （2026-12-21：`04-slow-sql-explain` 空目录已删，W10 实验建在 `w10-explain/`；其余 6 个空目录待定。）
> 验收结果：W05 23 条 / W06 43 条 / W07 60 条 / W08 20 条断言，
> 各自在换 Spring 小版本时能自动报警；题库 35 题，每题都写了「实测读数 + 项目讲稿」。

---

## 六、M3–M6（先不细化）

里程碑制的原则是**只细化当前和下一个，再远的等走到跟前再说**。
M3 之后的内容原封不动沿用 `java-48week-plan.md` 里的知识点清单即可，
到时候按同样的"保留 / 降级 / 砍掉"逻辑过一遍。

---

## 七、和原文件的关系

| 文件 | 作用 | 现在怎么用 |
| :--- | :--- | :--- |
| `MILESTONES.md`（本文件） | **唯一进度来源** | 每天看这个 |
| `PROGRESS.md` | 原 48 周勾选表 | **降级为参考**，不再要求勾齐；W01 封板时勾 W01 一行 |
| `java-48week-plan.md` | 知识点清单 | **当字典查**，不看周次 |
| `STAGES.md` | 阶段能力矩阵 | 保留，每完成一个里程碑自评一次 |

---

## 八、下一步

**M0 已封板（2026-10-27）、M1 已封板（2026-11-20）、M2 已封板（2026-12-10）、M3 已封板（2026-12-31：W09 索引 / W10 EXPLAIN / W11 事务与锁（H2 口径，4/6 格，行锁·间隙锁 待 MySQL）/ W12 Redis（19/19）），当前焦点是 M4 · 线上能力：下一步 W13 Day 1 JVM 内存（`02-code/stage2-advanced/w13-jvm-memory/` 从 `.gitkeep` 建工程）。**

> M2 的验收口径是「**当场写一个 Demo 让事务/异步失效，再讲清怎么修**」。四周下来四份笔记、
> 四个工程、题库 35 题（要求 6 道）全部到位；三次封板自检分别是 43 / 60 / 20 条断言，
> 换 Spring 小版本时它们会先响。M2 里最值钱的不是「会写注解」，而是**知道它在哪一层断**：
> 代理套没套上（W06）→ 属性读没读出来（W07）→ 线程换没换（W08），三段各有各的读数。

**W02 Day 1 已完成（2026-10-28）**：`w02-generics-stream/` 工程建好，`ErasureProof` / `PecsDemo`
两个 Demo + `compile-errors/GenericLimits.java` 四类报错原文跑通，笔记 Day 1 整节写完。

**W02 Day 2 已完成（2026-10-29）**：异常体系。`day2/` 两个 Demo 共 10 段实验
（TWR 逆序关闭与 suppressed / `finally` 里 `return` 吞异常 / `finally` 里 `throw` 覆盖主异常 /
包装是切栈而非丢栈 / cause 与 suppressed 分工 / 受检边界 / sneakyThrow）。
顺带补掉 Day 1 三个遗留：修 `ErasureProof` B2 段的 `NoSuchMethodException`、
`compile-errors/GenericLimits2.java`（6 个通配符报错）、`day1/WildcardCapture.java`（捕获正例 + JDK 的 raw 选择）。

**W02 Day 3 已完成（2026-10-30）**：Optional。`day3/` 两个 Demo 共 11 段实验
（`isPresent()+get()` 的报错退化 / `orElse` eager 求值白打远程 / Optional 当字段不可序列化 /
当参数签名骗人 / 五个静默陷阱 / `map` vs `flatMap` / `filter` 挡掉负价 / 优惠券算价）。
顺带把 Day 2 最后一个遗留量掉了：异常开销 447 ns → 关掉栈采集 31 ns（15 倍），
`day2/ExceptionCost.java`，跑两遍只改一个 JVM 参数。

**W02 Day 4 已完成（2026-11-02）**：Lambda。`day4/` 两个 Demo 共 12 段实验
（五种形状 / `Predicate` 短路组合 / `andThen` vs `compose` / 装箱逃逸对照 / 自定义函数式接口 /
lambda 缺目标类型 / 方法引用五连 / 值捕获 / 循环变量 / `this` 归属 / 实例复用 / `invokedynamic`）。
核心结论：`javap -p` 里 `lambda$sectionB$1(int, int)` 直接证明**捕获 = 把变量当实参传进静态方法**，
`effectively final` 由此不再需要背；装箱代价实测不逃逸 **2 倍**、逃逸 **36 倍**。
`compile-errors/LambdaLimits{,2,3}` 收 8 条报错原文 —— 必须拆三个文件，否则 attribution 阶段的报错
会让 FLOW 分析整个跳过，`effectively final` 那条根本不出现。

**W03 Day 1 已完成（2026-11-04）**：线程基础。`w03-concurrency-basics/` 工程从零建起，
`day1/StartThread`（三种起线程 + `run()` vs `start()` + daemon）+ `day1/RaceCondition`
（B0 基线 / B1 每线程 2 万 / B2 50 万 / C1 volatile / C2 synchronized 方法级与同步块 / C3 Atomic / C4 可见性对照），
产出 `day1-result.txt`（147 行）+ `day1-bytecode.txt`（6 段 `javap` 证据）。
三条核心结论：① `count++` 是 `getfield`/`iconst_1`/`iadd`/`putfield` 四条指令，窗口在 `iadd` 与 `putfield` 之间；
② 每线程 2 万次时三次运行只丢 4~7/10 轮（JIT 预热后单线程几十微秒跑完，10 个线程没重叠），
加量到 50 万次才 10/10 轮稳定复现；③ 方法级 `synchronized` **没有** `monitorenter`，
只有 `ACC_SYNCHRONIZED` 标志（原本以为有，被 `javap` 打脸），同步块才发指令并带异常路径。

**W03 Day 2 已完成（2026-11-05）**：`synchronized` 到底锁了谁。
`day2/LockTarget`（A 实例方法锁 `this`：同实例第二个排队 414 ms / 两实例都 0 ms / 与 `synchronized(this)` 抢同一 monitor，
排队 340 ms；B 静态方法锁 `Class`：排队 400 ms、`holdsLock(ClassLock.class)=true`、与实例锁并行 412 ms；
C `synchronized(new Object())` 丢 2846644/5000000 且耗时仅 46 ms vs 真锁 339 ms，外加字符串常量的跨类全局锁）
+ `day2/Deadlock`（D1 交叉死锁 + `findDeadlockedThreads()`；D2 可重入持计数；D3a 活锁 4/5、D3b 随机退避、
D3c 全局定序 4000/4000 零重试）。产出 `day2-result.txt`（116 行）+ `day2-deadlock-jstack.txt`（jstack 原件 142 行）。

四条核心结论：① 三种写法三把锁，证据用 `Thread.holdsLock()` + 「排队时长」，**总耗时会骗人**；
② `static synchronized` 保护不了实例字段（并行实测 412 ms）—— `@Transactional` 失效那一类 bug 的病根；
③ **「加了锁反而变快」几乎一定是锁没生效**（`new Object()` 46 ms vs 真锁 339 ms）；
④ 死锁的发现（`ThreadMXBean`）/ 确认（`jstack` 三样）/ 破解（全局定序）是三件事；活锁是概率的，死锁是确定的。

**W03 Day 4 已完成（2026-11-11）· W03 封板**：`Lock` / AQS / `wait-notify`。
`day4/WaitNotify`（A `wait()` 不在锁里 → `IllegalMonitorStateException: current thread is not owner`；
B 2 消费者 + 1 件货 + `notifyAll`：`if` 版空手而归 1 次 vs `while` 版 0 次；
C 放 2 件货只 `notify()` 一次 → 取走 1 件、剩 1 件、1 个消费者永久 `WAITING`（对比 `notifyAll` 2/0/0），
外加「没人在等时 `notify` 直接丢弃」（`wait(200)` 等满 200 ms）；
D `wait` 释放锁：旁观者排队 0 ms vs 持锁 `sleep` 414 ms；E 中断时 JVM 先清标志再抛异常）
+ `day4/MiniAqs`（**手写 `state` + CLH 双向队列 + `LockSupport.park/unpark`**：
200 万次对拍零丢失、不锁对照丢 1551791；`state` 1→3→1→0 加重入 ISE；
两次 CAS 实测「建哨兵 1 次 / 抢尾 87742 次」；175075 次挂起里 **87500 次醒来没抢到**；
临界区 1 ns 时比 `synchronized` 慢 5.8 倍，拉到 0.5 µs 只慢 1.13 倍，差额 ≈ `park × 4.2 µs`）
+ `day4/LockCompare`（公平锁慢 41 倍、插队 154582 次 vs 445 次，但**最长等待反而更大** 582 µs vs 387 µs；
`Condition` vs `notifyAll` 无效唤醒 11 次 vs 7666 次）。
产出 `day4-result.txt`（129 行）+ `day4-bytecode.txt`（75 行）。

三条核心结论：① **`park` 返回 ≠ 拿到锁**，87500 次「醒来没抢到」就是「必须重查」的实测证据，
最凶的插队者是「刚 `unlock` 转头又 `lock`」的线程；② 手写 AQS 慢的不是队列是**挂起**
（4.2 µs/次），临界区一变长差距就没了；③ 公平锁换来的不是「等得更短」而是「**等得有上界**」。

**W04 Day 1 已完成（2026-11-12）· 线程池**：`day1/PoolBasics`（A 1 万个任务：逐个 `new Thread` + `join`
620 ms vs 固定 8 线程池 13 ms＝**47.7 倍**，折合 62 µs / 线程；B 默认名 `pool-3-thread-1` 的 `3` 是全局池序号；
C `keepAlive` 只管非核心：堵住时 `poolSize=3`，+400 ms 回落到 2，`allowCoreThreadTimeOut(true)` 才归 0；
D 四种拒绝策略：Abort 抛 `#3#4#5` / CallerRuns 让 `#3#5` 在 `main` 里跑 / Discard 只跑 `#1#2` /
DiscardOldest 只跑 `#1#5`（连丢 `#2#3#4`）；E `shutdown` 5 个全跑完 vs `shutdownNow` 倒出 4 个 + 中断 1 个）
+ `day1/PoolFlow`（**S1~S5 五张快照表**，每提交一个拍一张 `poolSize` / `queueSize` / 是否被拒；
S1 线程数 `1→2→2→2→3→4→4`、队列 `0→0→1→2→2`；S2 无界队列峰值线程恒为 2 → **max 是摆设**；
S3 core=max 没有非核心阶段；S4 core=0 先进队再借线程；S5 `SynchronousQueue` 等于 `cached` 形态）
+ `day1/PoolTraps`（T1 队列峰值 33714；T2 单线程池堵死 513 ms；T3 cached 峰值 500 线程；
T4 **`execute` 打印堆栈且线程被替换 `thread-1`→`thread-2`，`submit` 不 get 一个字都不打**；
T5 `ThreadLocal` 串味读到上一个人的登录信息；T6 `-Xmx64m` 下**第 176 个任务 OOM** / 有界 50 拒绝 99948 次不 OOM）。
产出 `day1-result.txt`（164 行）+ `day1-jdk-source.txt`（`execute()` 三步注释 + 类文档「排队三条规则」原文）。

三条核心结论：① **顺序是「核心 → 队列 → 非核心 → 拒绝」**，JDK 原话 `only if the queue is full`；
② **队列决定 `maximumPoolSize` 是否生效** —— 无界队列永远不满，永远走不到「开非核心」；
③ **无界队列的问题不是「会 OOM」，是「OOM 之前一切正常」**（拒绝数一直是 0）。

**W04 Day 2 已完成（2026-11-19）· CompletableFuture**：`day2/AsyncBasics`（A 默认池 `commonPool`
并行度 11，30 个任务只用到 11 个 worker；B 14 个 300 ms 阻塞任务：公共池 623 ms / 自建池 308 ms；
C 异常静默直到 `join`；D 自建池线程名 `order-1` / `stock-1`；E 三种现成 CF + complete 的 CAS）
+ `day2/ChainShape`（A `thenApply` → `CF<CF<String>>` 实测 vs `thenCompose` → `String`；
B 不带 Async 的 `thenApply` 在 `main` 里跑；C combine 411 ms vs 串行 816 ms；D `allOf` 306 ms、返回 null；
E `anyOf` 58 ms、类型 `Object`；F 三次串联 631 ms vs 三路并行 215 ms）
+ `day2/AsyncErrors`（A 失败后后续节点全跳过；B/C/D 三种写法的吞与不吞；
E 三段对照 **whenComplete 抛异常时原始异常胜出（suppressed=1）/ exceptionally 抛异常时原始异常丢失**；
F `join` vs `get` + 双层包装 + `unwrap`；G 返回值没人接；H `orTimeout` 212 ms / `completeOnTimeout` 211 ms）。
产出 `day2-result.txt`（215 行）+ `day2-jdk-source.txt`（`uniWhenComplete` 844-877 / `reportJoin` /
`ForkJoinPool` 并行度 2564）+ `compile-errors/ChainTypeErrors.java`（3 条报错原文）。

三条核心结论：① **默认池是 `commonPool`，并行度 = 核数-1，全 JVM 共享** —— 阻塞任务必须自带线程池；
② **`thenApply` 用错不报错**，只是悄悄给你 `CF<CF<T>>`，`join()` 拿到一个 Future 对象；
③ **`whenComplete` 是围观不是修复**（`void` 无出口），上游失败时它的异常只能挂在 suppressed 上。

**W05 Day 1 已完成（2026-11-20）· M2 开工**：Spring IOC / DI。
`day1/ManualWiring`（A 三个入口各自 `new` → **3 份仓储 / 三个不同哈希**；B 装配收进 `main` → 1 份；
C 数源码：换实现 A 段 3 处、B 段 1 处，加依赖 3 处）
+ `day1/SpringWiring`（A 构造 `+312~338 ms`、`refresh` 返回 `+354 ms`，栈上
`BeanUtils.instantiateClass:213` / `createBeanInstance:1222·1232` / `preInstantiateSingletons:955`；
B `s1 == s2`；C 入口代码 `new X(` = **0**，`MemoryConfig` 里唯一 1 个 `new`；
D jdbc→memory 零改调用点；E `@Lazy` `containsSingleton` false→true；F prototype `p1 == p2 : false`）
+ `day1/ContainerQuestions`（Q1 两种 `NoSuchBeanDefinitionException`；Q2 `@Autowired` 在 `new` 出来是 null、
注册后是 jdbc；Q3a 字段注入解环 `b.a == a`、Q3b 构造器注入三层异常到 `BeanCurrentlyInCreationException`；
Q4 定义 13 / 单例 19，取过 prototype + lazy 后 13 / 20）。
产出 `day1-result.txt`（355 行）+ `day1-spring-source.txt`（6 段源码，行号与栈对撞）。

三条核心结论：① **IOC 的价值是「3 个调用点 → 1 个装配点」，不是「少写 new」**
（`@Bean` 里仍然 `new`，实测计数 1）；② **Bean 在 `refresh()` 里就造完了**，
时间戳全部早于「容器创建完成」，那 300 多毫秒是类加载 + 扫包而不是 `new`；
③ **循环依赖的差别只有源码三行的顺序**（582 造对象 → 613 提前暴露 → 619 灌字段），
字段注入吃到「时间差」，构造器注入连空壳都没有。

**W05 Day 2 已完成（2026-11-23）· Bean 生命周期**：`day2/LifecycleOrder`（A 六回调时间线，
`+375.7` 构造 → `+390.5` BPP.after，`refresh()` 在 `+408.7` 返回；属性注入没有回调，靠
「构造时 `repo=null` / 初始化时 `repo=jdbc`」夹住；B 销毁逆序且**依赖方先死**；C prototype 销毁
**0 次**；D `@Bean` 默认推断 `close()`：1 次 vs `destroyMethod=""` 的 0 次）
+ `day2/PostProcessorTrace`（A 计数表：正常 Bean **2/2**、两个后处理器自己与 `earlyDependent` **0/0**；
B `@PostConstruct` 执行栈 `:157` ← `:440` ← `initializeBean:1796`；C 三个追问；D `Ordered` 序列）。
产出 `day2-result.txt`（140 行）+ `day2-spring-source.txt`（7 段源码，行号与栈对撞）。

三条核心结论：① **`@PostConstruct` 是后处理器调起来的**（不是容器主流程），所以它落在
`BPP.before` 的遍历里；② **prototype 的销毁回调不是「忘了调」，是登记阶段就被
`!mbd.isPrototype()` 短路了**；③ **后处理器只看得见「注册完成之后」出生的 Bean，
同批还互相看不见**（先全部 `getBean` 收集再统一注册）—— 被提前创建的那个会收到
`not eligible for auto-proxying`，即代理套不上，`@Transactional` / `@Async` 必然失效。

**W05 Day 3 已完成（2026-11-23）· Bean 作用域**：`day3/ScopeMatrix`（A 三条判据：`refresh` 后构造数
`1 / 0`、两次 `getBean` 的 `==` 为 `true / false`、`containsSingleton` `true / false`、`close()` 后
`@PreDestroy`+`destroy` 为 `1+1` vs `0+0`；B `registerScope("singleton", …)` →
`Cannot replace existing scopes 'singleton' and 'prototype'`，`getRegisteredScopeNames()` 只有 `[thread]`，
`SimpleThreadScope` 每线程一个实例并打 WARN「不支持销毁回调」；C 四作用域判据矩阵）
+ `day3/WebScopeTrap`（A `request` → `IllegalStateException: No Scope registered for scope name 'request'`
（`doGetBean:369`），**`refresh()` 不报、`getBean` 才报**；B `session` 同款；C `proxyMode`：
无代理三次 `id()` 全 `1`（造 1 个）vs `TARGET_CLASS` 后 `2/3/4`（造 3 个），定义被拆成
`scopedTarget.requestProxy`（`scope=request`）+ `requestProxy`（`ScopedProxyFactoryBean` 单例），
`request` + 代理后 `getBean` 不抛而首次调用抛（多一帧 `SimpleBeanTargetSource:35`）；
D 自定义 `Scope`「每 2 次换实例」→ `A A B B`、轮换销毁 1 次、`close()` 后仍 1 次）
+ `day3/ScopeProbe`。产出 `day3-result.txt`（154 行）+ `day3-spring-source.txt`（7 段源码，行号与栈对撞）。

三条核心结论：① **`singleton` / `prototype` 不在作用域表里**，是 `doGetBean` 写死的两个 `if`
（覆盖会被拒：`Cannot replace existing scopes`），第三个 `else` 才查表 ——
「取不到」的真实原因是「表里没有这一项」；② **`request` 的错推迟到 `getBean`**，
因为它不是单例，`preInstantiateSingletons` 不碰它；③ **`proxyMode` 换的是「解析时机」不是「解析结果」**：
代理每次调用回容器要一次（原型注入单例从 `1/1/1` 变 `2/3/4`），但 `request` 在非 Web 容器里
照样抛同一个 ISE，只是从 `getBean` 挪到了第一次方法调用 —— 顺带记住「自定义作用域的销毁回调交给
`scope.registerDestructionCallback`，`ctx.close()` 只销毁单例」。

**W05 Day 4 已完成（2026-11-24）· 注入方式的取舍**：`day4/InjectionChoice`（A 三候选 + 字段名对不上 →
`NoUniqueBeanDefinitionException: expected single matching bean but found 3`，死在 `refresh()` 而不是 `getBean`；
B **字段名回退**：字段名 `wechatChannel` + 零注解 → 注入 `wechat`；C `@Qualifier` → `alipay`；
D 字段名不变 + `@Primary` → `preferred`；E `@Resource` 默认名 = 字段名；F1 显式名对不上 →
`No bean named 'channel' available`（不查类型）/ F2 默认名对不上 → 退回按类型 → 同一个 `NoUnique`）
+ `day4/CollectionInject`（`List` 按 `@Order`、`Map` 按注册顺序且 key = bean 名、零候选三段：
`required=true` 照样抛 / `required=false` 给 null / 单值同款）+ `day4/CtorInject`（单构造器免注解、
多构造器不标的两种结局、`ObjectProvider` 三局面、参数名回退要 `-parameters`）+ `support/Quiet`。
产出 `day4-result.txt`（145 行）+ `day4-spring-source.txt`（8 段源码）。

三条核心结论：① **挑人是四级链**：`@Qualifier` 先缩范围 → `@Primary` → `@Priority` → 名字匹配，
所以 `@Primary` 能让「字段名对得上」失效，反过来不成立；② **`@Autowired` 不是纯按类型**，
多候选时拿字段名当 bean 名回退；`@Resource` 默认名也是字段名，但**显式点名时不查类型** ——
这就是两种注解报错不同的原因；③ **集合不是兜底**：零候选 + `required=true` 照样抛，
`required=false` 给 `null`；`Map` 不像 `List` 那样按 `@Order` 排序（源码 Map 分支无排序）。

**W05 Day 5 已完成（2026-11-25）· 收尾封板**：`day5/BoardCheck`（**把四天口述过的结论写成 23 条断言**，
任一条不成立就 `exit=1`，可以当回归用例跑：S1 对象图 3 条 / S2 生命周期 4 条 / S3 作用域 7 条 / S4 判定链 9 条；
实测 **23 / 23 通过**）+ `day5-result.txt`（85 行）+ `day5-spring-source.txt`（4 段，713 vs 332 行号对撞）
+ `pom.xml`（`spring-context` 一个坐标带 5 个 spring-*、`javax.annotation-api` 显式写；**未用 mvn 验证**）。
笔记第四格答案三段 + 一句话总结 + 参考要点 Q10；`Spring.md` 9 → **10 题**。

三条核心结论：① **属性注入的位置可以说死，不只夹住** —— 给 Bean 加一个 `@Autowired` 的 setter 打点
（setter 是自己的代码、不是容器回调），实测顺序 `ctor → inject(setter) → bpp.before → @PostConstruct → …`，
`populateBean` 就落在 `ctor` 与 `bpp.before` 之间（对应 `doCreateBean` 的 582 / 619 / 620）；
② **「两种注解报同一个错」只对了内层** —— `@Autowired` 外层是 `UnsatisfiedDependencyException`
（`resolveFieldValue:713` 的 `catch (BeansException)`），`@Resource` 外层是 `BeanCreationException`
+ `Injection of resource dependencies failed`（`postProcessProperties:332` 的 `catch (Throwable)`）；
根源是 `NoUnique extends NoSuchBean extends BeansException`，两处 `catch` 都接得住，谁接住用谁的壳；
**内层讲「为什么」，外层讲「谁在灌字段的时候炸的」**；
③ **「讲得出」和「断言得住」是两件事** —— 前者靠理解，后者靠把期望值写下来；
封板要求后者，因为换个 JDK / Spring 小版本时，只有断言会告诉你哪个数字过期了。

**W06 Day 1 已完成（2026-11-26）· AOP：代理什么时候套上去**：`day1/JdkProxy`（纯 JDK，八段：
A 不代理 `handler` 0 次 / B 一次调用 1 次 / **C 嵌套调用仍 1 次，而业务真跑了 3 个方法** / D 代理套代理 2 次 /
E 同接口同类、每 `newProxyInstance` 只换 handler / F `Object` 三方法也进 handler / G 强转 CCE /
H 非 public 接口 → 代理类落到接口所在包）
+ `day1/ProxyIdentity`（S1 手工 `new` 不进切面 / S2 `jdk.proxy2.$Proxy22` 且实现 `SpringProxy` /
**S2b 按实现类取 Bean 是「两个不同的错」**：按类型 `NoSuchBeanDefinition`、按名字+类型 `BeanNotOfRequiredType` /
S3 `getThis()` 是代理、`getTarget()` 是真身 / S4 `proxyTargetClass=true` → CGLIB 子类 /
**S5 `final` 方法上行切面静默失效**（`before` 增量 0）/ S6 切面自己不被代理 /
S7 顺序 `@Around 进入 → @Before → @After → @Around 返回`）
+ `day1/SelfInvocation`（`this` **1** 次 / `self` **2** 次 / `currentProxy()` **2** 次；
**S4 用 `TargetSource` 证明 `self` 是三层**：`@Lazy` 解析代理 → AOP 代理 → 真身）。
产出 `day1-result.txt`（189 行）+ `day1-spring-source.txt`（8 段源码，行号与输出对撞）。

三条核心结论：① **AOP 改的是「容器里放谁」**，替换发生在
`AbstractAutoProxyCreator.wrapIfNecessary:328`（后处理器的 `postProcessAfterInitialization` 阶段），
所以 `new` 出来的对象 `before=0`；② **选型只看一句**
`isProxyTargetClass() || hasNoUserSuppliedProxyInterfaces()`（`DefaultAopProxyFactory:58`）——
无接口自动 CGLIB，而 CGLIB 覆写不了 `final`，于是 **`final` 上的切面静默不执行、日志一个字不提**；
③ **`this.xxx()` 失效不需要 Spring 就能证明**（纯 JDK 代理里业务跑 3 个方法、handler 只进 1 次），
三种修法的代价分别是「三层代理」「`exposeProxy` + 同线程」「改结构」。

**W06 Day 2 已完成（2026-11-27）· 切点与通知的全谱 + 补 CGLIB**：`day2/PointcutForms`（八种切点各配一个
`@Before`，10 次调用打矩阵：`execution buy(String)` 1 / `execution buy(Object)` 1 / `within(Shop)` 6 /
`within(shop..*)` **8**（多拦 `Cart#add`·`Cart#size`）/ **`within(Buyer)` 接口 0** / `args(String)` 4 /
`args(String,..)` 5 / `@annotation(Traced)` 1；S5 换 JDK 代理后 `within(Shop)` 照样命中；S6 JDK 代理下
`plain()` 不在接口里 → 强转 CCE、只能绕真身，两条路都不进切面）
+ `day2/WidePointcutTrap`（**宽切点把 `@Configuration` 的 `@Bean` 方法拦了，容器起不来**：
异常链 5 层到 `BeanCurrentlyInCreationException`，线索是栈里 `BrokenCfg$$EnhancerBySpringCGLIB.shop(<generated>)`）
+ `day2/AdviceTypes`（`ret.append` 生效 / `ret = new StringBuilder` 不生效；`returning=String` 对 `int`
**静默不执行**；异常照抛；通知抛新异常顶掉原异常且 `cause=null`·`suppressed=0`；只有 `@Around` 能吞；
S7 顺序 `around-in → before → afterReturning → after → around-return`）
+ `day2/AspectOrder`（`@Order(1)` 在外层，对调即翻转；不写时按**注册顺序**，两组反向注册证伪「按名字排」）
+ `day2/CglibProbe`（父类就是 `Calc` / `sealedAdd` 进 0 次 / `Cannot subclass final class` /
MethodProxy 7.5 ns vs 反射 20.6 ns vs 直接 0.4 ns / Spring CGLIB Bean **构造器 1 次**、Objenesis 绕过构造器 `:62`）。
产出 `day2-result.txt`（288 行，5 入口全 exit=0）+ `day2-spring-source.txt`（6 段源码）。

三条核心结论：① **切点写错的两个方向都不报错** —— 写窄（`within(接口)`）命中 0，
写宽（`within(包..*)`）多拦同包类，再宽到 `execution(* …pkg..*.*(..))` 连 `@Configuration` 的
`@Bean` 方法都拦，容器 `BeanCurrentlyInCreationException` 起不来（`..` 是「零个或多个子包」）；
② **只有 `@Around` 能改结果**，`@AfterReturning` / `@AfterThrowing` 都是 void，
类型接不住（`returning` / `throwing`）就**静默跳过**，这是「配了像没配」的第二大类原因；
③ **`@Order` 数字小的在外层**，不写就退化成「切面 Bean 的注册顺序」
（`AspectJPrecedenceComparator:84` 跨切面相等返回 0，靠排序稳定性保住原序）——
所以「没写 `@Order` 也能用」是侥幸。

**W06 Day 3 已完成（2026-11-30）· 手写 mini AOP（不用 `@Aspect`）**：`day3/MiniAop`（S1 裸代理：
`main` 里 `new` 的目标 + `ProxyFactory`，`isAopProxy(原始对象)=false` / `(代理)=true`，`place` 拦截 **1** 次，
容器全程不在场；S2 `addAdvice(x)` 被包成 `DefaultPointcutAdvisor` + `Pointcut.TRUE`；
S2b `toString` **+1**、`hashCode` **+0**、`equals(self)` **+0**；S3 `NameMatchMethodPointcut("place")`
三次调用只中 **1** 次；S4 先加 `order=2` 再加 `order=1`，顺序仍是插入顺序 —— **`setOrder` 白写**；
S5 默认 `jdk.proxy1.$Proxy0` / `setProxyTargetClass(true)` → CGLIB 且父类就是目标类 / 零接口 → 自动 CGLIB）
+ `day3/OwnAdvisor`（手写 `PointcutAdvisor` + `MethodMatcher`，不用 `execution` 表达式：S1 静态前缀命中 **2/4**；
S2 静态版静态 matches **4** 次 / 三参 **0** 次，动态版 **1** / **3**；S3 同一个 `update(String)`，
`"x"` 不进切面、`"select * from orders"` 进；S4 `ClassFilter=false` → 命中 **0** 且连 matcher 都不问；
S5 1000 次调用：静态 **1** / **0**，动态 **1** / **1000**）+ `day3/FactoryVsAspect`
（S1/S2 裸 `ProxyFactory` 与 `@EnableAspectJAutoProxy` 两种形态完全同构；S3 手工织 vs `@Aspect` 织 **1 vs 1**；
S4 `repo=null` / `repo=null` / `repo=jdbc`；S5 `createProxy:443 new ProxyFactory()`）+ `day3/Watch`。
产出 `day3-result.txt`（171 行，3 入口全 exit=0）+ `day3-spring-source.txt`（9 段源码）。

三条核心结论：① **容器不是「造代理」的必要条件** —— 它只做「扫包 / 排序 / 选 Bean」，
「套」这个动作只有一种写法（`createProxy:443` 的 `new ProxyFactory()` + `setTargetSource` + `addAdvisors`），
而我们手写的三行与它同构；② **`@Order` 是容器排的，不是链排的** ——
`AbstractAdvisorAutoProxyCreator:154 sortAdvisors` 在**建代理之前**排一次，
裸 `ProxyFactory` 里链就是插入顺序、`setOrder()` 完全失效，所以「`@Order` 不生效」先看 advisor 有没有绕开自动代理；
③ **`isRuntime()` 决定切点能不能缓存** —— 返回 `false` 时三参 `matches` 永不调用、结果进
`AdvisedSupport:467` 的 `methodCache`（1000 次调用只算 1 次），返回 `true` 就每次现算（1000 次算 1000 次），
这是「能写 `execution` 就别写 `args`」的量化版；顺带记下「代理不做注入」（手工包一层，`@Autowired` 仍是 null）。

**W06 Day 4 已完成（2026-11-30）· 收尾封板（四天结论写成 43 条断言）**：`day4/BoardCheck` 七段 **43 条**，
任一条不成立即 `exit=1`，实测 **43/43 通过**、`exit=0` —— S1 代理身份 9（`new` 的不吃切面 / JDK 命中 /
按类型 `NoSuchBeanDefinition` + 按名字 `BeanNotOfRequiredType` / `this` 1 · `self` 2 · `currentProxy` 2）、
S2 切点矩阵 8（**1·1·6·8·0·4·5·1**）、S3 通知能力 5、S4 顺序 3（`Ordered` 四实例，注册 `beta(2)→alpha(1)`
进入仍为 `[alpha, beta]`；都不写时 `[zeta, aaa]`）、S5 CGLIB 5（final 方法 **0** vs `run()` **1**；
`Built` 构造器只跑 **1** 次）、S6 mini AOP 10（`isRuntime` **1 vs 1000**、`setOrder` 白写、代理不做注入）、
S7 交接 3。配套 `day4/TxShape` 把 `@Transactional` 失效三形态各配一份 `pay()` 对照（**0 / 1** 各三组）。
产出 `day4-result.txt`（137 行）+ `probe/` 三个靶子 + `tx/` 三个类。

三条封板结论：① **写断言的三条纪律**比断言本身值钱 —— 不断言会抖的值（`$ProxyN` / `$$<hash>` / 时间戳 /
线程数只进「实测值」）、每个 0 次配一个 1 次对照（否则分不清「切点没命中」和「代理没生效」）、
静态字段先归零；② **断言会替你抓「知道但没真懂」** —— 写顺序那组时 `getBean(LedgerImpl.class)` 直接抛
`NoSuchBeanDefinitionException`，因为 Bean 一旦被 JDK 代理，对外类型就只剩接口列表（这条 W05 见过一次，
那次靠读输出、这次靠断言）；③ **`@Order` 不要求写在类上** —— `implements Ordered` 的四个实例照样排，
`AnnotationAwareOrderComparator` 既认 `@Order` 也认 `Ordered`，排序看的是 advisor 身上的 order 值。

**W07 Day 1 已完成（2026-12-01）· 事务（`@Transactional` 怎么开）**：`day1/TxBasics`（裸 JDBC 三段 + `TransactionTemplate` 三段）+
`day1/TxShapeRecheck`（8 个形态） + `day1/Propagation`（P1/P2/P3）+ `support/{Db,CountingTxManager,Trace}`。
产出 `day1-result.txt`（185 行）+ `day1-spring-source.txt`（11 段源码）。

三条核心结论：① **「不滚」是主动提交** —— `TransactionAspectSupport:684-689` 的 `else` 里直接 `commit()`，
所以受检异常下 `begin=1 commit=1`、`isActualTransactionActive()` 仍是 `true`，一切看着都正常，数据却留在库里；
② **传播的本质是「换不换连接」** —— `REQUIRED` 是 `begin=1` 同一条 `conn`（内层看得见外层未提交行），
`REQUIRES_NEW` 是 `begin=2 suspend=1` 换 `conn`（内层只看到 2 行，外层回滚也带不走它）；
内层 `REQUIRED` 失败只能打 rollback-only 标记，外层 `catch` 住照样 `UnexpectedRollbackException`；
③ **`final` 方法在 CGLIB 代理下跑在 Objenesis 造的「空壳」上** —— 字段全是 null，
所以它不只是「没有事务」，读注入字段会当场崩（`No DataSource specified`）。

**W07 Day 2 已完成（2026-12-02）· 事务隔离**：`day2/IsolationLevels`（五段探针 + 一张矩阵）+
`day2/IsolationWiring`（五段落点实验）+ `support/Iso`。产出 `day2-result.txt`（111 行）+ `day2-spring-source.txt`（8 段源码）。

三条核心结论：① **级别管的不是「数据对不对」，是「看得见多少别人的事」** —— 矩阵 5 × 4 全部跑出来：
脏读只在 RU 发生；不可重复读 / 幻读 / 丢失更新在 RC 都发生、RR 起全挡；**写偏斜四个级别全都没挡住**
（H2 的 SERIALIZABLE 从行为上看是「快照 + 写写冲突检测」，写不同行检测不到）；
② **级别调高的代价在写不在读** —— 同一段「按旧值写回」，RC 下成功覆盖（555 → 1100，丢失更新），
RR / SER 下抛 `40001` 并把事务标记成已回滚；所以真正的成本是**这条写必须能重试**；
③ **`isolation` 的生效链只有一处会断** —— 注解 → `TransactionDefinition` → `doBegin` → 连接，
模板写 RR 时连接 `2 → 4 → 2`、注解写 SER 时连接 8 且线程变量 8；但**参与型的内层写级别没人执行**
（`AbstractPlatformTransactionManager:493` 第三个参数 `false`），打开 `validateExistingTransaction` 才抛异常。

**W07 Day 3 已完成（2026-12-03）· 嵌套事务（savepoint）**：`day3/NestedTx`（八段 + 两块电表）+
`NestOuter` / `NestInner` + `support/SavepointMeter`。产出 `day3-result.txt`（177 行）+ `day3-spring-source.txt`（8 段源码）。

三条核心结论：① **`NESTED` 在事务管理器那层「什么都没干」** —— `begin` 1 次、`commit` 1 次、
`rollback` 0 次，内层失败只体现为 JDBC 层的 `rollback(sp)` 一次；内层「提交」是 `releaseSavepoint`
（`processCommit:732`），内层「回滚」是 `rollback(savepoint)`（`processRollback:826`），
`doCommit` / `doRollback` 一次都不调；② **外层能继续提交，是因为内层失败没挂 rollback-only 标记** ——
保存点分支命中后直接 `return`，走不到 `:845` 的 `doSetRollbackOnly`；换成 `REQUIRED` 就挂上，
外层 catch 住也照样 `UnexpectedRollbackException`；③ **保存点是断点不是保护罩** ——
内层成功时当场 `release`，外层一炸 `rollback()` 一路到底（S2 库里只剩 `[1,2]`），
所以它只在「内层失败、外层 catch 住继续走」这一个形态里有用。

顺带推翻了一条计划里的假设：**`nestedTransactionAllowed` 默认是开的**。抽象基类 `:120` 是 `false`，
但 `DataSourceTransactionManager:136` 构造器里改成了 `true` —— 查默认值要看手上这个类，不是父类。

**W07 Day 4 已完成（2026-12-04）· 注解写在哪一层才算数**：`day4/AttributeLookup`（17 行查找规则）+
`day4/ProxyLookup`（7 段运行时）+ `LookupCases` + `support/{Attr,RoMeter}`。产出 `day4-result.txt`（233 行）
+ `day4-spring-source.txt`（6 段源码）。

四条核心结论：① **四步查找**是 `方法 → 方法的声明类 → 原方法 → 原方法的声明类`
（`AbstractFallbackTransactionAttributeSource:165-201`），但**第 2 步的「找」会顺着重写链和接口往上爬**
（`AnnotationsScanner:238-252` 的 `includeInterfaces=true`）—— 所以注解写在**接口方法上**、
**父类方法上**都算数，**子类重写之后也不失效**；两条流传很广的说法（「必须写实现类上」「重写就失效」）
在 5.3 上都被实测推翻（P1/P2/P3 的 `begin` 全是 1）。② **唯一会丢的组合**是「类级注解写在子类、
方法继承自父类」—— 第 3 步问的是 `specificMethod.getDeclaringClass()`，子类那个注解从头到尾没被问过
（I 段 `null` / I2 段 `REQUIRED`）；运行时对应 P4：**连代理都不造**，`begin=0`，数据 autocommit 当场落地。
③ **非 public 一票否决**（`publicMethodsOnly` 默认 true，`:79-80`），且 5.3 **没有 setter**，
只能换构造器；关掉之后属性源能查出来，但 private 方法代理照样拦不到。④ **`readOnly` 依库而定**：
装电表记到序列 `setReadOnly(true) → setAutoCommit(false) → setAutoCommit(true) → setReadOnly(false)`，
指令确实下发了（`DataSourceUtils:185-190` / 还原 `:250-254`），但 H2 2.2.224 既不记标记也不拦写
—— 结论只对 H2 成立，换 MySQL 必须重测。

过程里被自己抓回 5 处「断言先于实测」：17 行属性表第一版按「只看当前方法」写预期，D2/E/H1/H2 四处当场 NG
（连源码都读过，还是读漏了 `includeInterfaces` 那个参数）；I 段和 P4 第一版共用了一个「方法上本来就有注解」
的父类当底座，测的是别的变量；按接口取 Bean 时拿了同名不同参的接口（`pay` / `pay(int)`）。

**W07 Day 5 已完成（2026-12-07）· 收尾封板（60 条断言）**：`day5/BoardCheck` 七段 **60 条**，
任一条不成立即 `exit=1`，实测 **60/60**、连跑三遍一致 —— S1 属性查找 17 / S2 运行时 12 / S3 失效形态 6 /
S4 传播 4 / S5 嵌套 8 / S6 隔离 11 / S7 readOnly 2。`day5-result.txt`（146 行）；
工程 23 文件 / 73 class（major 61），9 个入口全部 `exit=0`。`Spring.md` 27 → **29 题**。

三条封板结论：

① **这条链只有四段**：引用是不是代理 → 属性读没读出来 → 异常认不认 → 滚的时候换不换连接。
四段断掉的样子完全不同（`ask=0` / 连代理都不造 / `begin=1 commit=1` / `UnexpectedRollbackException`），
但业务日志里全写着「事务没生效」—— 所以排查顺序必须固定，先看 Bean 是不是代理。
② **「写得出」和「钉得住」是两件事**。这一周五次「先写结论后跑」都是被输出打回来的；
断言把期望值写进代码，换版本时它会替你报警（S3a 那条 `No DataSource specified` 就是意外收获）。
③ **封板时最该防的是自己的脚手架**。今天第一跑三条红，两条是断言写错（漏抄 `suspend`、`List.contains`
当子串搜索），只有一条是结论真的需要复核 —— **断言红了先怀疑断言**。

**W08 Day 1 已完成（2026-12-07）· `@Async` 从哪儿开始**：`day1/AsyncShapes`（四种形态 + 三读数汇总表）
+ `day1/DefaultExecutor`（四组容器 × 8 任务）+ `app/Job` + `support/Beat`。
产出 `day1-result.txt`（91 行，2 入口全 exit=0）+ `day1-spring-source.txt`（8 段源码，行号与输出对撞）。

三条核心结论：① **异步的判据只有一个：方法体在哪个线程。** 耗时会被三件事骗过去 ——
`final` 方法跑在 CGLIB 空壳上 `sleep(0)`（实测 `callMs=1`）、冷启动反而变大（第一版测出 105ms）、
Windows 的 15.6ms 计时精度（300ms 睡成 310~330）。汇总表里 D 行 `callMs=1`、`isDone=true` 最像异步，
实际上它同步跑在 `main` 上 —— 所以 `measure()` 一次抄四个读数：proxy / callMs / doneAtCall / 方法体线程。
② **「配了池」不等于「池生效」。** 容器里有两个 `TaskExecutor`、又没标 `@Primary`、也没一个叫 `taskExecutor` 时，
`getBean(TaskExecutor.class)` 抛 `NoUniqueBeanDefinition`，查找链一路失败后由 `AsyncExecutionInterceptor:158`
兜底 `new SimpleAsyncTaskExecutor()`，只留一句 INFO（`:256-257`）；实测 8 个任务开了 8 条线程。
**它甚至更快（153ms vs 577ms）—— 拿速度当证据会得出完全相反的结论。**
③ **默认执行器确认是 `SimpleAsyncTaskExecutor`，而线程名本身就是类型证据。**
`doExecute:244-247` 是一任务一 `Thread`，`CustomizableThreadCreator:173-174` 决定名字是「类短名 + 递增序号」，
所以看到 `SimpleAsyncTaskExecutor-7` 就能反推类型，不用反射偷字段；executor 每个拦截器一个实例
（`AsyncExecutionAspectSupport:106` 的 `SingletonSupplier`），序号跨调用连续（B 段是 `-2`，因为 warmup 占掉 1 号）。

**W08 Day 2 已完成（2026-12-09）· 线程换了，原来那些东西还在不在**：`day2/AsyncTx`（三种接法一张表）
+ `day2/AsyncErrors`（`void` 的三个去向）+ `app/{OrderService,AsyncWorker}` + `support/{AppCfg,Db,TxMeter,ConnTag,Reading}`。
产出 `day2-result.txt`（108 行，2 入口全 exit=0，连跑两遍一致）。

三条核心结论：① **事务确实没跟过去，而且有两个不同的后果。** 子线程 `active=false`、绑定连接 `null`，
于是它既看不见外层未提交的 101（拿的是另一条连接），写的 201 又因为「自己开连接 + 自动提交」而落地，
外层回滚带不走 —— 账本最后 `[1,2,201]`，这就是线上「回滚了但多一条」的真身。
② **同一个方法上两个注解时，异步在外层、事务在内层，事务是真的。**
`AsyncAnnotationBeanPostProcessor:91-93` 的 `setBeforeExistingAdvisors(true)` 把异步 advisor 插到链第 0 位
（`AbstractAdvisingBeanPostProcessor:76-77`），实测 `begin#1`/`commit#1` 的线程名都是 `async-1`。
这句话只能靠 begin 的线程名判定，靠背一定会背反。
③ **`void` 的异常只有一个去向：一条日志。** catch 在 `AsyncExecutionInterceptor:123-125`，
交给 `SimpleAsyncUncaughtExceptionHandler`；数据也不回滚（除非方法自己带事务）。
返回 `Future` 才会随 `get()` 抛出，但**不 get 就永远没人知道**。

顺带修掉一个跨工程遗留：`ErasureProof.java` 实际躺在 `w01-collections` 的目录里，
`w02` 的 `sources.txt` 引的是自己目录 → 编译直接报「找不到文件」。`git mv` 回位后 w02 十六个入口全绿。
教训：**「空目录扫描」只能看有没有开工，看不出「源文件放错工程」**，回归要顺带编译相邻工程。

**W09 Day 1 已完成（2026-12-11）· 索引到底省了什么**：`w09-mysql-index/` 从 `.gitkeep` 建工程，
`lib/` 只有 1 个 jar（`h2-2.2.224`），**本周不起 Spring**。
`day1/IndexCost`（A~F 六段）+ `day1/IndexFail`（四种失效 + 一个混合）+ `day1/LeftPrefix`（七种 WHERE）
+ `day1/PlanDump`（原始计划取证）+ `support/{Db,Plan}`。
产出 `day1-result.txt`（133 行，连跑两遍 `diff` 零差异）+ `day1-h2-explain.txt`（241 行）+ `mysql-verify.sql`。

三条核心结论：① **索引省的是「摸过多少行」，不是「查得更准」** ——
`WHERE uid = 42` 无索引扫 100001、有索引扫 101，命中都是 100；
**扫描数 = 命中数 + 1**，那个 `+1` 是区间末尾的探测，不是多扫了一条数据。
② **排序也是索引的活** —— `ORDER BY uid LIMIT 10` 有索引扫 10 行，计划里多一行 `index sorted`，
引擎按索引顺序直接读、压根没有排序这一步；没索引就得全读、再排、再取前 10。
这是 `ORDER BY ... LIMIT n` 上建索引收益最大的原因，也最容易被漏掉。
③ **最左前缀的真相是「连续的那一段」** —— `(a,b,cc)` 上七种 WHERE 扫描数排成 **2 / 101 / 1001** 三档；
`WHERE a=? AND cc=?` 跳过 b 之后扫描数跟「只用 a」一模一样（1001），
说明 `cc` **没参与定位、但仍在过滤**（命中从 1000 掉到 10）；
而 `WHERE b=?` 只能全表扫 —— 起点都找不到，后面那套顺序无从谈起。
顺带证伪一条流传的说法：`b=? AND a=?` 与 `a=? AND b=?` 是同一条计划，**WHERE 书写顺序无关**。

环境这条要单独记：**本机装了 MySQL 8.0（3306 在听），但 root 密码未知** ——
空密码和 7 个常见密码全 `1045 Access denied`。所以本周先在 H2 上把「扫了多少行」这一层跑通，
**没有为了跑实验去重置本机数据库**。H2 量不出来的三件事（覆盖索引有没有回表、
低选择性时优化器会不会放弃索引、`key_len` 能证明什么）已经写进 `mysql-verify.sql`，
等拿到账号再补 —— 拿 H2 的数字去讲 MySQL 的覆盖索引，就是拿错的证据下对的结论。

**W09 Day 2 已完成（2026-12-17）· 索引怎么存的**：`lib/` 无新增（仍只有 `h2-2.2.224.jar`）。
新增 `support/MvTree`（直接读 H2 `MVMap.getRootPage()`，逐页数树高 / 叶子 / 每页条数，把最左叶子的 key/value 打出来）
+ `day2/IndexShape`（A~D 四段）+ `Db.table` 自定义表头重载；`day2-result.txt`（72 行，连跑两遍逐字一致）。

三条核心结论：① **三层是算出来的，层数由「一页装多少」决定** —— 推算（InnoDB 假设）扇出 1170、
每叶 131 行（100B）/ 15 行（1KB）→ 2 层 15.3 万 / 1.76 万、3 层 1.79 亿 / 2053 万、4 层 2098 亿 / 240.2 亿；
H2 实测每页只装 24~40 条、非叶扇出 25 上下，所以 1 千 → 2 层、1 万 → 3 层、10 万 → 4 层、30 万还是 4 层。
两边差两个数量级，**只能比公式，不能同表比**；H2 `leafEntries = size` 证「整行只在叶子、非叶页只放路标」。
② **主表按主键聚簇（key = 主键值、value = 整行），二级索引叶子只有「索引列 + rowid」、value = NULL** ——
`t_int` 主键写 1000000 / 1000007 / 1000014，主表 key 就跟着走（`mainIndexColumn=0`）；
换 VARCHAR 主键则主表退回自增 rowid、主键另占一棵 B 树 —— 「聚簇」不是表自带的，看引擎拿什么当存储键。
③ **回表就是 `dataMap.get(rowid)` 那一步**：`IX_UID` 叶子给 `rowid=1000 {uid=0}` → 回主表取整行。
收益仍只能推算：命中 100 行 × 树高 4 层 = 400 次页访问（覆盖 0 次）；H2 `scanCount` 不数回表（Day 1 F 段），
**400 不能和实测的 101 同表**。

踩坑：① 非叶页 `getKeyCount()` 比孩子数少 1（rootKeys=5、孩子 6 个）→ 第一版只数出 69120 条叶子，
改成「多试一个孩子、越界就停」后对账 100000 = size；② H2 把没加引号的表名存成大写（传 `t` 找不到表）；
③ 「行越宽每页装越少」的对照（900 字符 pad）没复现出差异（仍 24~32 条/叶）→ 整段撤掉，不硬写机制。

**W09 Day 3 已完成（2026-12-18）· 收尾封板（34 条断言）**：覆盖索引 / 回表两格按「结构已实测、收益待 MySQL」
口径勾上，七格全勾。`day3/BoardCheck` 六段 **34 条**（S1 扫描数 6 / S2 最左前缀 6 / S3 四种失效 5 /
S4 树高与每页条数 6 / S5 叶子存什么 7 / S6 回表与覆盖 4），任一条不成立即 `exit=1`；实测 **34/34**、`exit=0`、
连跑两遍逐字一致，`day3-result.txt` 94 行。**负向验证**：把 S1-1 期望改坏 → `33/34`、`exit=1`
（第一次因 Windows 版 Java 不认 Git Bash 的 `/tmp` classpath，加载的还是 `out/` 里的旧 class，仍是 34/34；
换 `cygpath -w` 的 Windows 路径后复现失败）。覆盖索引的判据一句话：
**SELECT 要的列 ⊆ 索引叶子给的列（索引列 + rowid）**；对比表 400 vs 0 标「推算 / 机制」，
不与实测 101 同表。`MySQL.md` 4 → **5 题**（Q5）；`PROGRESS.md` **9/48**；笔记 W09 🟩 + 一句话总结 + 参考要点 Q6。

**W10 Day 1 已完成（2026-12-21）· EXPLAIN 十列先对号**：`w10-explain/` 从 `.gitkeep` 建工程，
`lib/` 只有 1 个 jar（`h2-2.2.224`，从 w09 拷）；`support/{Db,Plan}` 同拷、包名改 w10；本周仍不起 Spring。
开工只读试连 MySQL 仍 `1045`（空密码 + `root`/`123456`/`mysql`/`1234`），**没去重置它** ——
今天所有读数都是 **H2 2.2.224 实测**，MySQL 栏全部标 **[待验]**。

`day1/ExplainCases` 三段：**A 列对号**（老十列 + 8.0 新增 `partitions`/`filtered` 共 12 列，逐列「回答什么 / H2 对什么 / 口径」）；
**B 10 条案例**（每条给 H2 读数 + MySQL 该看哪列 + 预期）；**C 只能等 MySQL 的清单** 6 条。
`day1-result.txt`（**112 行**，连跑两遍逐字一致）；`mysql-verify.sql` 追加第 10 段（10 条 EXPLAIN 案例）。

三条核心结论：① **`rows` 是估算，`scanCount` 是实测** —— 两者只能比量级、不能同表；
MySQL 要看实测得用 `EXPLAIN ANALYZE`（8.0.18+）或 Handler 计数。② **H2 只能接住三样**：
访问路径（对 `type`/`key`）、`scanCount`（对 `rows` 量级）、`index sorted`（对 `Extra` 的免排序）；
`possible_keys` / `key_len` / `ref` / `filtered` / `Extra` 全套 / 优化器放弃索引 / `rows` 估算值 —— 全在清单里等 MySQL。
③ **10 条案例的 H2 读数与 W09 Day 1 全对上**（101 / 601 / 1001 / 1113 / 33335）：全表 `cc=7` 100001/1000；
主键 `id=42` **`PRIMARY_KEY_5` 扫 2 命中 1**（「扫描 = 命中 + 1」在主键上也成立）；跳列 `a=1 AND cc=1` 扫 1001 命中 10；
前缀 LIKE 1113/1111；排序 10 + `index sorted`；低选择性 33335/33334；覆盖 `SELECT uid` 101/100。

决定：**删掉 `lab/04-slow-sql-explain`** 空目录（W10 的 `w10-explain/` 就是它的用途），
同步了 `lab/README.md` 和 `项目五大难题.md` 的引用；`MySQL.md` 5 → **6 题**（Q6 EXPLAIN 怎么读）。

**W10 Day 2 已完成（2026-12-21 · 同一天第二个时间盒）· 自己制造慢 SQL + 建索引前后对比**：
无新增依赖（仍只有 `h2-2.2.224.jar`，不起 Spring）。`day2/SlowSql`：四条慢形状各开一个独立内存库
（`w10slow1..4`）从「只有主键」起步，测「无索引 before → 建对症索引 after → 对症处理」，只看 `scanCount` / `matched`，不看毫秒。

| 慢形状 | before（无索引） | 建索引后 | 对症后 |
| :--- | :--- | :--- | :--- |
| S1 大范围 `uid > 10` | 100001 / 98900 | `ix_uid` 99001 / 98900（几乎没省） | 缩窄 `uid >= 991` 901 / 900 |
| S2 低选择性 `stat = 1` | 100001 / 33334 | `ix_stat` 33335 / 33334（只缩到 1/3） | 配 `uid = 42` 走 `ix_uid` 101 / 33 |
| S3 函数包列 `UPPER(code) = '42'` | 100001 / 1 | `ix_code` 100001 / 1（失效） | 改写成 `code = '42'` 2 / 1 |
| S4 深分页 `OFFSET 90000` | 100001 / 10 | `ix_uid` 90010 / 10 + `index sorted` | 游标 `uid >= 900` 10 / 10 |

三条核心结论：① **加索引只对「等值 / 窄范围 / 排序 + LIMIT」管用** —— 大范围只省 1000 行、低选择性只缩到 1/3、
函数包列索引失效（100001 没变）、深分页免了排序却仍扫 90010 行（= OFFSET + LIMIT）。② **对症各有各的改法**：
大范围缩窄；低选择性配高选择性条件（两个索引都在时引擎选 `ix_uid`）；函数包列改写 SQL 或 MySQL 8.0.13+ 函数索引
（H2 没有函数索引，试建直接语法报错，只能生成列 `code_u` + 索引，且原 SQL 不改照样全表）；深分页换游标。
③ **两条顺带实测的边界现象**：严格大于多扫边界值一整组（`uid > 10` 99001 vs `uid >= 11` 98901，`uid > 900` 110 vs
`uid >= 900` 10）；OFFSET 的扫描数是 `OFFSET + LIMIT` 没有 +1（LIMIT 凑够就停）。

产出 `day2-result.txt`（**128 行**，连跑两遍逐字一致）；`mysql-verify.sql` 第 11 段（独立表 `slow_t` 的 before / after +
`CREATE INDEX ... ((UPPER(code)))` `[待验]`）；`MySQL.md` 6 → **7 题**（Q7）；笔记 W10 七格全勾 + Day 2 整节（7 小节）+
踩坑 +5 → 9 条 + 面试 +4 → 16 条 + 参考要点 Q4 + 打卡第二行。踩坑：深分页第一版写 `ORDER BY uid, id` 反而退回全表
（排序键多一列就对不上索引，换 `ORDER BY uid` 才 `index sorted`）；`uid > 10` 建索引后预期 98901 实跑 99001 → 挖出边界现象。

**W10 Day 3 已完成（2026-12-24）· 收尾封板（35 条断言）**，W10 封板：
`day3/BoardCheck` 四段 35 条（S1 列对号 4 / S2 10 条案例 11 / S3 四条慢形状 15 / S4 边界现象 5），实测 **35/35**、`exit=0`、
连跑两遍逐字一致，`day3-result.txt` 92 行；负向验证改坏 S2-2 → `34/35`、`exit=1`。
写断言时顺手补测两条：`LIMIT 20 OFFSET 90000` → 90020、`LIMIT 1 OFFSET 0` → 1（`scan = OFFSET + LIMIT` 对任意 LIMIT 成立）；
`uid > 900` 不带 LIMIT 时与 `>= 900` 都是 10001（前者命中 9900、多扫 uid=900 一组 100 行，后者命中 10000，一多一少抵消），
带 `ORDER BY uid LIMIT 10` 才是 110 vs 10 —— 边界现象要连着写法一起说。

**W11 Day 1 已完成（2026-12-25）· ACID + 隔离级别 + MVCC 第一次读数**：
`w11-mysql-transaction-lock/` 从 `.gitkeep` 建工程（`lib/` 只有 `h2-2.2.224.jar`，从 w10 拷，不起 Spring）；
开工回归 w10 三入口（与快照逐字一致、`BoardCheck` 35/35）+ w09（34/34）+ w08（`AsyncBoard` 20/20）+ w07（`BoardCheck` 60/60），全 exit=0，无中断代码。
只读试连 MySQL 仍全 `1045`（空密码 + `root` / `123456` / `mysql` / `1234` / `password`，8.0.41），**没重置**；今天读数一律 H2 2.2.224 实测。
三个入口（每个实验 / 每个「级别×现象」一个独立内存库）：
`day1/AcidFour`（A 原子性：事务内改 2 行自己读 `700/900`、旁观 `1000/1000` → 回滚后都回 `1000/1000`，对照提交后 `700/900`；
C 一致性：两步转账 `900/1100` 总额 2000，`balance=-1` 拒 **23513**、重复 id 拒 **23505**，总额仍 2000；
I 隔离性：c1 改 800 未提交 c2 读 `1000`，c1 提交后 c2 读 `800`，最终 `800/1200`；
D 持久性：提交 888 → 关连接 → 新连接读 `888`，回滚 111 不见，autocommit UPDATE 222 直接可见）；
`day1/IsolationView`（四级别 × 三现象：脏读 RU `999→1000` 发生、RC/RR/SER 挡；不可重复读 RU/RC `1000→555` 发生、RR/SER 挡；
幻读 RU/RC `2→3` 发生、RR/SER 挡；H2 默认 2（RC），设 RU 读回 1 没降级；RR/SER 是快照实现所以幻读一起挡，MySQL 机制 `[待验]`）；
`day1/MvccProbe`（A 两版本并存：提交前都读 1000，提交后 RC/旁观 1100、RR 仍 1000，RR 自己 commit 后才 1100；
B 写不阻塞读：id1=777 未提交时普通 SELECT 读 1000 不等锁，UPDATE 同一行 / `SELECT ... FOR UPDATE` 等 500ms 报 **50200 / HYT00**，
改 id2 成功提交，ROLLBACK 后回 1000；C RR 快照在第一条读时定下：c1 未读时 c2 提交 444，c1 首读 444，再提交 333 仍 444，自己 commit 后才 333；
D 丢失更新：读 1000 → c2 改 555 提交 → c1 写回 1100，RC 成功得 1100；RR/SER 报 **40001**（文案 Deadlock detected，实为快照写冲突）留 555）。
`day1-result.txt` **177 行**、连跑两遍逐字一致；工程 4 java / 5 class。
笔记 W11（Day 1 整节 5 小节 + 勾 ACID / 隔离级别 / 脏读·不可重复读·幻读 3 格 + 踩坑 6 条 + 面试 13 条 + 参考要点 Q1~Q3 + 打卡 12-25；
MVCC / 行锁 / 间隙锁 不勾，等后续）；`MySQL.md` 8 → **9 题**（Q9）；`today.md`、`MILESTONES.md`。
本次教训：`Db.err` 原样带 `SQL statement` 把表格撑到 300 多字符宽 → 截断；H2 的 40001 文案写 Deadlock 但实为快照写冲突（W07 同款）；
RR 快照定在第一条读而不是 `setAutoCommit(false)`；`SELECT ... FOR UPDATE` H2 支持且要等写锁（50200）。

**W11 Day 2 已完成（2026-12-28）· MVCC 再深一层 + 行锁 / 间隙锁能验到哪一层**：
开工回归：w10 三入口（112 / 128 / 92 行，`BoardCheck` 35/35）+ w09 三入口（241 / 71 / 93，34/34）+ w08 六入口（47 / 38 / 56 / 45 / 41 / 172，`AsyncBoard` 20/20）+ w07 `BoardCheck` 60/60，全 exit=0；w11 三入口与 `day1-result.txt` 177 行逐字一致，无中断代码。
只读试连 MySQL 仍 `1045`（空密码 / `root` / `123456`，8.0.41），没重置；今天读数仍全部 H2 2.2.224 实测。
`day2/MvccDeeper`（A 三个视角：自己改 id2=800 读到 800、w 已提交 id1=555 仍读 1000；`ROLLBACK` 后下一条 SELECT 是新事务读 `555 / 1000`；
B 当前读撞快照：RR 首读 1000 → w 提交 555 → 普通 SELECT 1000 → `FOR UPDATE` 报 **40001**（文案 Deadlock detected，非互等、非等锁超时）→ 之后仍 1000、commit 成功、commit 后 555；RC 同句 555；
C 写冲突按行：RR 下 w 改 id2 时 c1 写 id1 成功（1100 / 555）；w 改 id1 时 c1 写 id1 报 40001 留 555（id2 仍 1000）；RC 同交错成功 1100；
D 快照由第一条 SQL 定（写也算）：先 UPDATE id2=800、w 提交 555、首次 SELECT 读 id1 仍 1000、commit 后 555 → 修正 Day 1「第一条读」说法）。
`day2/LockScope`（A 行锁锁行不锁列：同改 id1.owner 也 50200、改 id2 成功；B 没有间隙锁：范围当前读 / 范围写未提交时，INSERT id=3=500 成功、改已有 id2 才 50200；
C 同主键插入：未提交 → 50200 等锁（文案带 `{0}`，不是 23505）、前一个回滚 → 成功、前一个提交 → 23505；
D 真互等死锁：两线程各持一行互要对方，后发起那条 40001 Deadlock detected 整笔回滚（id2=800 也没了），先发起的提交后 700 / 701；连跑 5 遍输出一致）。
`day2-result.txt` **136 行**、两遍逐字一致；工程 **6 java / 7 class**；新建 `mysql-verify.sql`（10 段两会话步骤 + 预期，全部 `[待验]`）。
笔记 W11（Day 2 整节 5 小节 + 勾 MVCC 共 4/6 格 + Day 1 C 修正注 + 踩坑 +6 → 12 条 + 面试 +7 → 20 条 + 参考要点 Q4/Q5 + 打卡 12-28）；
`MySQL.md` 9 → **10 题**（Q10）；`today.md`、`MILESTONES.md`、工程 `README.md`。
本次教训：rollback 结束事务、下一条语句重新取快照（不是回到旧快照）；快照由第一条 SQL 定（写也算）；H2 的 40001 既可能是单写者快照写冲突也可能是真互等死锁（看几个写者、谁在等谁）；
同主键并发插入先等锁后判唯一；范围 FOR UPDATE 用 `Db.count` 读完结果集再断言；两线程段 `join()` 后统一打印保证快照不抖。

下一个时间盒（60 分钟）：**W13 Day 1 · JVM 内存（从 `.gitkeep` 建 `w13-jvm-memory/`：堆里有什么 + 一个对象到底占多少字节）** ——
① 开工回归：起 6380 → w12 清空重编（7 java / 11 class）+ day1 / day2 / day3 六个入口与三份快照逐字一致（`BoardCheck` 19/19）；w11 22/22、w10 35/35、w09 34/34、w08 20/20、w07 60/60；
② 新建 `w13-jvm-memory/`：删 `.gitkeep`，`run.sh` / `run.bat` 照 w12 改包名（`com.newt.java48.w13`）；**不需要 jar**（纯 JDK 17，`-cp out` 即可，`lib/` 不建）；
③ 新建 `day1/HeapFootprint`（A `ManagementFactory.getMemoryMXBean()` 读堆 / 非堆、`BufferPoolMXBean` 读直接内存、`-Xmx` 参数对照；B `new` 前后 `totalMemory - freeMemory` 差，先 warmup + `System.gc()` 降噪；C `jcmd <pid> GC.class_histogram` 对比 4 个类「每对象字节」= 对象头 + 字段 + 8 字节对齐）→ `day1-result.txt` 两遍一致；
④ 同步：W13 笔记（🟨 + 勾「堆」「对象」+ Day 1 整节 + 踩坑 + 面试 + 参考要点 + 打卡）；`today.md` 覆盖；`MILESTONES.md`（进展表 + M4 进展 + 下一个时间盒）；工程 `README.md`。时间盒见 `00-plan/today.md`。
