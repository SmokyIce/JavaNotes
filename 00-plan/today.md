---
title: 今天做什么
date: 2026-12-01
weekday: 周二
milestone: M2 · Spring 内核
task: W07 Day 1 — 事务（@Transactional 怎么开）
status: 已完成
---

# 今天 · 2026-12-01（周二）· 已完成

> W06 把「拦截器进没进」证完了，今天换真的 `TransactionInterceptor`，问下一个问题：
> **进去了之后，滚不滚。**
> 答案不是一个开关，是两条：`rollbackOn(ex)` 认不认这个异常；内层有没有资格自己回滚。

## 一、先查的遗留

| 检查项 | 结果 |
| :--- | :--- |
| 清空 `out/` 全量重编 w06（30 文件 / 108 class）+ 跑 11 个入口 | ✅ 全 exit=0，行数 58/72/47/62/24/63/59/52/68/35/52 与 11-30 逐个一致，无回归 |
| `day4/BoardCheck` | ✅ 99 行、43/43、exit=0（封板自检仍绿） |
| `01-notes` 里的未勾项 | W07 六格全空（= 今天的任务）；W08 起未解锁 |
| `02-code` 空目录 | `w07-spring-transaction/` 只有 `.gitkeep` → 今天从零建工程（已删 .gitkeep） |
| 上一个时间盒留的四个待办 | ① 补 `spring-tx`/`spring-jdbc` + 内存库 ✅；② 最小可跑 ✅；③ 三形态复核 ✅；④ 传播 ✅ |
| 与上一个时间盒的关系 | 11-30 → 12-01 隔一天，直接续做，不涉及补课 |

**结论：无遗留需补**（w06 无中断代码），四项待办全部兑现。

## 二、今天做的五件事

| # | 做什么 | 产出 |
| -: | :--- | :--- |
| 1 | 补依赖：`spring-tx` / `spring-jdbc` / H2，先确认拿得到 `DataSource` 跑得通 `insert` | `lib/` 从 8 个变 11 个 |
| 2 | 事务最小闭环：裸 JDBC 三段 + `TransactionTemplate` 三段 | `day1/TxBasics.java` |
| 3 | 8 个形态复核（真拦截器）：三种失效 / 两种异常 / CGLIB 空壳 / 两组对照 | `day1/TxShapeRecheck.java` |
| 4 | 传播：`REQUIRED` vs `REQUIRES_NEW` + 挂起与提交顺序 | `day1/Propagation.java` |
| 5 | 脚手架：H2 + 旁观者读法 + 事务管理器电表 + 毫秒时间线 | `day1/support/{Db,CountingTxManager,Trace}` |

快照：`day1-result.txt`（185 行，3 个入口全 exit=0，**8/8 形态符合预期**）
源码：`day1-spring-source.txt`（11 段，行号与输出逐一对撞）

## 三、今天挖到的四个点

1. **「不滚」是主动提交，不是忽略。**
   `TransactionAspectSupport:684-689` 的 `else` 分支直接 `commit()`，注释原文
   「We don't roll back on this exception.」。所以受检异常下 `begin=1` 且 `commit=1`，
   `isActualTransactionActive()` 还是 `true` —— 一切看起来都正常，数据却留在库里。

2. **同一个 `IOException`，`TransactionTemplate` 滚、`@Transactional` 不滚。**
   模板有两个 catch（`:142` RuntimeException|Error、`:147` Throwable），后者连受检异常都接；
   注解只有 `rollbackOn` 一行白名单。**默认值和显式配置，方向相反。**

3. **传播的本质是「换不换连接」。**
   `REQUIRED`：`begin=1`、两层同一个 `conn`、内层看得到外层未提交行（3 行）。
   `REQUIRES_NEW`：`begin=2 suspend=1 resume=1`、`conn` 不同、内层只看到 2 行，
   外层回滚后库里剩 `[1, 2, 22]`。

