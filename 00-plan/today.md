---
title: 今天做什么
date: 2026-12-02
weekday: 周三
milestone: M2 · Spring 内核
task: W07 Day 2 — 事务隔离（两个事务互相能看见多少）
status: 已完成
---

# 今天 · 2026-12-02（周三）· 已完成

> 昨天把「滚不滚」证完了，今天问另一半：**两个事务同时跑，彼此看得见对方多少东西。**
> 答案不是「级别越高越安全」，而是「你愿意为一致性付多少重试成本」。

## 一、先查的遗留

| 检查项 | 结果 |
| :--- | :--- |
| 清空 `out/` 全量重编 w07（10 文件 / 15 class）+ 跑 day1 三个入口 | ✅ 全 exit=0，行数 49/76/50，与 12-01 的快照一致，无回归 |
| `01-notes` 里的未勾项 | 只剩 W07「事务隔离」一格（= 今天的任务）；其余是未解锁里程碑 |
| `02-code` 空目录 | `w07/` 下没有空目录；`w08-` 起只有 `.gitkeep`（未解锁，按口径不动） |
| 上一个时间盒留的待办 | Day 1 的五个待办已在昨天结清；今天新增两个（见下） |
| 与上一个时间盒的关系 | 12-01 → 12-02 隔一天，直接续做，不涉及补课 |

**结论：无遗留需补**（没有半截代码），今天的任务是唯一未勾的那一格。

## 二、今天做的六件事

| # | 做什么 | 产出 |
| -: | :--- | :--- |
| 1 | 脏读：`READ_UNCOMMITTED` 与 `READ_COMMITTED` 各造一次 | `day2/IsolationLevels` A |
| 2 | 不可重复读：同一事务读两次，中间让另一条连接改一行 | 同上 B |
| 3 | 幻读：同一范围读两次，中间让另一条连接插一行 | 同上 C |
| 4 | 丢失更新 + 写偏斜：高一级别换来的到底是什么 | 同上 D / E |
| 5 | 四级别 × 五现象矩阵（20 格全由探针跑出来） | 同上 F |
| 6 | `isolation` 写在注解 / 模板 / 连接上的区别 | `day2/IsolationWiring` A~E |
| 7 | 脚手架：按级别开连接、中文对齐、每段前重置 | `day2/support/Iso` |

快照：`day2-result.txt`（111 行，2 个入口全 exit=0）
源码：`day2-spring-source.txt`（8 段，行号取自 sources jar 原文）

## 三、今天挖到的五个点

1. **H2 不会把 `READ_UNCOMMITTED` 降级。**
   设成 1 读回来还是 1，所以脏读真造得出来：c2 读到 c1 未提交的 999，c1 回滚后自己变回 1000。
   很多库会把它降级成 RC，那种情况下「造不出脏读」不是代码错，是库不支持 —— **先验一句再写实验**。

2. **H2 的 `REPEATABLE_READ` 连幻读一起挡。**
   RC 下 `1000 → 555`、`2 行 → 3 行`；RR 下 `1000 → 1000`、`2 行 → 2 行`。
   教科书里「RR 挡不住幻读」讲的是 MySQL 用行锁那一套；H2 走快照，整份数据被钉住。
   **同一个级别名字，实现机制可以完全不同。**

3. **级别调高的代价不在读，在写。**
   RC 下 c1 用旧值 1100 覆盖了 c2 刚提交的 555（丢失更新）；RR / SER 下同样的写抛 `40001`，
   事务当场被回滚，库里留 555。**所以真正的成本是「这条写必须能重试」**，
   业务代码没重试，调高级别只是把「偶发数据错」换成「偶发 500」。

4. **`SERIALIZABLE` 也挡不住写偏斜。**
   两行各 100，两个事务各自读到总额 200、各扣 150，最终总额 `-100`，四个级别全过。
   它们写的是不同的行，写写冲突检测不到。要挡只能 `SELECT ... FOR UPDATE` 或应用层加锁。

