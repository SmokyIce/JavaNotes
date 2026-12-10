---
title: 今天做什么
date: 2026-12-10
weekday: 周四
milestone: M2 · Spring 内核 → M3 · 数据层
task: W08 Day 3 — 上下文过不过得去 + 收尾封板
status: 已完成
---

# 今天 · 2026-12-10（周四）· 已完成

> 前两天已经证明「事务不会跨线程」。今天不学新注解，只把这件事还原成本质：
> `ThreadLocal` 按线程存，换线程就是换了一份 —— 事务只是它的一个受害者。
> 然后把三天的口述结论压成 20 条断言，让它们以后替人盯着。

## 一、先查的遗留

| 检查项 | 结果 |
| :--- | :--- |
| 清空 `out/` 全量重编 w08（21 文件 / 37 class，major 61）+ 跑 day1/day2 四个入口 | ✅ 全 exit=0，行数 47 / 38 / 56 / 45，与 12-07、12-09 一致 |
| w07 封板自检 `day5/BoardCheck` | ✅ 60/60，`exit=0` |
| `01-notes` 未勾项 | 只剩 W08 最后一格「接入自己的项目」（**今天给了清单，但本机没有真实工程，故意不勾**）+ W09 起未解锁 |
| `02-code` 空目录 | 只剩 `w09-` 起的 `.gitkeep`（未解锁，不动） |
| 中断的代码 | 无。四个入口昨天跑过、今天重编仍全绿 |

## 二、今天做的三件事

| # | 做什么 | 产出 |
| -: | :--- | :--- |
| 1 | 补上下文的量化：普通 `ThreadLocal` / 可继承的 / `RequestContextHolder` 三种变量 | `day3/ContextProbe`（A/B/C 段 + 汇总表） |
| 2 | `TaskDecorator` 到底救不救得回来：抓 / 放 / 清三步各一个读数 | 同上（C4 段）+ `support/DecoCfg` |
| 3 | 20 条断言封板 + 快照 + 笔记 + 题库 +2 + `PROGRESS` 8/48 | `day3/AsyncBoard` |

快照：`day3-result.txt`（221 行，`ContextProbe` + 20/20 断言，连跑三遍一致）
源码对照：`day3-spring-source.txt`（9 段，行号与读数对撞）
工程：`day3/` 8 个 java（合计 21 个 java / 37 个 class，`lib/` 11 → 12 个 jar）

## 三、今天挖到的三个点

1. **上下文不跨线程，这不是 Spring 的毛病，是 `ThreadLocal` 的定义。**
   普通 `ThreadLocal`：main 上 `订单#42`、异步线程 `null`；在异步线程里自己 `set` 一次又读得到 ——
   说明 `null` 是「这条线程从来没设过」，不是「值被清空」。
   `RequestContextHolder` 同款：默认那个 holder 就是 `NamedThreadLocal`（`RequestContextHolder.java:50-51`）。

2. **`InheritableThreadLocal` 靠不住，而且「靠不住」的方式很危险。**
   只在**新建线程**那一刻抄一次（JDK `Thread.java:456-458`）。池线程先建好再 set 就抄不到（读到 `null`）；
   池复用更糟：第一个任务在 `task-1` 时建线程，main 改成 `task-2` 之后，第二个任务读到的还是 `task-1` ——
   **脏值**。`null` 会当场报错，脏值会安静地把 A 用户的 traceId 写进 B 用户的日志。

3. **`TaskDecorator` 能成的原因只有一处源码：`ThreadPoolTaskExecutor.initializeExecutor:252-272`。**
   造池子时把 `execute()` 覆写了，先 `decorate(command)` 再 `super.execute(...)`；
   `decorate()` 在**提交任务的那条线程**上跑，所以抓得住提交方的上下文。
   代价是三步都得自己写：抓 / 放 / **`finally` 里清**（不清就复现上面那个脏值）。
   顺带：`submit()` 最后也走 `execute()`（`:376`），所以 `@Async` 返回 `Future` 同样会被装饰。

## 四、今天踩的坑（三个）

- **初版 B2 / B3 都读到 `main-v1`，看着像「继承一直生效」。**
  真实原因是 B1 那段用完没 `remove()`，而池线程在 warmup 提交那一刻就把 `main-v1` 抄走了。
  改法：每段之前 `remove()`，B2 用「先建池再 set」的顺序，B3 换一个全新的池。
  老毛病第 N 次：**线程级变量不归零，后一段就替前一段付账。**
- **`read()` 一开始打印的是 `Beat.who()`，每一行都显示 `main`。**
  那打的是「打印结果的线程」，不是「读变量的线程」。改成让被调方把「值 + 线程名」一起返回（`Read`）。
  读数和结论必须来自同一处，中间不能换人转述。
- **封板首跑就 20/20，反而更该怀疑自己写松了。**
  `S1-4` 那格如果不把 `cost` 设大，`final` 方法无论同不同步都是绿的。设成 300ms 之后再跑，
  仍然 `doneAtCall=true`、线程是 `main` —— 这才叫证据。**永远绿的断言只是装饰。**

## 五、环境备忘

- 跑今天：`./run.sh ContextProbe` / `./run.sh AsyncBoard`（短名会按 class 位置在 day1..day5 里找）
- `lib/` 11 → **12 个 jar**：新增 `spring-web-5.3.39.jar`（1,660,324 B，http=200）。
  `RequestContextHolder` 在它里面，而它不需要 servlet-api —— 自己实现 `RequestAttributes` 就够了。
- 快照生成必须带 `-Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8`；
  `AsyncBoard` 的 S4 段会故意打一条 SEVERE，**那是证据，不是失败**。
- 源码对照用的 `spring-web` / `spring-core` sources jar 在 `/tmp/ssrc`（临时目录，重下即可）

---

# 下一个时间盒（60 分钟）

**W09 Day 1：MySQL 索引 —— 先量「索引到底省了什么」**

> M2 到此封板。下一周换环境：不再有 Spring，只有一张表、几个查询和两台「读了多少行」的计数器。
> 判断标准也要换：**不拿毫秒当证据**，拿逻辑读次数和 `EXPLAIN` 当证据。

| 时间 | 做什么 | 产出 |
| -: | :--- | :--- |
| 10 分钟 | 确认数据库环境：本地有没有 MySQL；没有就用 H2，并在笔记里标明 | 环境结论 |
| 25 分钟 | 同一张表、同一批数据：走索引 vs 不走索引，量 `Handler_read_next` / `Handler_read_rnd_next` | `w09-mysql-index/day1/` 两个入口 |
| 15 分钟 | 三种失效现场各配一个对照：函数包列、隐式类型转换、`LIKE '%x'` | 同上（第三段） |
| 10 分钟 | 快照 + W09 笔记第一格 + `today.md` 换页 | 四份文件 |

> ⚠️ H2 的执行计划和 MySQL 不一样，**别把 H2 的 `EXPLAIN` 当 MySQL 的结论**。
> 本周可移植的那一层是「逻辑读次数」：它只回答「扫了多少行」，不依赖优化器实现。
> 明天开工直接从上面这张表的第一行开始。
