---
title: 今天做什么
date: 2026-11-30
weekday: 周一
milestone: M2 · Spring 内核
task: W06 Day 3 — 手写 mini AOP（不用 @Aspect）
status: 已完成
---

# 今天 · 2026-11-30（周一）· 已完成

> 前两天所有魔法都在 `@EnableAspectJAutoProxy` 后面。今天把注解拿掉，
> 只用 `ProxyFactory` / `MethodInterceptor` / `Advisor` 三样，看同一个「增强」还能不能织进去 ——
> 织得进去，说明 `@Aspect` 只是语法糖；织不进去的地方，才是它真正替我们做的事。

## 一、先查的遗留

| 检查项 | 结果 |
| :--- | :--- |
| 清空 `out/` 全量重编 w06（18 文件 / 56 class）+ 跑 8 个入口 | ✅ 全 exit=0，行数 58/72/47/62/24/63/59/52 与 11-27 逐个一致，无回归 |
| `01-notes` 里的未勾项 | W06 四个知识点 **全勾**，没有未勾项；W07 起是未解锁里程碑 |
| `02-code` 空目录 | 只剩 `w07-` 起的 `.gitkeep`（未解锁），不动 |
| 上一个时间盒留的四个待办 | ① `ProxyFactory` 手工织 ✅；② 手写 `PointcutAdvisor` ✅；③ `setProxyTargetClass` vs 注解 ✅；④ 快照 + 笔记 ✅ |
| 与上一个时间盒的关系 | 11-27 → 11-30 隔一个周末（三天），按口径不补课，直接续做 Day 3 |

**结论：无遗留需补**，四项待办全部清掉。

## 二、今天做的三件事

| # | 做什么 | 产出 |
| -: | :--- | :--- |
| 1 | 裸 `ProxyFactory`：`addAdvice` / `addAdvisor` / 两条 advice 的顺序 / JDK 还是 CGLIB | `day3/MiniAop.java`（S1~S5） |
| 2 | 手写 `PointcutAdvisor` + `MethodMatcher`，不用 `execution` 表达式 | `day3/OwnAdvisor.java`（S1~S5） |
| 3 | 手工织 vs `@Aspect` 织：同一段代码、两个作用域 | `day3/FactoryVsAspect.java`（S1~S5）+ `Watch.java` |

快照与取证：`day3-result.txt`（171 行，3 个入口全 exit=0）+ `day3-spring-source.txt`（9 段源码，行号与输出对撞）。

## 三、今天挖到的五个点

1. **容器不是「造代理」的必要条件。**
   目标对象在 `main` 里 `new`，没 `refresh`、没后处理器，`place()` 调一次切面照样进 **1** 次。
   容器只多做三件事：扫包、排序、决定谁该被包。

2. **`@Aspect` 的产物就是一个 `ProxyFactory`。**
   `AbstractAutoProxyCreator.createProxy:443` 就是 `new ProxyFactory()` +
   `copyFrom` + `setTargetSource` + `addAdvisors` —— 和我们手写的四行同构。**没有第 4 种套法。**

3. **`@Order` 不是 AOP 链排的，是容器排的。**
   裸 `ProxyFactory` 里先加 `order=2`、再加 `order=1`，打印顺序仍是「先加的在外层」，`setOrder()` 白写。
   排序在 `AbstractAdvisorAutoProxyCreator:154 sortAdvisors`，发生在**建代理之前**。

4. **`isRuntime()` 决定切点能不能缓存。**
   1000 次调用：静态版静态匹配算 **1** 次、三参匹配 **0** 次；动态版三参匹配算 **1000** 次。
   1 vs 1000 就是「能写 `execution` 就别写 `args`」的量化版。

5. **代理不做注入。**
   手工 `new` 再包一层代理，`@Autowired` 字段还是 `null`；容器里的同一个类是 `repo=jdbc`。
   代理只加拦截，注入是 `populateBean` 的活 —— 这才是「单测 mock 了仓储、跑起来还 NPE」的来历。

## 四、今天踩的坑（三个，两个是「想当然」）

- **`Advice` 不在 `org.springframework.aop`。** 写 `import org.springframework.aop.Advice;`
  直接 3 个 `cannot find symbol` —— 它在 `org.aopalliance.aop.Advice`。
  这套「切面 / 通知 / 连接点」的接口最早是 AOP Alliance 定的，Spring 是实现方。
- **「`Object` 三个方法都不进切面」是想当然。**
  实测 `toString` 进了 **+1**，只有 `equals` / `hashCode` 是 +0
  （`JdkDynamicAopProxy:194·198` 提前 `return`）。差一点又把「三个」写进笔记。
- **`ProxyFactory(target)` 会自动把目标的接口塞进去。** 想让「有接口的类」走 CGLIB，
  光不写接口没用 —— 构造器里就有 `setInterfaces(getAllInterfaces(target))`（`:49`）。

## 五、环境备忘

- 跑今天：`./run.sh MiniAop` / `OwnAdvisor` / `FactoryVsAspect`（短名会自动在 day1~day5 里找）。
- **无新增 jar**。`ProxyFactory` / `NameMatchMethodPointcut` / `DefaultPointcutAdvisor`
  都在 `spring-aop` 里（`framework` 与 `support` 两个包）。
- 源码取证沿用 `/tmp/w06src`（`spring-aop` + `spring-core` 的 `-sources.jar` 早已解压）。
- 跑之前先 `export PATH="/c/Program Files/Java/jdk-17/bin:$PATH"`。

---

# 下一个时间盒（60 分钟）

**W06 Day 4：收尾封板 —— 把四天的结论写成断言**

> 照 W05 `BoardCheck` 那套：每条结论写成一个断言，任一条不成立就 `exit=1`。
> 封板的真正意义不是"讲得出"，而是"换个 JDK / Spring 小版本时，有东西会告诉你哪个数字过期了"。

| 时间 | 做什么 | 产出 |
| -: | :--- | :--- |
| 10 分钟 | 复述 Day 3：裸代理三行 / `@Aspect` 多做的三件事 / `isRuntime` 的作用 | 口头过 |
| 30 分钟 | `day4/BoardCheck`：四天结论写成断言（代理身份 / 切点矩阵 / 通知能力 / 顺序 / CGLIB / mini AOP） | 全绿即封板 |
| 10 分钟 | 把 `@Transactional` 失效的三种形态各对上一份 AOP 证据（`this` 调用 / 方法不在接口里 / `final` 方法） | 笔记 + 交接 W07 |
| 10 分钟 | 笔记封板（一句话总结 + 打卡 🟩）、`today.md` 覆盖、`MILESTONES.md` 同步 | 三份文件 |

> 开工先做：确认断言里**没有会抖的期望值**（类名带 `$ProxyN` / `$$<hash>`、时间戳、线程数）。
> 会抖的东西只能断言「类型关系」（`isJdkDynamicProxy` / 父类名 / 计数），不能断言字符串全等。
> Day 4 之后 W06 封板，W07 事务直接从「事务失效的三种形态」接上，不需要重新热身。