5. **`isolation` 的生效链是「注解 → TransactionDefinition → doBegin → 连接」，只有一步会断。**
   模板写 RR：事务内连接 4、事务后还原 2；注解写 SER：连接 8、线程变量 8。
   但**内层再写就是摆设**：参与型事务不进 `doBegin`（`AbstractPlatformTransactionManager:493` 的 `false`），
   级别由最外层决定；打开 `validateExistingTransaction` 才会抛异常，错误信息里还带个 `(unknown)`
   —— 那是线程变量为 `null` 时的分支（`:532-534`）。

## 四、今天踩的坑（六个）

- **在 `DriverManagerDataSource` 上看不到「还原」**：事务一结束连接已关，读级别抛 `The object is already closed`（90007）。
  要看同一条连接被改了又改回来，必须 `SingleConnectionDataSource(raw, true)`。
- **`AnnotationConfigApplicationContext(TxCfg.class, ...)` 之后又 `refresh()`** → 只能刷一次，直接 `IllegalStateException`。
  改成无参构造 + `register` + `refresh`。
- **快照里出现 `$$EnhancerBySpringCGLIB$$dc7de0f0`**：每次运行都变，不能当证据 → 改打印 `AopUtils.isCglibProxy` 的布尔值。
- **矩阵歪了**：`%-14s` 按字符数补空格，中文占两格。这次直接把 `pad()` 写进 `Iso`，按显示宽度补。
- **写偏斜第一版「没坏」**：用了两行各 1000，各扣 150 之后总额 1700，离 0 太远，四个级别全打「被挡住」。
  改成各 100（刚好越界）才复现 —— **造异常场景，初始值必须贴着边界**。
- **`40001` 的文案是 `Deadlock detected`，但不是死锁**：H2 把并发写冲突归进这一族错误码，以错误码为准。

## 五、环境备忘

- 跑今天：`./run.sh IsolationLevels` / `./run.sh IsolationWiring`（短名已能解析 day1..day5）
- `lib/` 仍是 11 个 jar，今天没加依赖；另外下了两个 sources jar 到临时目录，只用来对行号
  （`spring-tx-5.3.39-sources.jar` 348,633 B / `spring-jdbc-5.3.39-sources.jar` 431,850 B）
- 工程现在 13 个 java / 23 个 class，major 61
- 快照生成要带 `-Dsun.stdout.encoding=UTF-8`，否则中文写成 GBK 混进 UTF-8 文件

---

# 下一个时间盒（60 分钟）

**W07 Day 3：嵌套事务 —— savepoint 到底省了什么**

> Day 1 只比了 `REQUIRED` 和 `REQUIRES_NEW`。第三个常用值是 `NESTED`：
> 它既不像 `REQUIRED` 那样「一起死」，也不像 `REQUIRES_NEW` 那样「换连接」，
> 它是在**同一条连接上打一个保存点**。今天把这个「第三种形态」量出来。

| 时间 | 做什么 | 产出 |
| -: | :--- | :--- |
| 10 分钟 | 复述 Day 2：级别管「看得见多少」/ 高一级别换代价 / 内层写级别是摆设 | 口头过 |
| 15 分钟 | `NESTED` 初体验：`begin` 几次、`conn` 是不是同一条、savepoint 建了几个 | `day3/NestedTx` |
| 15 分钟 | 三组对照：内层滚外层继续 / 外层滚内层白干 / 内层 `REQUIRES_NEW` 同场景 | 同上 |
| 10 分钟 | `MANDATORY` / `NEVER` / `NOT_SUPPORTED` 的报错原文各一条 | 同上 |
| 5 分钟 | 快照 + 笔记 + `today.md` 覆盖 | 三份文件 |

> ⚠️ 开工先验一件事：`DataSourceTransactionManager` 的 `nestedTransactionAllowed` 默认是 **false**，
> 直接写 `NESTED` 大概率得到 `NestedTransactionNotSupportedException`。
> 这个「默认不让用」本身就是一条值得记的结论 —— 先跑出报错原文，再决定要不要打开。
> 另外 `NESTED` 只对 `DataSourceTransactionManager` 这类支持保存点的管理器有效，JTA 那边是另一种实现。
