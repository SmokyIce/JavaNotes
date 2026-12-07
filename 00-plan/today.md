---
title: 今天做什么
date: 2026-12-07
weekday: 周一
milestone: M2 · Spring 内核
task: W08 Day 1 — @Async 从哪儿开始
status: 已完成
---

# 今天 · 2026-12-07（周一）· 已完成

> 今天是**同一天的第二个时间盒**（上午先把 W07 封板了，60 条断言 60/60）。
> W07 讲「一次调用有没有事务」，W08 讲「调用被扔到另一个线程之后，原来那些东西还在不在」。
> 今天不学用法，只把「`@Async` 凭什么生效」这条链接回 W06 的代理。

## 一、先查的遗留

| 检查项 | 结果 |
| :--- | :--- |
| 清空 `out/` 全量重编 w07（22 文件 / 73 class，major 61）+ 跑 8 个入口 | ✅ 全 exit=0，行数 49/76/50/61/41/170/142/81，与 12-04 快照逐个一致 |
| w07 封板自检 `day5/BoardCheck` | ✅ 60/60，`exit=0`，146 行 |
| `01-notes` 里的未勾项 | W07 七格全勾；W08 的七格是今天起（今天勾三格） |
| `02-code` 空目录 | 只剩 `w08-` 起的 `.gitkeep`（未解锁，按口径不动）→ 今天从 `.gitkeep` 建 `w08-spring-async/` |
| 上一个时间盒留的待办 | 只有 `pom.xml` 那条（从 W05 挂到现在，本机无 Maven，仍标「未验证」） |

**结论：无遗留需补**（没有半截代码）。

## 二、今天做的五件事

| # | 做什么 | 产出 |
| -: | :--- | :--- |
| 1 | 从 `.gitkeep` 建 `w08-spring-async/`，`lib/` 直接沿 W07 的 11 个 jar | 工程骨架 + `run.sh` / `run.bat` |
| 2 | 先证「不生效」：没开 `@EnableAsync` / 自调用 / `final` 各配读数 | `day1/AsyncShapes`（4 形态 + 汇总表） |
| 3 | 查默认 executor：线程名、不同线程数、结束后存活数 | `day1/DefaultExecutor`（4 组容器 × 8 任务） |
| 4 | 把「三个判据」写成一次调用同时抄的四个读数 | `measure()`：proxy / callMs / doneAtCall / 方法体线程 |
| 5 | 快照 + 源码对照 + 笔记 + 题库 +2 + `today.md` / `MILESTONES.md` | 七份文件 |

快照：`day1-result.txt`（91 行，2 入口全 `exit=0`）
源码：`day1-spring-source.txt`（8 段，行号与输出逐条对撞）
工程：4 个 java / 11 个 class（major 61）

## 三、今天挖到的三个点

1. **异步只有一个判据：方法体在哪个线程。**
   耗时能骗人的地方有三处：`final` 方法在 CGLIB 空壳上 `sleep(0)`（`callMs=1`）、
   冷启动反而变大（第一版 105ms）、Windows 的 15.6ms 计时精度（300ms 睡成 310~330）。
   汇总表里 D 行 `callMs=1`、`isDone=true` 最像「异步成功」，其实是同步跑在 `main` 上。

2. **「配了池」不等于「池生效」。**
   容器里有两个 `TaskExecutor`、又没标 `@Primary`、也没一个叫 `taskExecutor` 时，
   `getBean(TaskExecutor.class)` 抛 `NoUniqueBeanDefinition`，查找链一路失败后
   `AsyncExecutionInterceptor:158` 兜底 `new SimpleAsyncTaskExecutor()` —— 只留一句 INFO。
   实测 8 个任务开了 8 条线程，而且看起来**更快**（153ms vs 577ms），因为压根没限流。

3. **线程名本身就是类型证据。**
   默认执行器就是 `SimpleAsyncTaskExecutor`，它的名字是「类短名 + 递增序号」
   （`CustomizableThreadCreator:173-174`），所以 `SimpleAsyncTaskExecutor-7` 比反射偷字段更直接。
   序号跨调用连续还顺带证明了「executor 每个拦截器一个实例、缓存复用」（`SingletonSupplier`）。

## 四、今天踩的坑（三个）

- **第一次测「调用即返回」得到 `callMs=105ms`。** 第一次调用要建拦截器、建线程、加载一堆类。
  加 `warmup()` 再测，降到 0ms —— 冷启动不能算进调用耗时，否则「异步」看起来像「慢」。
- **`final` 方法 `callMs=1ms`、`isDone=true`，像是异步成功了。** 它跑在空壳上，`this.cost` 是 0。
  把 `this.cost` 打进日志才看见那个 0 —— W07 那条坑的第二次出场。
- **没开 `@EnableAsync` 时 `callMs≈330`，不是 300。** 连跑两次都是 310~330，是 Windows 的 sleep 精度。
  所以只比「≈0 vs ≈300」这个量级，别拿标称值去扣「异步开销」。

## 五、环境备忘

- 跑今天：`./run.sh AsyncShapes` / `./run.sh DefaultExecutor`
- `lib/` 仍是 11 个 jar，本周**没有新增依赖**（`spring-context` 里有 `@EnableAsync`，`spring-aop` 里有拦截器）
- 快照生成必须带 `-Dsun.stdout.encoding=UTF-8`，否则中文和 JUL 日志混成 GBK 乱码
- 那句 INFO 日志（`No task executor bean found…`）是**证据**，快照里保留，别去压

---

# 下一个时间盒（60 分钟）

**W08 Day 2：线程换了，原来那些东西还在不在**

> 今天只证明了「活确实换了个线程」。明天要证明的是代价：
> 事务、`ThreadLocal`、请求上下文，全都绑在原来的线程上，换线程就是换了一份。

| 时间 | 做什么 | 产出 |
| -: | :--- | :--- |
| 10 分钟 | 复述今天：三个判据 + 查找链的三个岔口 | 口头过 |
| 25 分钟 | 真库量「异步方法里的事务在不在」：外层提交前后各发一次，子线程里查 `isActualTransactionActive()` 与连接绑定 | `day2/AsyncTx` |
| 15 分钟 | 三种接法：事务方法里发异步 / 事务方法调异步 / 异步方法自己开事务 | 同上，三段对照 |
| 10 分钟 | `void` 的异常去哪了：`SimpleAsyncUncaughtExceptionHandler` vs `Future.get()` | `day2/AsyncErrors` |

> ⚠️ 结论只能写「在这个脚手架下实测」：换 `TaskDecorator`、换 `ThreadPoolTaskExecutor` 的
> `contextAware`，或者换成 `CompletableFuture` 手写，行为都不一样。
> 别忘了 Day 1 的判据：**先看线程名，再看事务读数**，顺序反了会把「没换线程」当成「事务没生效」。
