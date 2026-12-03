---
title: 今天做什么
date: 2026-12-03
weekday: 周四
milestone: M2 · Spring 内核
task: W07 Day 3 — 嵌套事务（savepoint）
status: 已完成
---

# 今天 · 2026-12-03（周四）· 已完成

> Day 1 比了「一起死」和「换连接」，今天补第三种：**同一条连接、同一个事务，只在里面打个断点。**
> 它不新开事务，所以事务管理器那层几乎看不到它 —— 想看它，只能往 JDBC 那层装表。

## 一、先查的遗留

| 检查项 | 结果 |
| :--- | :--- |
| 清空 `out/` 全量重编 w07（13 文件 / 23 class，major 61）+ 跑 day1/day2 五个入口 | ✅ 全 exit=0，行数 49/76/50/61/41，与 12-02 快照一致，无回归 |
| `01-notes` 里的未勾项 | 只剩 `NESTED / savepoint`（= 今天的任务）；W08 起都是未解锁里程碑 |
| `02-code` 空目录 | 没有；`w08-` 起只有 `.gitkeep`（未解锁，按口径不动） |
| 上一个时间盒留的待办 | Day 2 的待办已结清；今天新增三条（见四、五节） |
| 与上一个时间盒的关系 | 12-02 → 12-03 隔一天，直接续做，不涉及补课 |

**结论：无遗留需补**（没有半截代码），今天要补的是 `today.md` 里那个 ⚠️ 假设 —— 它被实测推翻了。

## 二、今天做的六件事

| # | 做什么 | 产出 |
| -: | :--- | :--- |
| 1 | 先验前置：`nestedTransactionAllowed` 默认到底开不开 | `day3/NestedTx` S0 |
| 2 | `NESTED` 初体验：`begin` 几次、连接换没换、保存点几个 | 同上 S1（JDBC 电表看到 `SAVEPOINT_1`） |
| 3 | 三组对照：内层滚外层继续 / 外层滚内层白干 / 换 `REQUIRES_NEW` | 同上 S2~S4 |
| 4 | `MANDATORY` / `NEVER` / `NOT_SUPPORTED` 的真实表现 | 同上 S6a~S6c |
| 5 | 关掉开关，收 `NestedTransactionNotSupportedException` 原文 | 同上 S7 |
| 6 | 第二块电表：包一层 `DataSource`，数 `setSavepoint` / `release` / `rollback(sp)` | `day3/support/SavepointMeter` |

快照：`day3-result.txt`（177 行，1 个入口 exit=0，8 个 case + 汇总表）
源码：`day3-spring-source.txt`（8 段，行号取自 sources jar 原文）

## 三、今天挖到的五个点

1. **`NESTED` 在事务管理器那层「什么都没干」。**
   `begin` 还是 1 次、`commit` 还是 1 次、`rollback` 是 0 次。内层失败只体现为 JDBC 层的
   `rollback(sp)` 一次。**光看管理器电表，`NESTED` 和「没调过内层」长得一样** —— 这就是为什么要装第二块表。

2. **内层的「提交」是 `releaseSavepoint`，「回滚」是 `rollback(savepoint)`。**
   `processCommit:732` 和 `processRollback:826` 两个 `if (status.hasSavepoint())` 分支，
   一个都不调 `doCommit` / `doRollback`。真正的提交只有外层那一次。

3. **外层能继续提交，是因为内层失败「没挂 rollback-only 标记」。**
   `processRollback` 命中保存点分支后直接 `return`，走不到 `:845` 的 `doSetRollbackOnly`。
   换成 `REQUIRED` 就会挂上，外层 catch 住了提交时照样 `UnexpectedRollbackException`。

4. **保存点是断点，不是保护罩。**
   内层成功时它当场被 `release`，外层一炸 `rollback()` 一路到底（S2 库里只剩 `[1, 2]`）。
   `NESTED` 只在「内层失败、外层 catch 住继续走」这一个形态里有价值。

5. **`nestedTransactionAllowed` 默认是开的 —— 计划里的假设错了。**
   抽象基类 `:120` 是 `false`，但 `DataSourceTransactionManager:136` 构造器里改成了 `true`。
   查默认值要看手上这个类；要报错原文得手动关掉（S7）。

## 四、今天踩的坑（四个）

- **两套时钟混在一张时间线上会造假顺序**：第一版让 `SavepointMeter` 用自己的 `t0`，
  快照里出现「`outer catch` 打在 `releaseSavepoint` 之前」的怪事。两个计时起点差几十微秒就能颠倒是非，
  改成两边都写 `Trace` 的同一条线之后才和源码对上。
- **汇总表八行全歪**：标签里带中文，`%-30s` 按字符数补空格，一个汉字占两格。
  表格里改回 ASCII 标签，中文放正文。
- **`autocommit` 下没有 `commit()` 调用，数据照样落地**：S6c 的 `commit` 计数是 0，库里却有 46。
  「有没有 `commit()`」和「数据有没有写进去」是两个问题。
- **`begin` / `commit` 的次数不能当「有没有事务」的唯一证据**：`NESTED` 全程只 `begin` 一次，
  但它确实打了保存点。判据要分两层：管理器的物理动作 + 连接上的 JDBC 动作。

## 五、环境备忘

- 跑今天：`./run.sh NestedTx`（短名已能解析 day1..day5）
- `lib/` 仍是 11 个 jar，今天没加依赖；另外下了 `spring-tx` / `spring-jdbc` 的 sources jar 到临时目录对行号
  （348,633 B / 431,850 B，均 http=200）
- 工程现在 17 个 java / 29 个 class，major 61
- 快照生成要带 `-Dsun.stdout.encoding=UTF-8`，否则中文写成 GBK 混进 UTF-8 文件

---

# 下一个时间盒（60 分钟）

**W07 Day 4：`@Transactional` 写在哪一层才算数**

> Day 1 把「代理进没进」证完了，但注解本身去哪儿找，一直没说清。
> 同一个注解写在类上、写在接口方法上、写在父类方法上，优先级是什么？
> 子类重写之后父类那个还会不会生效？

| 时间 | 做什么 | 产出 |
| -: | :--- | :--- |
| 10 分钟 | 复述 Day 3：`NESTED` 的三个动作（打点 / 释放 / 回到断点）+ 它为什么不挂 rollback-only | 口头过 |
| 15 分钟 | 类上写、方法上写、两个都写：读出来的属性谁赢 | `day4/AttributeLookup` |
| 15 分钟 | 接口方法上的注解 + JDK 代理 / CGLIB 代理两种情况 | 同上 |
| 10 分钟 | 父类方法上的注解 + 子类重写（有没有注解、有没有调 `super`） | 同上 |
| 5 分钟 | 快照 + 笔记 + `today.md` 覆盖 | 三份文件 |

> ⚠️ 开工先做一件事：把 `AnnotationTransactionAttributeSource` 的
> `computeTransactionAttribute` 读一遍，它有三段（方法 → 目标类 → 接口/父类），
> 顺序和「`allowPublicMethodsOnly`」这个开关都会影响结果。
> 别凭印象写实验 —— 今天就是被一个「默认值」的假设绊了一下，第二次不能同一个坑。
