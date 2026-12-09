---
title: 今天做什么
date: 2026-12-09
weekday: 周三
milestone: M2 · Spring 内核
task: W08 Day 2 — 线程换了，原来那些东西还在不在
status: 已完成
---

# 今天 · 2026-12-09（周三）· 已完成

> Day 1 只证明了「活确实换了个线程」。今天量代价：事务、连接、上下文全都绑在原来那条线程上，
> 换线程就是换了一份。今天不讨论「怎么让事务跟过去」，只把「跟不过去」这件事量清楚。

## 一、先查的遗留

| 检查项 | 结果 |
| :--- | :--- |
| 清空 `out/` 全量重编 w07（22 文件 / 73 class，major 61）+ 跑 9 个入口 | ✅ 全 exit=0，行数 49/76/50/61/41/170/142/81 与 12-07 逐个一致 |
| w07 封板自检 `day5/BoardCheck` | ✅ 60/60，`exit=0`，146 行 |
| w08 Day 1 回归（`AsyncShapes` / `DefaultExecutor`） | ✅ exit=0，47/38 行，与 12-07 快照只差时间戳 |
| `01-notes` 未勾项 | W08 中间三格 = 今天的任务；最后一格「接入自己的项目」留给收尾 |
| `02-code` 空目录 | 只剩 `w09-` 起的 `.gitkeep`（未解锁，不动） |
| **跨工程遗留**：`w02-generics-stream` 编译报「找不到文件」 | 🐛 **真断了**：`ErasureProof.java` 实际躺在 `w01-collections/src/main/java/com/newt/java48/w02/day1/` 里，w02 的 `sources.txt` 引的是自己目录 → `javac` 直接报 `找不到文件`。已 `git mv` 回 w02，删掉 w01 里的空目录；w02 重编后 16 个入口全 exit=0 |

最后一行是今天开工才抓到的：**`02-code` 的「空目录扫描」只能看有没有开工，看不出「源文件放错工程」。**
以后回归要顺带跑一遍相邻工程的编译，比逐个 `ls` 有效。

## 二、今天做的四件事

| # | 做什么 | 产出 |
| -: | :--- | :--- |
| 1 | 开真库（H2 `asyncdb`）量「异步里的四种读数」：线程 / `active` / 事务名 / 绑定连接 | `day2/AsyncTx`（A 段） |
| 2 | 三种接法对照：事务中间发 / `afterCommit` 发 / 异步自带 `@Transactional` | 同上（B、C 段 + 汇总表） |
| 3 | `void` 的异常三个去向：handler / `Future.get()` / 子线程回滚 | `day2/AsyncErrors` |
| 4 | 快照 + 笔记 + 题库 +2 + `today.md` / `MILESTONES.md` / README | 六份文件 |

快照：`day2-result.txt`（108 行，2 入口全 `exit=0`，连跑两遍结果一致）
工程：`day2/` 9 个 java（合计 13 个 java / 22 个 class，major 61）

## 三、今天挖到的三个点

1. **事务确实没跟过去，但「没跟过去」有两个不同的后果。**
   子线程 `active=false`、绑定连接 `null`，于是：① 它看不见外层未提交的 101（拿的是另一条连接）；
   ② 它写的 201 是「自己开连接 + 自动提交」，外层回滚带不走。
   实测账本 `[1, 2, 201]` —— 这就是线上「回滚了但多一条」的真身。

2. **同一个方法上两个注解时，异步在外层、事务在内层，事务是真的。**
   `AsyncAnnotationBeanPostProcessor` 构造器 `setBeforeExistingAdvisors(true)`（`:91-93`），
   异步 advisor 插到链第 0 位（`AbstractAdvisingBeanPostProcessor:76-77`）。
   实测 C 段 `begin#1 [async-1]` / `commit#1 [async-1]` —— 事务开在子线程里。
   这句结论只能靠 `begin` 的线程名判定，靠背一定会背反。

3. **`void` 的异常只有一个去向：一条日志。**
   catch 在 `AsyncExecutionInterceptor:123-125`，交给 `SimpleAsyncUncaughtExceptionHandler` 打 ERROR；
   数据也不会回滚（除非方法自己带事务）。返回 `Future` 才会随 `get()` 抛出来 ——
   但**不 get 就永远没人知道**。

## 四、今天踩的坑（三个）

- **`afterCommit` 里 `isActualTransactionActive()` 是 `true`。** 资源清理排在回调之后。
  单看这个布尔值会以为事务还开着，得配合「已经能读到 102」一起看。
  这是本月第三次「读数对、含义错」，处理办法都一样：再加一个只能有一种解释的读数。
- **`conn@1a2b3c` 这种打印不能进快照。** identityHashCode 每次跑都变。
  加了 `ConnTag` 统一发 `conn#1/conn#2`，才敢在笔记里写「换没换连接」。
- **用 `CountDownLatch` 等 `void` 异步方法，等到的不是「跑完」。** `countDown` 在 `finally` 里，
  异常还没交给 handler 就先放了行 —— 库里那行已经在，ERROR 日志却晚了几十毫秒。
  它只是发令枪，不是完成信号；`void` 方法本来就没有完成信号。

## 五、环境备忘

- 跑今天：`./run.sh AsyncTx` / `./run.sh AsyncErrors`（短名按 class 位置在 day1..day5 里找）
- `lib/` 仍是 11 个 jar，本周**没有新增依赖**
- 今天新开了库 `jdbc:h2:mem:asyncdb;DB_CLOSE_DELAY=-1`，和 W07 的 `txdb` 分开，互不污染
- 源码对照用的 `spring-aop` / `spring-context` sources jar 在 `/tmp/ssrc`（临时目录，重下即可）
- 快照生成必须带 `-Dsun.stdout.encoding=UTF-8`，否则中文和 JUL 日志混成 GBK 乱码

---

# 下一个时间盒（60 分钟）

**W08 Day 3：收尾 —— 把口述结论变成 20 条断言**

> 前两周的封板都是同一套做法：把「我记得是这样」改写成「跑一遍，不成立就 exit=1」。
> 异步这块尤其需要，因为它的四个读数很容易串味。

| 时间 | 做什么 | 产出 |
| -: | :--- | :--- |
| 10 分钟 | 复述 Day 1 + Day 2 的七条结论，逐条问「能不能写成断言」 | 口头过 |
| 20 分钟 | 补 `ThreadLocal` / `RequestContextHolder` 的量化：子线程读到什么、`TaskDecorator` 能不能救 | `day3/ContextProbe` |
| 25 分钟 | 断言版封板：形态（4）/ 默认执行器（4）/ 事务边界（6）/ 异常去向（3）/ 上下文（3） | `day3/AsyncBoard`（FAIL 即 exit=1） |
| 5 分钟 | 题库 +2、笔记标 🟩、`MILESTONES` 封板、`PROGRESS` 改 8/48 | 五份文件 |

> ⚠️ 断言里不许写会抖的值：`SimpleAsyncTaskExecutor-2` 的序号、`conn#N`、毫秒数、CGLIB 哈希。
> 能断言的只有「相等 / 不相等 / 是否包含 / 线程名前缀」这类稳定事实。
