---
title: 今天做什么
date: 2026-11-30
weekday: 周一
milestone: M2 · Spring 内核
task: W06 Day 4 — 收尾封板（四天结论写成断言）
status: 已完成
---

# 今天 · 2026-11-30（周一）· 已完成

> 前三天每个论点都是一段独立 Demo，靠眼睛看输出。今天反过来：
> **先写期望值，再让程序告诉我哪条对不上。**
> 封板的真正意义不是「讲得出」，而是「换个 JDK / 换个 Spring 小版本时，有东西会告诉你哪个数字过期了」。

## 一、先查的遗留

| 检查项 | 结果 |
| :--- | :--- |
| 清空 `out/` 全量重编 w06（22 文件 / 78 class）+ 跑 11 个入口 | ✅ 全 exit=0，行数 72/58/47/62/24/63/59/52/68/35/52 与上一个时间盒逐个一致，无回归 |
| `01-notes` 里的未勾项 | W06 四个知识点 **全勾**；W07 起是未解锁里程碑 |
| `02-code` 空目录 | 无（`w07-` 起只有 `.gitkeep`，未解锁，不动） |
| 上一个时间盒留的四个待办 | ① 43 条断言全绿 ✅；② 事务三形态各配一份 AOP 实测 ✅；③ 笔记封板 ✅；④ `today.md` / `MILESTONES.md` 同步 ✅ |
| 与上一个时间盒的关系 | 同日第二个时间盒（上午 Day 3 手写 mini AOP），直接续做 Day 4，不涉及补课 |

**结论：无遗留需补**，四项待办全部清掉。

## 二、今天做的三件事

| # | 做什么 | 产出 |
| -: | :--- | :--- |
| 1 | 四天结论写成断言：代理身份 / 切点矩阵 / 通知能力 / 顺序 / CGLIB / mini AOP / 交接 | `day4/BoardCheck.java`（七段 **43 条**，FAIL 即 `exit=1`） |
| 2 | `@Transactional` 失效三形态，各配一份「拦截器进没进」的对照 | `day4/TxShape.java` + `day4/tx/` |
| 3 | 靶子与探针：五种通知能力各一个方法、构造器计数、无接口类 | `day4/probe/{Ledger,LedgerImpl,Built}` |

快照：`day4-result.txt`（137 行，2 个入口全 exit=0；**43/43 条通过**）。

## 三、今天挖到的四个点

1. **0 次不算证据，0 次 + 对照 1 次才算。**
   `final` 方法被拦 0 次、`run()` 1 次；事务三形态各 0 次、`pay()` 各 1 次。
   否则分不清「切点没命中」和「代理压根没生效」—— 后者是第四种故障，长得一模一样。

2. **断言会替你抓「知道但没真懂」。**
   写顺序那组时配置里明明写着 `@Bean public LedgerImpl ledger()`，第一行就抛
   `NoSuchBeanDefinitionException` —— Bean 一旦被 JDK 代理，对外的类型就只剩接口列表。
   这条 W05 见过一次，那次靠读输出；这次是断言替我发现的。

3. **`@Order` 不要求写在类上。**
   `Recorder implements Ordered` 的四个实例，注册 `beta(2) → alpha(1)`，进入仍是 `[alpha, beta]`；
   两个都不写（`LOWEST_PRECEDENCE`）先注册 `zeta`，进入 `[zeta, aaa]`。
   一组证伪「按注册顺序」，一组证伪「按名字排」。

4. **断言不许含会抖的值。**
   `$Proxy22`、`$$<hash>`、时间戳、线程数都只能出现在「实测值」里，不能进期望值。
   能钉的只有「类型关系」和「计数」。

## 四、今天踩的坑（两个）

- **`getBean(实现类.class)` 被代理打回。** 修法不是改断言，是把那两个容器的 `proxyTargetClass`
  打开 —— 这样断言保住了「按实现类取」，还顺手反证了 Boot 改默认值的原因。
- **`TxShape` 编译报 `cannot find symbol: variable TxShape`。** 文件放在 `day4/`，第一行却写着
  `package …day4.tx`。手动编译没有 Maven 的目录约定检查，包声明和文件位置可以完全脱节，
  而报错点落在调用方（`BoardCheck`）身上，不在出错的文件上。

## 五、环境备忘

- 跑今天：`./run.sh BoardCheck` / `./run.sh TxShape`（短名按 class 存在位置解析，day1~day5 都认）。
- **无新增 jar**。事务这一层只用 `ProxyFactory` + 一个只 `count++` 的 `MethodInterceptor` 替身，
  真 `spring-tx` 留给 W07。
- 加文件后先刷新 `sources.txt`（今天是 30 个文件 / 108 个 class）。
- 跑之前先 `export PATH="/c/Program Files/Java/jdk-17/bin:$PATH"`。

---

# 下一个时间盒（60 分钟）

**W07 Day 1：事务 —— `@Transactional` 到底怎么开**

> W06 把「拦截器进没进」这一层证完了（三种形态全 0 次，各配 1 次对照）。
> W07 换真的 `TransactionInterceptor`，问的是**另一个问题：进去了之后回不回滚**。

| 时间 | 做什么 | 产出 |
| -: | :--- | :--- |
| 10 分钟 | 补依赖：`spring-tx` / `spring-jdbc` + 一个内存库（H2 或 Derby）—— 本机无 Maven，curl 下 | `lib/` 多 3~4 个 jar |
| 15 分钟 | 最小可跑：`DataSourceTransactionManager` + `TransactionTemplate`，手动 begin / commit / rollback 各一次 | `day1/TxBasics` |
| 20 分钟 | 复核三形态：`this` 调用 / 方法不在接口里 / `final` 方法，配 `rollbackFor` 对照 | `day1/TxShapeRecheck` |
| 10 分钟 | `REQUIRED` vs `REQUIRES_NEW` 的挂起与提交顺序（打时间戳） | `day1/Propagation` |
| 5 分钟 | 快照 + 笔记 + `today.md` 覆盖 | 三份文件 |

> 开工先确认：**能不能真的拿到 `DataSource`、跑出一条 `insert`**。
> 拿不到库就只做「拦截器进没进」这一层，别硬写「回滚」的结论 —— 那种结论没有证据。
> 这也是 W06 封板时留下的那句话：**先确认拦截器进了，再谈事务语义**；顺序反了会白花两小时。