4. **`final` 方法在 CGLIB 代理下跑在「空壳」上。**
   代理是 Objenesis 造的，构造器没跑、字段没拷。所以 `final` 方法里读 `this.ds` 是 `null`
   —— 不只是「没有事务」，是**当场 `IllegalArgumentException: No DataSource specified`**。
   这一条是崩了两次才发现的（第一版崩在 `this.seq`）。

## 四、今天踩的坑（六个）

- **`getTransaction` / `commit` / `rollback` 都是 final**，装电表只能覆写 protected 的 `do*` 方法。
- **快照中文乱码**：`-Dfile.encoding=UTF-8` 管不到 `System.out` 重定向，要加 `-Dsun.stdout.encoding=UTF-8`。
- **class file version 67.0**：全量重编那步没 `export PATH`，落到默认 JDK 23；`run.sh` 里的
  `export` 只对它自己那个进程有效。（11-30 刚踩过，今天原样复发一次 —— 已改成「编译和运行分开也要各自固定」）
- **日志 id 与真实 id 对不上**：`InnerService` 用自增却把日志写死成 `id=22`，实际 `201`。
- **`Db.count()` 必须新开连接**，否则读到的是自己事务里那条，「别人看不见」永远通过。
- **矩阵中文对不齐**：`%-34s` 按字符数补空格，中文占两格，要按显示宽度自己补。

## 五、环境备忘

- 跑今天：`./run.sh TxBasics` / `./run.sh TxShapeRecheck` / `./run.sh Propagation`
- `lib/` 11 个 jar：W06 的 8 个 + `spring-tx` / `spring-jdbc` / `h2-2.2.224`
- **H2 用 `jdbc:h2:mem:txdb;DB_CLOSE_DELAY=-1`**，`DriverManagerDataSource` 每次 `getConnection()` 新开一条 ——
  这是「旁观者视角」能成立的前提
- 加文件后先刷新 `sources.txt`（今天是 10 个文件 / 15 个 class，major 61）

---

# 下一个时间盒（60 分钟）

**W07 Day 2：事务隔离 —— 四级别 × 三种异常读**

> Day 1 把「滚不滚」证完了。明天问的是另一半：**两个事务同时跑的时候，彼此看得见多少。**
> 这是 `事务隔离` 那一格唯一没勾的知识点，也是唯一必须在库里造出来的东西 —— 光看定义记不住。

| 时间 | 做什么 | 产出 |
| -: | :--- | :--- |
| 10 分钟 | 复述 Day 1：`begin` 次数判传播 / `rollbackOn` 判滚不滚 / 空壳 final | 口头过 |
| 15 分钟 | 两条连接造脏读：`READ_UNCOMMITTED` 读未提交 vs `READ_COMMITTED` 读不到 | `day2/IsolationLevels` |
| 15 分钟 | 不可重复读 + 幻读：同一条 SQL 在事务内读两次，中间让另一个事务改 / 插 | 同上，两组对照 |
| 10 分钟 | 四个级别各跑一遍，出矩阵：脏读 / 不可重复读 / 幻读 各挡不挡 | `day2-result.txt` |
| 5 分钟 | 快照 + 笔记 + `today.md` 覆盖 | 三份文件 |

> ⚠️ H2 的默认隔离级别是 `READ_COMMITTED`，且 `SERIALIZABLE` 的实现和 MySQL 不同 ——
> 结论要写「H2 上实测」，别直接等同于 MySQL。真想对 MySQL 的 `REPEATABLE_READ` 下结论，
> 得等 W11 或者本地起一个 MySQL 容器。
> 另外：造脏读需要 `SET SESSION CHARACTERISTICS AS TRANSACTION ISOLATION LEVEL ...` 这种**连接级**设置，
> 不是 `@Transactional` 的属性 —— 顺便验一下 `@Transactional(isolation = ...)` 到底能不能落到连接上。
