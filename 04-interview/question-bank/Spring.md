# Spring · 面试题库

> IOC、AOP、事务、代理、循环依赖、Bean 生命周期 ｜ 对应 W44
> 每道题都要求：**脱稿讲出来**，并给出「我在项目里怎么用的」。
>
> W05 Day 1 补前三题（IOC/DI 的价值 / Bean 何时创建 / 循环依赖）。
> W05 Day 2 补 Q4 / Q5（生命周期顺序 / `BeanPostProcessor` 漏掉谁）。
> W05 Day 3 补 Q6 / Q7（作用域四种判据 / `proxyMode` 是把错误推迟）。
> W05 Day 4 补 Q8 / Q9（多候选的判定链 / `@Resource` 与 `@Autowired` 的报错差别）。
> W05 Day 5 补 Q10（启动期注入失败的异常链怎么读）+ 修正 Q9 里「完全同一个错」的说法（内层一样、外层不同）。
> W06 Day 1 补 Q11 / Q12（代理什么时候套上去 + JDK 与 CGLIB 怎么选 / `this.xxx()` 为什么让事务失效）。
> W06 Day 2 补 Q13 / Q14（切点写错的两个方向 / 五种通知的能力边界）。
> W06 Day 3 补 Q15 / Q16（不用 `@Aspect` 也能织 + 注解到底替谁干活 / `isRuntime()` 与切点不生效的三层原因）。
> W06 Day 4 补 Q17 / Q18（`@Transactional` 失效按两层归类 / 封板为什么写成断言）。
> W07 Day 1 补 Q19 / Q20 / Q21（受检异常为什么主动提交 / 传播的本质是换连接 / `final` 方法跑在空壳上）。
> W07 Day 2 补 Q22 / Q23（四级别到底差在哪 / `isolation` 写了没生效的四种情况）。
> W07 Day 3 补 Q24 / Q25（`NESTED` 怎么实现、怎么和 `REQUIRES_NEW` 选 / 四种「不干活」的传播各差在哪）。
> W08 Day 1 补 Q30 / Q31（`@Async` 失效的三种形态与三个判据 / 默认执行器是谁、为什么配了池还没用上）。
> W08 Day 3 补 Q34 / Q35（上下文为什么不跨线程、可继承的那个为什么靠不住 / 「异步没生效」的四步排查顺序）。
> （Q32 / Q33 是 W08 Day 2 补的：事务里发异步为什么「回滚了还多一条」、两个注解写一个方法谁在外层。）
> 「项目案例」是按常见场景写的**讲稿模板**，细节和数字换成自己项目里的真实版本再背。

## 题目

### 1. IOC / DI 到底帮你管理什么？别说「控制反转」，说人话。

**我的回答（自己的话）：**

它管的是**对象图**，不是单个对象。拆成三件：

1. **谁依赖谁**（DI）——把「谁依赖谁」从**每个调用点**搬到**一个装配点**；
2. **造几个、什么时候造**（作用域 + 生命周期）；
3. **造完做什么**（`BeanPostProcessor` / 初始化回调 —— `@Autowired` 灌字段、AOP 织入都挂这一步）。

最硬的证据是「同一套类，手写装配 vs 容器装配」的 diff（W05 Day 1 数出来的）：

| | 手写版 | Spring 版 |
| :--- | ---: | ---: |
| 换实现（jdbc → memory）要改的调用点 | **3** | **0** |
| 加依赖（`OrderService` 多一个参数）要改的调用点 | **3** | **0** |
| 三个入口造出的仓储实例 | **3**（= 3 个连接池） | **1** |

第三行比前两行值钱：手写版不是「写得丑」，是**真的多开了两个连接池**。

**追问预判：**

- 「那 `new` 就不用了？」——业务代码里不用，但**装配点仍然要 `new`**：`@Bean` 方法里就是
  `return new MemoryOrderRepository()`（实测计数 = 1）。变的是「一个装配点」，不是「零个 new」。
- 「DI 有几种方式？」——构造器 / setter / 字段。优先构造器：不可变、能单测、启动就暴露循环依赖。
- 「单构造器为什么不用写 `@Autowired`？」——`determineConstructorsFromBeanPostProcessors`
  在单构造器时直接命中，走 `createBeanInstance:1222` 的 `autowireConstructor` 分支（栈上能看出来）。
- 「注解是怎么生效的？」——注解本身什么都不做。容器扫包时把带注解的类翻译成 BeanDefinition，
  再由后处理器反射灌字段。证据：`new` 出来的对象上 `@Autowired` 字段是 `null`，注册给容器后才有值。
- 「不写 `@Component` 会怎样？」——`NoSuchBeanDefinitionException`
  （`No qualifying bean of type 'X' available`）；被别人依赖时外面包一层
  `UnsatisfiedDependencyException`，message 多一句
  `expected at least 1 bean which qualifies as autowire candidate`。

**项目里的实际案例：**

> 讲稿模板：三个入口（Web Controller / 定时任务 / 冒烟测试）各自 `new` 一遍仓储，
> 上线后表现为「缓存命中率莫名很低」「连接数比预期多两倍」——
> 因为每个入口各有一份缓存和连接池，计数器各算各的。改成容器管理后连接数回到 1 份，命中率立刻正常。
> 落点：装配散在各处不只是代码风格问题，**它会体现在连接数和缓存命中率上**。

---

### 2. Bean 是 `refresh()` 时创建的，还是第一次 `getBean` 时？单例池里有什么？

**我的回答（自己的话）：**

默认在 **`refresh()` 里**。`preInstantiateSingletons()`（`DefaultListableBeanFactory:922`）
遍历所有「非抽象 + singleton + 非 lazy」的定义，逐个 `getBean`（955 行）。
实测时间线：第一个 Bean `+312 ms` 构造、最后一个 `+338 ms`，「容器创建完成」`+354 ms` ——
全在 refresh 内；而且那 312 ms 主要是类加载和扫包，不是 `new` 对象。

两个例外正好把条件反证了：

| Bean | 为什么不预造 | 实测 |
| :--- | :--- | :--- |
| `@Lazy` | `isLazyInit()` = true | `containsSingleton` false → `getBean` 后 true |
| `@Scope("prototype")` | `isSingleton()` = false | 取两次造两个（`p1 == p2 : false`），始终不在池里 |

单例池是 `Map<beanName, instance>`（`singletonObjects`），配合 `earlySingletonObjects`（早期引用）
和 `singletonFactories`（`ObjectFactory`）共三级。实测：定义 13、实例 19；
取过 prototype + lazy 之后定义仍 13、单例只从 19 变 20 —— **原型造完连账都不记**。

**追问预判：**

- 「`getBean` 一个没注册的类型会怎样？」——`NoSuchBeanDefinitionException`，不会「顺手造一个」。
- 「单例池线程安全吗？」——`singletonObjects` 是 `ConcurrentHashMap`；
  创建过程用 `synchronized (this.singletonObjects)` 兜住（`getSingleton(beanName, allowEarlyReference)`）。
- 「`prototype` 谁负责销毁？」——没人。容器只管造，`@PreDestroy` 也不调 —— 原型里别放要关的资源。
- 「`refresh()` 为什么慢？」——本次 354 ms，其中 312 ms 发生在任何 Bean 构造之前：
  类加载 + ASM 扫包 + 解析注解。启动优化常从「缩小扫包范围」下手。
- 「`@Lazy` 除了省启动时间还能干嘛？」——打断循环依赖（把一条边改成延迟注入）。

**项目里的实际案例：**

> 讲稿模板：一个 `@Lazy` 的报表服务本地正常，上线后第一次点报表卡 8 秒。
> 原因是 `@Lazy` 把「建连接池 + 预热」推到了第一次调用，正好砸在用户请求上。
> 落点：**`@Lazy` 不是白拿的性能，是把成本从启动挪到首请求** —— 要么配预热，要么别用。

---

### 3. 循环依赖：为什么字段注入能解、构造器注入不能？

**我的回答（自己的话）：**

差别只在 `doCreateBean` 里三行的**顺序**（`AbstractAutowireCapableBeanFactory`）：

```java
createBeanInstance(...)   // 582：先把对象造出来
addSingletonFactory(...)  // 613：把「半成品」提前登记（仅 singleton + 允许循环时）
populateBean(...)         // 619：再灌字段
```

- 字段注入：582 造出空壳（实测构造时字段全是 `null`）→ 613 登记 → 619 灌。
  B 要 A 时从缓存里拿到**空壳引用**，回头 A 的字段照样被灌满 → 环被时间差化解。
- 构造器注入：参数必须在 582 **之前**就位，那时连空壳都没有 → 直接
  `BeanCurrentlyInCreationException: Requested bean is currently in creation:
  Is there an unresolvable circular reference?`

判据极简：`beforeSingletonCreation` 往 `singletonsCurrentlyInCreation` 里 `add` 失败就抛
（`DefaultSingletonBeanRegistry:353`）。

**追问预判：**

- 「三级缓存为什么要第三级？直接存对象不行吗？」——要留一手给 AOP：
  提前暴露的可能是**代理**而不是原对象，而代理得等 `BeanPostProcessor` 才知道。
  第三级存 `ObjectFactory`，把「造什么」延迟到真有人要。
- 「Spring Boot 2.6 之后为什么默认禁止循环依赖？」——因为「能解」不等于「该写」。
  字段注入解出来的对象在初始化完成前是不完整状态，并发下可能被别人看到半成品。
- 「那怎么改？」——抽第三个类、`@Lazy` 打断一条边、或改成事件 / 回调。
- 「构造器注入就完全没法处理环了？」——是，只能改设计。这也是它被推荐的原因之一：
  **启动时就把设计问题暴露出来**，而不是留到线上跑出半成品。

**项目里的实际案例：**

> 讲稿模板：`OrderService` ⇄ `CouponService` 互相字段注入，一直没报错；
> 某次把其中一个改成构造器注入，应用直接起不来，报 `BeanCurrentlyInCreationException`。
> 当时以为是「Spring 版本升级」，其实是这次改动让环从「能糊过去」变成「糊不过去」。
> 最后抽出 `CouponCalculator` 把边打断。
> 落点：**字段注入能跑，不代表设计没问题；构造器注入是帮你早点发现它。**

### 4. Bean 的生命周期，从造出来到销毁，完整说一遍。

**我的回答（自己的话）：**

一句话骨架：**构造 → 属性注入 → `BPP.before` → 初始化（注解 → 接口 → 配置）→ `BPP.after` → 使用 → 销毁三件套**。

展开成能对上行号的版本（Spring 5.3.39，括号里是同一次运行的实测时间戳）：

| # | 阶段 | 关键位置 |
| -: | :--- | :--- |
| ① | 构造（`+375.7 ms`） | `createBeanInstance` → `BeanUtils.instantiateClass` |
| — | 属性注入 | `populateBean`（**没有回调**，只能用「构造时 null / `@PostConstruct` 里有值」夹出来） |
| ② | `BPP.before`（`+386.7 ms`） | `initializeBean:1796` → `applyBeanPostProcessorsBeforeInitialization:440` |
| ③ | `@PostConstruct`（`+389.0 ms`） | `InitDestroyAnnotationBeanPostProcessor.postProcessBeforeInitialization:157` |
| ④ | `afterPropertiesSet`（`+389.5 ms`） | `invokeInitMethods:1863` |
| ⑤ | `initMethod`（`+390.2 ms`） | `invokeCustomInitMethod:1874` |
| ⑥ | `BPP.after`（`+390.5 ms`） | `applyBeanPostProcessorsAfterInitialization:1805` |
| ⑦⑧⑨ | `@PreDestroy` → `destroy()` → `destroyMethod` | `DisposableBeanAdapter.destroy:194` |

三句要能脱口而出：

1. **`@PostConstruct` 是后处理器调起来的**，不是容器主流程 —— 所以它发生在 ② 里面。
2. **接口优先于配置**：`afterPropertiesSet` 一定在 `initMethod` 之前；两者重名时只跑一次。
3. **销毁是逆序 + 依赖方先死**（`dependentBeanMap` 下游优先），不是单纯栈式逆序。

**追问预判：**

- 「`@PostConstruct` 是谁调的？没有它行不行？」——`CommonAnnotationBeanPostProcessor`
  （继承 `InitDestroyAnnotationBeanPostProcessor`）。它靠 classpath 上有没有 `javax.annotation-api`
  决定注册与否：JDK 11+ 已把 `javax.annotation` 移出 JDK，没有这个 jar 时**不报错、只是不执行**。
- 「prototype 的销毁回调会被调吗？」——一次都不会。不是忘了调，
  是 `AbstractBeanFactory.registerDisposableBeanIfNecessary:1942` 用 `!mbd.isPrototype()` 在登记阶段就短路了。
- 「`@Bean` 不写 `destroyMethod` 会怎样？」——默认 `INFER_METHOD`，容器自动找 `close()` / `shutdown()`
  调掉；要关掉写 `destroyMethod = ""`。实测：一个被调 1 次、一个 0 次。
- 「初始化回调里 `this` 是代理吗？」——不是。代理是 ⑥ 之后才换进去的，
  所以「同类内部方法调用让 `@Transactional` 失效」是必然的。

**项目里的实际案例：**

> 讲稿模板：某个 `CacheWarmer` 在 `@PostConstruct` 里去查数据库，本地起服务时快、
> 上测试环境偶尔超时，导致应用启动失败。一开始以为是数据库慢，
> 后来在 `@PostConstruct` 里打印栈才确认它跑在「容器初始化」阶段 —— 整个应用的启动都被它拖住。
> 改成实现 `ApplicationRunner`（容器 refresh 完成后才跑）就解决了。
> 落点：**`@PostConstruct` 属于「Bean 自己的初始化」，不要在里面做跨系统的重活。**

---

### 5. `BeanPostProcessor` 对哪些 Bean 不生效？为什么说它是理解 AOP 的入口？

**我的回答（自己的话）：**

先讲它怎么工作：`postProcessAfterInitialization` 返回的对象就是最终放进单例池的对象 ——
AOP 在这一步把原对象**换成代理**。所以「初始化回调里的 `this`」和「注入到别人手里的引用」
是两个不同的对象，这是同类内部调用让 `@Transactional` 失效的根。

再讲它会漏掉谁（实测计数表，两个后处理器，正常 Bean 是 2/2）：

| Bean | 次数 | 原因 |
| :--- | :---: | :--- |
| 正常 Bean | 2/2 | 注册完成后创建，两个后处理器都看得见 |
| 同批后处理器 | **0/0** | `PostProcessorRegistrationDelegate:257~265`：先全部 `getBean` 收集，再统一注册 |
| 被后处理器 `@Autowired` 的 Bean | **0/0** | 比后处理器还早出生，拿不到全部后处理 |
| 配置类本身 | **0/0** | 在 `invokeBeanFactoryPostProcessors` 阶段就被实例化了 |

**判断口径（这条最值钱）**：启动日志里出现
`is not eligible for getting processed by all BeanPostProcessors (for example: not eligible for auto-proxying)`
时，那个 Bean 上的 `@Transactional` / `@Async` / `@Cacheable` **一定不生效** ——
不是「可能」，是代理根本没机会套上去。

**追问预判：**

- 「同一批后处理器为什么互相看不见？」——因为注册分两步：先把这一批全部 `getBean` 造好放进局部 List，
  排序后再统一注册。收集的时候谁都没进列表。
- 「那谁看得见后处理器自己？」——更早阶段注册的。`CommonAnnotationBeanPostProcessor` 是
  `PriorityOrdered`，在 253 行就注册完了，所以后处理器身上的 `@PostConstruct` 照样执行（实测两行都打出来了）。
- 「`@Order` 影响什么？」——只影响后处理器的调用顺序（先 before 后 after 各按同一顺序遍历），
  不影响 Bean 的创建顺序。
- 「怎么避免提前创建？」——后处理器 / 监听器里别 `@Autowired` 普通业务 Bean；
  确实需要就 `ObjectProvider` 延迟取。

**项目里的实际案例：**

> 讲稿模板：一个自定义 `HandlerInterceptor` 里 `@Autowired` 了 `OrderService`，
> 启动日志有那条 `not eligible`，但没人看。后来 `OrderService` 上加了 `@Transactional`，
> 线上发现事务不回滚 —— 排查半天，最后是启动日志里那句告警救了命。
> 改成 `ObjectProvider<OrderService>` 后恢复。
> 落点：**启动日志里那条 `not eligible` 不是噪音，是「这个 Bean 没有代理」的官方通告。**

---

### 6. Spring 的作用域有几种？`request` 作用域在非 Web 环境为什么取不到？

**我的回答（自己的话）：**

**作用域不是「生命周期长短」，是三个问题的一个答案：造几个 / 存哪儿 / 谁管埋。**

四条判据（W05 Day 3 全部实测）：

| 作用域 | 两次 `getBean` 同一个？ | 进单例池？ | `close()` 触发销毁回调？ | 非 Web 容器 |
| :--- | :--- | :--- | :--- | :--- |
| `singleton` | 是 | 是 | 是（`@PreDestroy` 1 + `destroy` 1） | 正常 |
| `prototype` | 否 | 否 | 否（0 / 0） | 正常 |
| `request` / `session` | 取不到 | 否 | 不会发生 | `IllegalStateException` |

关键在**解析路径不一样**：

- `singleton` / `prototype` 是 `doGetBean` 里**写死的两个 `if` 分支**，不查表。证据：想覆盖直接报错
  `IllegalArgumentException: Cannot replace existing scopes 'singleton' and 'prototype'`（`AbstractBeanFactory:1045`）。
- 其余作用域都在 `scopes` 这张 `Map<String, Scope>` 里，走到第三个分支才查表；
  查不到就抛（`AbstractBeanFactory:367 / 369`）：

```text
java.lang.IllegalStateException: No Scope registered for scope name 'request'
```

**为什么启动不报错？** 因为它不是单例，`preInstantiateSingletons` 的条件
（`!isAbstract() && isSingleton() && !isLazyInit()`）不成立，循环不碰它 ——
**错误推迟到第一次 `getBean`**。

**追问预判：**

- 「那 Web 里为什么就行？」——spring-web 的 `RequestScope` / `SessionScope` 在
  `WebApplicationContext` 初始化时注册进去，它们从 `RequestContextHolder` 里取当前线程绑定的请求。
- 「单测里怎么才不炸？」——要么有 Web 上下文（`@WebMvcTest` / `@SpringBootTest(webEnvironment=…)`），
  要么别用 `request` 作用域，改成方法参数传。
- 「`prototype` 谁销毁？」——没人。`registerDisposableBeanIfNecessary` 第一句
  `!mbd.isPrototype() && ...` 就短路了，连登记都没有。
- 「自定义作用域怎么写？」——实现 `Scope` 五个方法（容器只用 `get` / `remove` /
  `registerDestructionCallback`），`registerScope` 注册，Bean 上 `@Scope("名字")`。

**项目里的实际案例：**

> 讲稿模板：一个导出服务用 `@Scope("request")` 存当前登录人，线上没问题；
> 后来加了一个定时任务也想复用它，单测一跑就 `No Scope registered for scope name 'request'`。
> 排查发现单测没有 Web 上下文。改法两种：单测加 `@SpringBootTest(webEnvironment = RANDOM_PORT)`，
> 或者把「当前登录人」从 Bean 里挪出去，改成方法参数（更干净）。
> 落点：**看见 `No Scope registered`，先问「这个容器有没有 Web 上下文」，不要怀疑注解写错了。**

---

### 7. `@Scope(proxyMode)` 解决什么问题？为什么说它是「把错误推迟」而不是「修好错误」？

**我的回答（自己的话）：**

它解决的是**作用域不匹配**，不是**作用域不存在**。

**场景一（最高频）：单例里注入 prototype。** 单例只在注入那一刻向容器要了一次，
之后那个引用不会自己变 —— 实测三次 `id()` 全是同一个，原型只造了 1 个。
加 `proxyMode = TARGET_CLASS` 后，注入的是代理，**每次方法调用**回容器要一次：`2 / 3 / 4`，造了 3 个。

**它的实现是「注册期把一个定义拆成两个」**（读定义表能直接看到）：

```text
scopedTarget.requestProxy   scope=request      class=-                                       factoryMethod=requestProxy
requestProxy                scope=(singleton)  class=org.springframework.aop.scope.ScopedProxyFactoryBean
```

外层是单例的 `FactoryBean`（产代理），真身被改名 `scopedTarget.` 前缀单独注册、保留原 `scope`。
代理每次方法调用先 `SimpleBeanTargetSource.getTarget():35` → `beanFactory.getBean("scopedTarget.xxx")`。

**场景二（它真正的价值）**：单例需要「每个请求一个对象」。Web 里靠代理合法做到 ——
单例持有代理，每次调用去当前请求的 `RequestScope` 里取。

**为什么说它是「把错误推迟」**：同一个 `request` Bean，加了代理之后
`getBean` 不抛了，**第一次调用方法才抛**，而且是同一个异常：

```text
getBean("requestProxy") → 成功（拿到代理）
requestProxy.id()       → IllegalStateException: No Scope registered for scope name 'request'
	at doGetBean:369 ← getBean:209 ← SimpleBeanTargetSource.getTarget:35 ← CglibAopProxy$DynamicAdvisedInterceptor:691
```

**追问预判：**

- 「`TARGET_CLASS` 和 `INTERFACES` 怎么选？」——有接口用 `INTERFACES`（JDK 代理，不用生成子类），
  没接口只能 `TARGET_CLASS`（CGLIB）。被代理的类不能是 `final`、方法不能是 `final`。
- 「代理会不会有性能开销？」——每次方法调用多一次 `getBean` 查找 + 一次代理分派；
  高频路径上别把代理当普通字段用。
- 「prototype 注入单例的另一种修法？」——`ObjectProvider<T>` / `@Lookup` /
  每次从 `ApplicationContext.getBean()` 取。`ObjectProvider` 最干净（不引入代理，也不依赖容器）。
- 「`@Scope` 注解和 `Scope` 接口混了怎么办？」——两者同名，同一个文件里 `implements` 要用全限定名
  `org.springframework.beans.factory.config.Scope`，否则编译报「对 Scope 的引用不明确」。

**项目里的实际案例：**

> 讲稿模板：一个 `TokenService`（单例）里 `@Autowired` 了 `@Scope("prototype")` 的
> `Signer`（每次要有独立的状态）。压测发现并发下签名串错乱 —— 因为单例里那个 `Signer`
> 从启动到停机都是同一个，状态被多线程共享。改成 `proxyMode = TARGET_CLASS`（或 `ObjectProvider`）后正常。
> 落点：**「单例里注入原型」不会报错，只会静默变成「其实是单例」——这是最典型的作用域陷阱。**

---

### 8. 同一个接口有三个实现，`@Autowired` 怎么挑？挑不出来报什么错？怎么收场？

**我的回答（自己的话）：**

它按一条**四级链**挑，顺序是写死的（`DefaultListableBeanFactory:1633-1655`）：

```text
按类型筛出候选（@Qualifier 在这一步就把范围缩好）
  → ① @Primary 有且只有一个   → 用它
  → ② @Priority 最大的        → 用它
  → ③ 名字匹配：字段名 / 参数名 == bean 名（或别名）
  → ④ 都不行 → resolveNotUnique → NoUniqueBeanDefinitionException
```

**关键的第一个反直觉点：`@Autowired` 不是纯按类型。** 类型匹配到多个之后，它还有一级「按名字」回退，
对字段来说这个名字就是字段名。三个候选（`alipayChannel` / `wechatChannel` / `unionPayChannel`）：

```text
字段名 channel       → NoUniqueBeanDefinitionException:
                        expected single matching bean but found 3: alipayChannel,wechatChannel,unionPayChannel
字段名 wechatChannel → 注入成功，拿到 wechat        ← 第 ③ 级回退，一个注解都没多写
```

**第二个反直觉点：`@Primary` 在名字之前。** 同样字段名 `wechatChannel`，容器里加一个 `@Primary`
的 bean，注入的就变成 `preferred` 了 —— 名字对得上也不管用。所以「按字段名回退」是最后一级，不是第二级。

**第三个点：这个异常死在 `refresh()`，不是 `getBean`。** 那个 bean 没标 `@Lazy`、也没人依赖它，
`preInstantiateSingletons` 自己就把它造了：

```text
at DependencyDescriptor.resolveNotUnique:220
at DefaultListableBeanFactory.doResolveDependency:1369
at AutowiredAnnotationBeanPostProcessor$AutowiredFieldElement.resolveFieldValue:710
at AutowiredAnnotationBeanPostProcessor.postProcessProperties:408
at AbstractAutowireCapableBeanFactory.populateBean:1431
at AbstractAutowireCapableBeanFactory.doCreateBean:619
```

**收场方式按场景选：**

| 场景 | 写法 |
| :--- | :--- |
| 有一个明确的默认实现 | `@Primary` |
| 只有一个调用点要特殊实现 | `@Qualifier("beanName")` |
| 想按名字、且不想被类型匹配干扰 | `@Resource(name = "beanName")` |
| 全都要（策略/插件式） | `List<T>`（按 `@Order`）或 `Map<String,T>`（key = bean 名） |

**追问预判：**

- 「`@Qualifier` 和 `@Primary` 谁优先？」——`@Qualifier` 更早：它在 `findAutowireCandidates` 那一步
  就把候选集缩掉了，`@Primary` 是候选集**里面**再挑。
- 「`@Qualifier` 点名一个不存在的会怎样？」——`NoSuchBeanDefinitionException: expected at least 1 bean
  which qualifies as autowire candidate`，message 里会打印 `@Qualifier("xxx")` 原文。
- 「`@Priority` 和 `@Order` 一样吗？」——不一样。`@Priority`（`javax.annotation.Priority`）参与注入的
  候选取舍；`@Order` 只管集合排序和 AOP/后处理器的执行顺序，**不参与**「多候选挑一个」。
  实测：三个候选 order 分别是 1/2/3，没有 `@Primary` 时照样 `NoUniqueBeanDefinitionException` ——
  如果 `@Order` 能救，就不会抛。（另：源码 1713 行，两个候选 `@Priority` 相同也会抛 `NoUnique`，
  说「Multiple beans found with the same priority」；这条只读过源码，没实测。）
- 「为什么 `@Bean` 方法返回接口类型时 bean 名是方法名？」——`@Bean` 的默认名字就是方法名，
  所以 `@Bean PayChannel preferredChannel()` 的名字是 `preferredChannel`，而不是类名小写。

**项目里的实际案例：**

> 讲稿模板：支付渠道从 1 个扩到 3 个之后，`OrderService` 里那个 `@Autowired PayChannel payChannel`
> 第二天上线直接 `NoUniqueBeanDefinitionException`，本地却没事 —— 因为本地只配了沙箱的那一个实现。
> 修法是给「默认渠道」加 `@Primary`，需要指定渠道的调用点改成 `@Qualifier` 或 `Map<String, PayChannel>`
> 按名字取。落点：**多实现这件事一旦上线才出现，说明环境之间的 bean 集合不一致，
> 这类问题必须在启动期炸，而不是等到某笔订单进来才炸。**

---

### 9. `@Resource` 和 `@Autowired` 的区别，除了「名字 vs 类型」还有什么？

**我的回答（自己的话）：**

真正的差别在**名字对不上时报什么错** —— 这一步才说明两者的机制不同。

```text
@Resource(name = "channel")（不存在）
  → NoSuchBeanDefinitionException: No bean named 'channel' available
    ↑ 它根本没查类型：容器里明明有 3 个 PayChannel，也照样报「没有这个名字」

@Resource 字段名 channel（不存在，即默认名）
  → NoUniqueBeanDefinitionException: expected single matching bean but found 3: ...
    ↑ 退回按类型，内层和 @Autowired 踩的是同一个 NoUnique（但外层包装不同，见 Q10）
```

**源码一句话**（`CommonAnnotationBeanPostProcessor.autowireResource:546`）：

```java
if (this.fallbackToDefaultTypeMatch && element.isDefaultName && !factory.containsBean(name)) {
    resource = beanFactory.resolveDependency(descriptor, ...);   // 退回按类型
}
else {
    resource = beanFactory.resolveBeanByName(name, descriptor);  // 硬按名字
}
```

而 `isDefaultName` 在 `:649` 算出：没写 `name` 属性 → 默认名 = **字段名**（`member.getName()`）。
所以「`@Resource` 默认按字段名」这句话对，但它只是「默认名」，查不到还会退回按类型。

**再补两个经常被一起问的边界：**

```text
@Autowired（required=true）List<T>，容器里零候选 → 照样抛，不是空集合
@Autowired(required=false)                      → 给 null，不是空集合
List 的顺序 = @Order；Map 的顺序 = bean 定义注册顺序，key = bean 名
```

**追问预判：**

- 「`@Resource` 支持构造器参数吗？」——不支持，它只能标在字段和 setter 上；
  `@Autowired` 可以标构造器、方法、参数。
- 「`@Resource` 能不写 name 又指定类型吗？」——`@Resource(type = Xxx.class)` 可以，
  但 name 非空时 type 只做校验，最终还是按名字取。
- 「`@Autowired` 为什么能标在构造器上而 `@Resource` 不能？」——因为两者是不同的后处理器：
  `AutowiredAnnotationBeanPostProcessor` 实现了 `SmartInstantiationAwareBeanPostProcessor`
  （能决定用哪个构造器），`CommonAnnotationBeanPostProcessor` 只做属性/方法注入。
- 「`@Inject` 呢？」——JSR-330，等价于 `@Autowired`（按类型），需要 `javax.inject` 依赖，
  且没有 `required` 属性。

**项目里的实际案例：**

> 讲稿模板：一个 `@Resource(name = "smsSender")` 的字段，重构时把 bean 改名成 `aliyunSmsSender`，
> 启动直接 `No bean named 'smsSender' available` —— 一眼就能定位，因为报错里带着名字。
> 同一个改动如果是 `@Autowired`，报的会是 `No qualifying bean of type 'SmsSender'`，
> 你得自己去想「以前是按哪个名字进来的」。落点：**显式点名的写法可读性和可排查性都更好，
> 代价是它绕过了「按类型 + 多候选」那套机制，注入失败不会被 `@Primary` 救回来。**

---

### 10. 启动报 `UnsatisfiedDependencyException` / `BeanCreationException`，从异常链能读出什么？

**我的回答（自己的话）：**

**异常链是分层写信息的：外层说「谁在灌字段的时候炸的」，中间层说「哪个 bean」，内层说「为什么」。**
读反了就会像早期排查那样，只看到「找不到一个构造器」却不知道该去改哪。

实测三种写法（同一个容器、三个 `PayChannel` 候选，`day5-result.txt` S4 段）：

```text
@Autowired 多候选
  UnsatisfiedDependencyException
    ← NoUniqueBeanDefinitionException: expected single matching bean but found 3: ...

@Resource(name = "channel")（不存在）
  BeanCreationException: Injection of resource dependencies failed
    ← NoSuchBeanDefinitionException: No bean named 'channel' available

@Resource 默认名（字段名 channel，不存在）
  BeanCreationException: Injection of resource dependencies failed
    ← NoUniqueBeanDefinitionException: ...
```

**为什么外层不一样？** 因为两个注解由不同的后处理器负责，各自 `catch` 完换了个壳：

```java
// AutowiredAnnotationBeanPostProcessor.resolveFieldValue:712-713
catch (BeansException ex) {
    throw new UnsatisfiedDependencyException(null, beanName, new InjectionPoint(field), ex);
}
// CommonAnnotationBeanPostProcessor.postProcessProperties:331-332
catch (Throwable ex) {
    throw new BeanCreationException(beanName, "Injection of resource dependencies failed", ex);
}
```

而 `NoUniqueBeanDefinitionException extends NoSuchBeanDefinitionException extends BeansException`
（`javap` 一眼可查），所以两处 `catch` 都接得住它，谁接住就用谁的壳。

**所以看报错的口诀是：**

```text
UnsatisfiedDependencyException  → @Autowired 那条路（构造器 / 字段 / 方法参数）
BeanCreationException + "Injection of resource dependencies failed" → @Resource 那条路
内层的 NoUniqueBeanDefinitionException + 候选名清单 → 挑不出来，去加 @Primary / @Qualifier / 收成 List
内层的 NoSuchBeanDefinitionException + "No bean named" → 名字写错了，不是类型问题
```

**追问预判：**

- 「`@Autowired` 的注入失败为什么会死在 `refresh()` 而不是 `getBean`？」——因为没被依赖的普通单例，
  `preInstantiateSingletons` 自己就把它造了；栈底是 `refresh:591`，不是 `getBean`。
- 「那什么时候才死在 `getBean`？」——它是 `@Lazy`、或者 `prototype`、或者根本不在预实例化的三个条件里
  （`!isAbstract() && isSingleton() && !isLazyInit()`）。
- 「还有一种报错你见过吗？」——`is not eligible for getting processed by all BeanPostProcessors
  (for example: not eligible for auto-proxying)`。这条不是异常，是启动日志的 INFO，
  但它意味着**代理没套上**，那个类上的 `@Transactional` / `@Async` 一定是假的。
- 「怎么在不启动整个 Spring 的情况下确认是哪个 bean？」——异常 message 里就带 beanName
  （`Error creating bean with name 'injectionChoice.NeedsOne'`），外层那句比栈更省事。

**项目里的实际案例：**

> 讲稿模板：一次灰度环境启动失败，日志只有一行 `UnsatisfiedDependencyException`，
> 运维直接回滚了。真正原因在第三层：`expected single matching bean but found 2`，
> 灰度环境多加载了一个 mock 实现。落点：**这类问题必须在启动期炸（这次确实炸了），
> 但排查时要顺着异常链一层层读，别只搜第一行类名** —— 第一行只告诉你「谁在灌字段」，
> 真正的原因在最后一层。

---

> W05 封板：Q1~Q10 十道题全部有「我的回答 + 追问预判」，对应 `BoardCheck` 的 23 条断言。

### 11. Spring AOP 的代理是什么时候套上去的？JDK 代理和 CGLIB 怎么选？

**我的回答（自己的话）：**

**AOP 没改我的类，它改的是「容器里放谁」。** 我写的 `GreetingImpl` 一个字节没变，
容器在 `BeanPostProcessor.postProcessAfterInitialization` 阶段调
`AbstractAutoProxyCreator.wrapIfNecessary:328`：这个 Bean 有顾问就
`createProxy(..., new SingletonTargetSource(bean))` 返回代理（`:344-347`），没有就原样 `return bean`（`:351`）。

从那以后，**谁 `getBean`、谁被注入，拿到的都是代理；拿到真身的人没有切面。**

实测三条（`w06-spring-aop/day1-result.txt`）：

| | 结果 |
| :--- | :--- |
| 手工 `new` 的实例调方法 | `before=0`（切面完全不认识它） |
| 容器里那个对象 | `jdk.proxy2.$Proxy22`，实现 `Greeting` + `SpringProxy` + `Advised` + `DecoratingProxy` |
| `@Before` 里的 `getThis()` vs `getTarget()` | 代理 vs 真身，`==` 为 `false` |

选型在 `DefaultAopProxyFactory.createAopProxy:58`：

```java
if (config.isOptimize() || config.isProxyTargetClass() || hasNoUserSuppliedProxyInterfaces(config)) {
    // 目标本身是接口 / 已是代理 / lambda → 仍 JDK；否则 ObjenesisCglibAopProxy
}
else {
    return new JdkDynamicAopProxy(config);
}
```

翻译：**显式要求 CGLIB，或者目标没有接口 → CGLIB；否则 JDK。**
我实测的三种情况：有接口默认 → `jdk.proxy2.$Proxy22`；`proxyTargetClass=true` →
`GreetingImpl$$EnhancerBySpringCGLIB$$<hash>`（父类就是 `GreetingImpl`）；没有接口 → 自动 CGLIB。

两者的本质差别只有一句：**JDK 生成「实现同接口的兄弟」，CGLIB 生成「覆写方法的子类」**。
所以：

- JDK：`(GreetingImpl) proxy` 直接 `ClassCastException`；按实现类取 Bean 会失败；
- CGLIB：`final` 类 / `final` 方法**静默不拦**（我那个 `final sealed()` 调用前后 `before` 增量是 `0`，
  启动日志一个字都不提）；`private` 构造器也不行。

**追问预判：**

- 「Spring 默认用 JDK，Spring Boot 为什么改成 CGLIB？」——`proxyTargetClass=true`。
  为的是「按实现类注入」还能用：JDK 代理只实现接口，`@Autowired GreetingImpl` 会拿不到。
- 「按实现类取 Bean 报什么错？」——两个不同的错，别混：
  `getBean(GreetingImpl.class)` → `NoSuchBeanDefinitionException`（按类型匹配，Bean 定义声明的类型是接口）；
  `getBean("greeting", GreetingImpl.class)` → `BeanNotOfRequiredTypeException`（名字命中，实例类型不对）。
- 「怎么判断一个对象是不是 AOP 代理？」——`AopUtils.isAopProxy`，判据是
  `instanceof SpringProxy && (Proxy.isProxyClass || 类名含 $$)`（`AopUtils:68-70`），
  **不是看类名猜**。自己手写的 `$Proxy0` 没实现 `SpringProxy`，所以不会被误认。
- 「代理对象的 `toString()` 会触发切面吗？」——会。`Object` 三个方法也被转发进 handler
  （手写版实测 +1/+1/+1），所以 debug 打日志也可能触发懒加载或多一次 SQL。

**项目里的实际案例：**

> 讲稿模板：一个 `OrderService` 加了 `@Transactional`，日志里事务日志就是不出现。
> 排查顺序：① `AopUtils.isAopProxy(bean)` 是不是 false；② 启动日志有没有
> `not eligible for auto-proxying`；③ 是不是 `final` 方法 / `final` 类；
> ④ 最后才是「是不是 `this` 调的」。前三步都在查「代理有没有套上」，第四步才查「有没有拿到代理」。

---

### 12. `this.xxx()` 为什么让 `@Transactional` / `@Async` 失效？三种修法各有什么代价？

**我的回答（自己的话）：**

**因为代理只活在「别人拿到的那根引用」上，而 `this` 是真身。**
类内部写 `this.hi()`，编译成 `invokevirtual GreetingImpl.hi`，直接落在真身上，`InvocationHandler` 根本没被调用。

我用纯 JDK（不引 Spring）就能证明：一个代理对象调 `placeThenCancel()`，
里面再调 `place()` 和 `cancel()` —— **业务真跑了 3 个方法，handler 只进 1 次**。

交给 Spring 之后，三个数字（`SelfInvocation`，`day1-result.txt`）：

| 写法 | 被拦的方法 | before |
| :--- | :--- | ---: |
| `this.hi()` | `[Greeting.outer]` | **1** |
| `self.hi()`（`@Lazy` 注入自己） | `[Greeting.outerViaSelf, Greeting.hi]` | **2** |
| `AopContext.currentProxy().hi()` | `[Greeting.outerViaAopContext, Greeting.hi]` | **2** |

三种写法业务返回一模一样，差别只在「有没有回到代理」。

**三种修法，代价不一样：**

| 修法 | 做法 | 代价 |
| :--- | :--- | :--- |
| 注入自己 | `@Autowired @Lazy Greeting self;` → `self.hi()` | 这是**三层**代理：`@Lazy` 解析代理 → AOP 代理 → 真身（`self==bean` 为 false，`TargetSource` 是 `ContextAnnotationAutowireCandidateResolver$1`）；不加 `@Lazy` 就是循环依赖，构造器注入直接 `BeanCurrentlyInCreationException` |
| `AopContext` | `((Greeting) AopContext.currentProxy()).hi()` | 必须 `@EnableAspectJAutoProxy(exposeProxy = true)`，否则运行时 `IllegalStateException: Cannot find current proxy…`；而且 `AopContext` 是 `NamedThreadLocal`（`AopContext:50`），**必须在同一线程** —— 线程池 / `@Async` 里必炸 |
| 拆 Bean | 把被调的方法挪到另一个 Bean，注入进来 | 最干净，但要改结构。很多时候这才是正确答案 |

**追问预判：**

- 「为什么 `self` 是三层？不能直接注入吗？」——不加 `@Lazy`，`GreetingImpl` 依赖 `GreetingImpl`，
  创建到一半就要一个完整的自己 → 循环依赖。加了 `@Lazy`，注入的是一个「调用时才回容器解析」的代理，
  而它解析出来的正是 AOP 代理，所以中间多一层。
- 「`currentProxy()` 为什么不能跨线程？」——ThreadLocal 的本质就是不共享。所以异步方法里做 AOP 自调用，
  只能靠注入 `self`，不能靠 `AopContext`。
- 「`@Transactional` 失效还有别的原因吗？」——有，而且都指向同一件事「代理没套上或没拿到」：
  ① `final` 方法 / `final` 类（CGLIB 覆写不了）；② 方法不是 `public`（Spring 5 的 JDK 代理只拦 public）；
  ③ Bean 被提前创建，启动日志 `not eligible for auto-proxying`；④ 异常被自己 `catch` 了（这是事务边界问题，不是代理问题）。
- 「那 `@Async` 呢？」——完全同构：它也是一个 `MethodInterceptor`，失效原因逐条对应，
  只是「没生效」的表现从「没回滚」变成「还是同步执行」。

**项目里的实际案例：**

> 讲稿模板：一段「下单成功后发券」的逻辑写在 `OrderService.create()` 里，
> 直接调 `this.grantCoupon()`（那个方法上有 `@Transactional(propagation = REQUIRES_NEW)`）。
> 结果主事务回滚时，券也跟着回滚了 —— 因为 `REQUIRES_NEW` 根本没生效，自调用没经过代理。
> 最后是把发券拆到 `CouponService`。落点：**「传播级别不生效」这种问题，
> 先看调用是不是经过代理，别先去怀疑数据库。**

---

### 13. 切点写错会怎样？`within` / `execution` / `args` 三者的差别是什么？

**我的回答（自己的话）：**

**写错了不会报错，这才是它难查的原因。** 切点由两个轴组成：在哪（类路径）和什么方法（名字/参数/注解）。
两个方向各有各的安静法。

**写窄 —— `within` 写成接口，命中 0。** `within` 问的是「这个方法**声明**在哪个类里」，
不是「这个对象实现了谁」。接口只是对外的写法清单，不是代码定义的位置。
实测同一批方法，`within(Shop)` 命中 **6** 个，`within(Buyer)`（接口）命中 **0** 个。

**写宽 —— 多拦了不想拦的类。** `within(com…shop..*)` 从 6 个变 **8** 个，
同包里另一个 `Cart` 也被收进来了。用包路径图省事，代价就是整个包连坐。

**再写宽一点，容器直接起不来。** `execution(* com…day2..*.*(..))` 里的 `..` 是
「零个或多个子包」，把 `@Configuration` 类的 `@Bean` 工厂方法也匹配了 ——
配置类为了 `@Bean` 返回单例，本身是 CGLIB 代理。于是：

```text
造 shop → 命中宽切点 → 通知要 wideAspect → wideAspect 正在造
→ BeanCurrentlyInCreationException
```

报错文案写 `Is there an unresolvable circular reference?`，但依赖关系一点都没绕，
绕的是**创建顺序**。真正的线索只有栈里那行 `BrokenCfg$$EnhancerBySpringCGLIB.shop(<generated>)`。
（`@Aspect` 自己反而没事，被 `AnnotationAwareAspectJAutoProxyCreator:110` 的 `isAspect` 豁免了。）

**`execution` 和 `args` 的分歧。** 同一个 `Shop#buy(Object)`：

```text
buy((Object)"x") 命中 execution buy(Object) = true   ← 看声明类型
buy((Object)"x") 命中 args(String)          = true   ← 看运行时实参
```

`args(String)` 还会命中 `Warehouse#stock(String)` —— **它只认参数，不认方法属于谁**。
而 `buy(String,int)` 明明 String 开头却不命中，因为 `args(String)` 要求「恰好一个参数」。
代价在源码里：带 `args()` 的切点 `isRuntime():353` 返回 true，每次调用重算，没有缓存。

**收尾一句：** 切点是对着**目标类**算的（`AspectJExpressionPointcut:455` 的
`getMostSpecificMethod(method, targetClass)`），跟用 JDK 还是 CGLIB 无关；
所以同一个表达式换代理方式结果一样，但 JDK 代理下「接口里没有的方法」连调用都发不出去。

**面试官可能追问：**

- 「`within(接口)` 真的一个都拦不到？」——是。而且不报错、不告警，日志里什么都没有。
- 「怎么快速判断切点写窄了？」——临时换成 `within(目标类)` 对比命中数。
- 「切点写宽了有什么代价？」——轻则多写脏数据（审计日志、写操作），重则容器起不来。
- 「`args()` 有性能问题吗？」——有，它让切点变成运行时切点；能用 `execution` 就别用 `args`。

**项目里的实际案例：**

> 讲稿模板：给「订单相关」加了操作日志切面，切点写的是
> `within(com.xxx.order..*)`。上线后发现库存服务的日志也混进了订单表 —— 因为库存的
> `StockService` 被放在 `order` 包下面。落点：**切点用包路径是「省事」，代价是边界不可控；
> 要么写到类，要么用自定义注解标记目标方法。**

---

### 14. `@AfterReturning` 能改返回值吗？`@AfterThrowing` 能吞异常吗？

**我的回答（自己的话）：**

**都不能。只有 `@Around` 有 `proceed()`。**

不是写法习惯问题，是物理上不可能：这两个通知的方法签名都是 `void`，
一个 void 方法拿什么去替换 `proceed()` 的返回值，又拿什么去「取消」一个已经抛出的异常。

**`@AfterReturning` 改不动。** 返回值只是被当参数传给通知方法（`AspectJAfterReturningAdvice:64-68`），
没有回写通道。实测：

```text
ret.append("-touched")              调用方拿到 hello-touched     ← 生效
ret = new StringBuilder("REPLACED") 调用方拿到 hello-touched     ← 不生效
```

所以「`@AfterReturning` 能改返回值」这句话，**只对可变对象成立** ——
改的是共用对象的内部（副作用），不是返回值本身。对 `String` / `int` 这种换值就等于没改。

**`@AfterThrowing` 吞不掉。** 源码 `AspectJAfterThrowingAdvice:62-72` 就是个 try/catch：

```java
try { return mi.proceed(); }
catch (Throwable ex) {
    if (shouldInvokeOnThrowing(ex)) { invokeAdviceMethod(getJoinPointMatch(), null, ex); }
    throw ex;                    // :70 —— 异常必须继续抛
}
```

实测调用方照样收到 `IllegalArgumentException`，通知只是「看到了」。

**两种「配了不执行」的静默失效**，机制完全一样 —— 类型接不住就跳过：

- `returning` 声明 `String`、方法返回 `int` → `isAssignableValue(String, 100)` 为 false → 不执行；
- `throwing` 声明 `IllegalStateException`、抛的是 `IllegalArgumentException` → `isAssignableFrom` 为 false → 不执行。

两种都**启动不报错、调用不报错**。所以「异常日志有时有有时没有」，第一件事是看
`throwing` 写的是不是 `Throwable`。

**一条反直觉的：** 在 `@AfterThrowing` 里抛新异常，会顶掉 `:70` 那行 `throw ex`，
而且**框架不会帮你保留原异常** —— 实测 `cause = null`、`suppressed = 0`，原异常彻底丢失。
想留证据必须自己写 `throw new RuntimeException("…", ex)`。
（对比 `CompletableFuture.whenComplete`，那里框架至少塞进了 suppressed。）

**唯一能改、能吞的是 `@Around`**，因为它拿到 `ProceedingJoinPoint`，可以决定调不调、
改返回值、catch 掉。但吞掉业务异常通常是坏主意：事务、监控、调用方全都看不到失败。

**面试官可能追问：**

- 「那顺序呢？」——`@Around 进入 → @Before → @AfterReturning → @After → @Around 拿到返回值 → @Around finally`。
  `@After` 就是 `proceed()` 外面那层 `finally`。
- 「`@AfterReturning` 想改返回值，正确做法是什么？」——用 `@Around` 改 `proceed()` 的返回值，
  或者干脆在业务方法里返回一个可变的结果对象。
- 「`returning` 写 `Object` 有什么好处？」——类注释写明：声明成 `Object` 时**永远**执行，不会因类型被跳过。

**项目里的实际案例：**

> 讲稿模板：做过一个「统一响应包装」的切面，一开始用 `@AfterReturning` 想把返回值塞进
> `Result<T>`，写完发现一点效果没有、也不报错。落点：**`@AfterReturning` 是「看一眼」，
> 要改结果就得用 `@Around`；同理，想吞异常也只有 `@Around` 一条路。**

---

### 15. 不用 `@Aspect` 能不能做 AOP？那注解到底替你做了什么？

**我的回答（自己的话）：**

**能，三行就够；注解替我做的是「选谁」，不是「怎么套」。**

```java
ProxyFactory pf = new ProxyFactory(target);
pf.addAdvisor(new DefaultPointcutAdvisor(pointcut, interceptor));
Object proxy = pf.getProxy();
```

实测：目标对象在 `main` 里 `new` 的，没有 `ApplicationContext`、没 `refresh`、没后处理器，
`place()` 调一次切面进 **1** 次，`AopUtils.isAopProxy(proxy)` 为 true、对原始对象为 false。
所以容器**不是造代理的必要条件**。

**注解多做的三件事**（全在「谁被选中」这一侧）：

| 注解替你做的 | 裸 API 里对应的位置 |
| :--- | :--- |
| 扫包：谁身上有切面 | `findCandidateAdvisors` |
| 排序：`@Order` 生效 | `AbstractAdvisorAutoProxyCreator:154 sortAdvisors` |
| 选 Bean：谁该被包 | `wrapIfNecessary:328` 里 advisors 为空就原样返回 |

而「套」这个动作本身没有任何第二种写法 —— `AbstractAutoProxyCreator.createProxy:443`：

```java
ProxyFactory proxyFactory = new ProxyFactory();
proxyFactory.copyFrom(this);
proxyFactory.setTargetSource(targetSource);
proxyFactory.addAdvisors(advisors);
```

**两个容易讲错的细节：**

1. **`addAdvice(x)` 不是另一种机制**，它就是 `addAdvisor(new DefaultPointcutAdvisor(x))`
   （`AdvisedSupport:377` → `:398`），默认切点 `Pointcut.TRUE`。所谓「全局增强」= 切点恒真。
2. **`setOrder()` 在裸 `ProxyFactory` 里不起作用。** 实测先加 `order=2` 再加 `order=1`，
   打印顺序仍是「先加的在外层」。排序不在链里做，在容器建代理之前做。
   所以「`@Order` 不生效」先问：这个 advisor 是不是绕开了自动代理？

**面试官可能追问：**

- 「那手工代理的对象里 `@Autowired` 有值吗？」——没有。实测 `repo=null`，
  而容器里的同一个类是 `repo=jdbc`。**代理只加拦截，注入是 `populateBean` 的活**（W05 Day 2）。
  这也是「单测里 mock 了仓储、跑起来还是 NPE」的来历。
- 「什么时候会手工用 `ProxyFactory`？」——需要「只包某一个对象」而不想进容器的场景：
  给第三方 SDK 的对象加埋点、给已有实例套重试/限流、写框架扩展点。Spring 自己也这么干（`ProxyFactoryBean`）。

**项目里的实际案例：**

> 讲稿模板：做过一个「给外部 HTTP 客户端统一加重试」的功能，客户端实例是 SDK 内部 `new` 的、
> 拿不到 Bean 定义。落点：**用 `ProxyFactory` 手工包一层 `MethodInterceptor`，
> 比改成 Spring Bean 侵入性小得多；代价是拿不到 `@Autowired`，依赖得手动 set 进去。**

---

### 16. 自定义切点为什么「每调一次都重新匹配」？切面不生效有哪几层原因？

**我的回答（自己的话）：**

**因为 `isRuntime()` 返回了 `true`。它决定这份判断能不能缓存。**

切点 = `ClassFilter` + `MethodMatcher`。手写一个 matcher 只看方法名时：

```java
public boolean matches(Method m, Class<?> targetClass) { return m.getName().startsWith("query"); }
public boolean isRuntime() { return false; }          // ← 能不能缓存就看这一行
```

实测两组数字（同一套脚手架）：

| 版本 | 一次调用里静态 `matches` | 三参 `matches` | 1000 次调用 |
| :--- | ---: | ---: | :--- |
| `isRuntime = false` | 4（四个方法各一次） | **0** | 静态 **1** 次 / 三参 **0** 次 |
| `isRuntime = true` | 1 | 每调一次问一次 | 静态 **1** 次 / 三参 **1000** 次 |

- `isRuntime()` 为 false 时，**三参 `matches` 永远不会被调用** —— `MethodMatcher` 接口注释原文；
- 静态结果进 `AdvisedSupport:467` 的 `methodCache`（key = `MethodCacheKey(method)`），所以只算一次；
- 动态判断没人能替它缓存，每次都在 `ReflectiveMethodInvocation:168` 现算。

这就是「能写 `execution` 就别写 `args`」的量化版：`args()` / `@args` 会把切点变成运行时切点
（`AspectJExpressionPointcut.isRuntime:353`），1 vs 1000 的差距。

**「切面配了但一个方法都没拦到」有三层原因，全都不报错：**

| 层 | 现象 | 依据 |
| :--- | :--- | :--- |
| 1. `ClassFilter` 说 false | 连 `MethodMatcher` 都不问（静态计数 0） | `DefaultAdvisorChainFactory:66` 短路 |
| 2. 静态 `matches` 说 false | 命中 0，安静 | 切点只是一个 boolean |
| 3. 静态 true、动态每次 false | 命中 0，但看起来配对了 | 实参不满足条件 |

**面试官可能追问：**

- 「动态匹配有什么是静态做不到的？」——按实参决定拦不拦。实测同一个 `update(String)`：
  `"x"` 不进切面、`"select * from orders"` 进。这是 `args(...)` 的能力来源。
- 「那什么时候必须用动态？」——要看实参内容（如「只拦 id 为负数的调用」「只拦 payload 超过 1 KB 的请求」），
  切点表达式做不到，只能自己写 `MethodMatcher`。
- 「自定义 matcher 有什么坑？」——很多人为了让三参 `matches` 能被调到，直接把 `isRuntime()` 写成 `true`，
  于是永久丢掉缓存。**只有真的要看实参时才返回 true。**

**项目里的实际案例：**

> 讲稿模板：做过「只对带幂等键的请求加去重」的切面，切点表达式表达不了「某个参数非空」，
> 就手写了 `MethodMatcher`。落点：**静态部分筛方法（`isRuntime=false`）+ 动态部分判参数
> （只在必要时才开 `isRuntime`）**，这样命中率不掉、开销也可控。

---

### 17. `@Transactional` 在哪些情况下会失效？为什么必须分两层回答？

**我的回答（自己的话）：**

先分层，否则永远答不全 —— 一层是「拦截器根本没进」，一层是「进去了但规则不认」。

**第一层：代理层（拦截器没进，事务根本没开）**

| 形态 | 长什么样 | 为什么 0 次 |
| :--- | :--- | :--- |
| 自调用 | `place()` 里写 `this.pay()` | 编译成 `invokevirtual OrderImpl.pay`，直连真身，代理不参与 |
| 方法不在接口里 | `refund()` 只写在实现类 | JDK 代理造的类里没有这个方法，`(OrderImpl) proxy` 直接 CCE |
| `final` 方法 | `public final String audit()` | CGLIB 生成子类也覆写不了；**启动、调用都不报错** |

实测（`w06-spring-aop/day4/TxShape.java`，用一个只 `count++` 的 `MethodInterceptor` 替身）：
三种形态被拦 **0** 次，各自配的 `pay()` 对照 **1** 次。0 次没有对照就不算证据 ——
它可能只是「代理压根没生效」，那是第四种故障。

**第二层：事务管理器层（拦截器进了，但规则不认）**

- `rollbackFor` 没配，抛了受检异常 → 默认只回滚 `RuntimeException` / `Error`；
- 方法不是 `public`（Spring 5 的 `AbstractFallbackTransactionAttributeSource` 会忽略）；
- 事务上下文不跨线程：`@Async` / 线程池里 `TransactionSynchronizationManager` 是空的（`ThreadLocal`）。

**为什么这两个层次必须分开：**

排查顺序反了会白花时间。听到「事务没生效」，先问一句**拦截器进了吗**（打个断点、加个日志、数一次计数），
没进就别去调传播行为 —— 那是 `final` 或 `this` 的问题，改配置一辈子也修不好。

**面试官可能追问：**

- 「怎么验证拦截器进没进？」——最小成本：给方法加一句日志，或在切面上数一次计数。
  比读一百行配置快。
- 「为什么 Spring Boot 2.x 把 `proxyTargetClass` 默认改成 true？」——除了「按实现类注入」还能用，
  顺带让「接口外的方法」还有条活路（形态 2）。但 `final` 仍然没救。
- 「`this` 调用怎么修最干净？」——拆到另一个 Bean。注入自己（`@Lazy`）和 `AopContext` 都要
  额外记住一件事（三层代理 / `exposeProxy` + 同线程），只有拆 Bean 不需要记。

**项目里的实际案例：**

> 讲稿模板：之前有个「下单后发积分」的方法，`@Transactional` 写在私有方法上，
> 外层 public 方法直接 `this.addPoints()` —— 两个错叠在一起（非 public + 自调用）。
> 落点：**先确认代理有没有穿进去，再谈回滚规则**；修法是把发积分拆成独立 Bean。

---

### 18. 「这周学会了」和「写了 43 条断言」，差别在哪？

**我的回答（自己的话）：**

差别在**会不会过期**。

写总结证明的是「今天讲得出」；写断言证明的是「换个版本它自己会报错」。
AOP 这周最值钱的结论全是**具体数字**：`within(Shop)` 命中 6、矩阵 1/1/6/8/0/4/5/1、
`isRuntime` 的 1 vs 1000、`this` 1 次 / `self` 2 次。
这些数字一旦变了，说明 Spring 换了行为 —— 而你不会去重读一遍笔记。

**三条写断言的纪律（都是真栽过的）：**

| 纪律 | 为什么 |
| :--- | :--- |
| 不断言会抖的值 | `$ProxyN` 编号、`$$<hash>`、时间戳、线程数、耗时 —— 只进「实测值」，不进期望值 |
| 每个 0 次配一个 1 次对照 | 否则分不清「切点没命中」和「代理没生效」 |
| 静态字段先归零 | `TraceAspect.BEFORE` / `Built.CONSTRUCTED` 是进程级的，不归零就替上一段付账 |

**一个具体收获：断言会替你抓「知道但没真懂」。**

写顺序那组断言时，配置里明明是 `@Bean public LedgerImpl ledger()`，结果第一行就抛
`NoSuchBeanDefinitionException` —— 因为 Bean 一旦被 JDK 代理，对外的类型就只剩接口列表，
`getBean(实现类.class)` 连候选都算不上。这条我在 W05 见过一次，靠读输出发现的；
这次是**断言替我发现的**。这就是「知道」和「写进断言」的距离。

**面试官可能追问：**

- 「单测和这个封板自检有什么区别？」——自检不 mock 任何东西，它就是跑真容器 + 真代理，
  所以它抓到的是「框架行为变了」，单测抓到的是「我的逻辑变了」。两者不替代。
- 「断言太多了维护不过来怎么办？」——只钉**会过期**的结论（数字、类型关系），
  不钉**不会过期**的（返回值文案、日志格式）。43 条里真正脆的不到 10 条。

**项目里的实际案例：**

> 讲稿模板：给核心链路写过一组「启动自检」——不是单测，是应用启动后跑一遍关键假设
> （缓存是否预热、下游超时是否配了、线程池是否被 `Executors` 默认值兜住）。
> 落点：**把「口头结论」变成「跑一次就知道」的东西**，成本一次性，收益是每次上线。

---

### 19. 加了 `@Transactional`、也抛了异常，为什么数据还在？——「第二层」的实证

**我的回答（自己的话）：**

因为「抛了异常」和「回滚」之间还隔着一个判断，而那个判断的默认答案是**否**。

`TransactionAspectSupport` 里只有一句判断（`:670`）：

```java
if (txInfo.transactionAttribute != null && txInfo.transactionAttribute.rollbackOn(ex)) { rollback }
else { commit }   // :684-689，注释原文：We don't roll back on this exception.
```

而 `rollbackOn` 的默认实现只有一行（`DefaultTransactionAttribute:186`）：

```java
return (ex instanceof RuntimeException || ex instanceof Error);
```

所以这是**主动提交**，不是忽略。实测（`w07/day1/TxShapeRecheck` S4：抛 `IOException`）：

```text
进入时 isActualTransactionActive = true      ← 事务真的开了，别怀疑代理
ask=1 begin=1 commit=1 rollback=0            ← commit=1
行数 2 -> 3                                  ← 脏数据留下了
```

同一个类里 S5 加上 `@Transactional(rollbackFor = Exception.class)`，就变成 `commit=0 rollback=1`、行数 2→2。
**同一个异常类型，只差一个属性。**

顺带一个反差：`TransactionTemplate` 对同一个 `IOException` 是**会滚**的 —— 因为模板的 catch 是
`catch (RuntimeException | Error)` + `catch (Throwable)` 两段（`:142 / :147`），
后者连受检异常也接住、先滚再包成 `UndeclaredThrowableException`。
**同一份业务代码，套模板和套注解，行为相反。**

**面试官可能追问：**

- 「那我把异常都改成 `RuntimeException` 不就完了？」——可以，但要用 `rollbackFor` 的场合通常是
  调用第三方 SDK（`IOException` / `SQLException` 是受检的），改不动别人的签名。
- 「`rollbackFor` 和 `noRollbackFor` 同时写以谁为准？」——`RuleBasedTransactionAttribute` 按顺序匹配规则，
  最后一个匹配的赢；最稳妥的写法是只写 `rollbackFor`，别自相矛盾。
- 「受检异常不回滚，那 Spring 为什么要这么设计？」——EJB 时代的历史约定：受检异常代表「可恢复的业务结果」，
  不该自动撤销；运行时异常代表「程序错了」，必须撤销。今天的项目里这条约定基本失效，所以大家一律显式写。

**项目里的实际案例：**

> 讲稿模板：对账任务里调银行 SDK 抛 `IOException`，`@Transactional` 写得很标准，就是没写 `rollbackFor`。
> 结果「本地流水已写、对账状态没更新」，第二天靠人工补。落点：**受检异常 + 默认注解 = 数据半截**，
> 修法不是加 try-catch，是加 `rollbackFor`。

---

### 20. `REQUIRED` 和 `REQUIRES_NEW` 的本质区别是什么？各自的代价？

**我的回答（自己的话）：**

一句话：**换不换连接**。

`REQUIRED` 嵌套时内层**加入**外层（`AbstractPlatformTransactionManager:467-470` 的注释原文
`regular participation in existing transaction`），所以 `ask` 两次、`begin` 一次；
`REQUIRES_NEW` 先 `suspend` 再 `startTransaction`（`:427-437`），`begin` 两次、`suspend` 一次、`resume` 一次。

三个可观察的差别（`w07/day1/Propagation`，外层一律在最后失败）：

| | `REQUIRED` | `REQUIRES_NEW` |
| :--- | :--- | :--- |
| 计数 | `begin=1 suspend=0` | `begin=2 suspend=1 resume=1` |
| 内层看到的行数 | 3（看得见外层的未提交行） | 2（**看不见**） |
| 外层回滚后库里剩什么 | `[1, 2]` 内层白干 | `[1, 2, **22**]` 内层保留 |

时间线上的顺序也很清楚：`begin#1 → suspend#1 → begin#2 → commit#1 → resume#1 → rollback#1`。
**挂起夹在两个 begin 之间**，这就是「先把你摘下来、再开新的」的全部含义。

代价：`REQUIRES_NEW` 要多占**一条连接**。高并发下「内层都开新事务」很容易把连接池吃干，
而且它和外层不是原子关系 —— 外层失败时内层已经提交，**补偿只能靠业务**。

还有一个坑：内层 `REQUIRED` 抛异常、外层 `catch` 住了，也救不回来。
内层是参与型，没资格自己回滚，只能 `doSetRollbackOnly` 打标记（`:839-845`）；
外层提交时才发现标记还在，抛 `UnexpectedRollbackException`（`:867-873`）。
实测库里 `[1, 2]` —— **包括 catch 之后插的那行也没了**。

**面试官可能追问：**

- 「那想让外层真的能吞掉内层的失败怎么办？」——内层改 `REQUIRES_NEW`，这是唯一能「局部失败、整体继续」的写法。
- 「日志『回滚成功』但数据没回滚，可能是什么？」——外层是参与型，它只打了标记；
  真正回滚发生在外层，或者压根没发生（外层不是 `REQUIRED` 而是 `NOT_SUPPORTED`，那就谁都不管）。
- 「`NESTED` 呢？」——savepoint，一个事务里回滚一部分；只能用于 `DataSourceTransactionManager`（`nestedTransactionAllowed`），
  且内层回滚后外层还能继续。和 `REQUIRES_NEW` 的区别是「同一个事务」 vs 「两个事务」。

**项目里的实际案例：**

> 讲稿模板：下单要「扣库存 + 记流水 + 发 MQ」。发 MQ 用的是 `REQUIRES_NEW`，
> 结果扣库存失败时 MQ 已经发出去了，下游按消息建了单。落点：**别用 `REQUIRES_NEW` 绕过原子性**，
> 要可靠消息就上本地消息表 / 事务消息，而不是「先发出去再说」。

---

### 21. `final` 方法上写 `@Transactional` 会怎样？为什么可能不只是「失效」？

**我的回答（自己的话）：**

两层答案。

**第一层（已知）：不生效，而且不报错。** CGLIB 造的是子类，覆写不了 `final`，拦截器根本没机会进。
实测 `ask=0 begin=0`，脏数据留下 —— 和自调用、接口外方法长得一模一样。

**第二层（少见）：它跑在代理的「空壳」上，读注入字段会直接崩。**
CGLIB 代理是 `Objenesis` 造出来的子类实例：**构造器没执行，字段也没从真身拷贝**。
`final` 方法不走拦截器，它的字节码**直接在代理壳上执行**，所以 `this.ds`、`this.seq` 全是 `null`。

实测两次崩（`w07/day1/TxShapeRecheck` S3 的前两版）：

```text
NullPointerException: Cannot invoke "AtomicInteger.incrementAndGet()" because "this.seq" is null
IllegalArgumentException: No DataSource specified          ← 换成 this.ds 之后
```

所以「`final` + `@Transactional`」在真实项目里的后果可以比「事务没开」严重得多：
**调用方看到的是一个莫名其妙的 NPE，而日志里一句事务相关的提示都没有。**

反过来也有用：这条同时解释了 W06 量到的「Spring CGLIB Bean 构造器只跑 1 次」——
那次是证据的另一面（构造器不跑），这次是它的后果（字段是默认值）。

**面试官可能追问：**

- 「那 `private` 方法呢？」——和 `final` 类似但更简单：CGLIB 看不见它，JDK 代理更没有；
  而且 Spring 5 的 `AbstractFallbackTransactionAttributeSource` 会忽略非 `public` 方法，
  所以连「失效」都谈不上，是「压根没被考虑」。
- 「怎么确认一个 Bean 是 JDK 代理还是 CGLIB？」——`AopUtils.isJdkDynamicProxy` / `isCglibProxy`，
  或者看类名 `$ProxyN` vs `$$EnhancerBySpringCGLIB$$`；`Advised.getTargetSource().getTarget()` 拿真身。
- 「`@Transactional` 能标在接口上吗？」——能，但只有 JDK 代理会读；`proxyTargetClass=true` 时
  读的是实现类，接口上的注解可能被忽略。**所以别写在接口上。**

**项目里的实际案例：**

> 讲稿模板：一个 `final` 的校验方法上写了 `@Transactional(rollbackFor = Exception.class)`，
> 上线后偶发 NPE，栈里指向「取 `DataSource`」那一行，而那个字段明明构造器注入了。
> 落点：**被代理的 Bean 不要写 `final` 方法**；方法要 `final` 就把依赖改成方法参数，别读实例字段。

---

### 22. `READ_COMMITTED` 和 `REPEATABLE_READ` 的本质差别是什么？幻读到底谁挡？

**我的回答（自己的话）：**

差别只有一句话：**快照什么时候建立**。

- `READ_COMMITTED`：**每条语句**建一次快照。所以同一个事务里读两次，中间别人提交了，第二次就能看见。
- `REPEATABLE_READ`：**事务第一次读**时建一次，之后都看这一份。

实测（`w07/day2/IsolationLevels`，H2 2.2.224，两条连接）：

```text
不可重复读   RC 1000 → 555      RR 1000 → 1000
幻读         RC 2 行 → 3 行     RR 2 行 → 2 行
```

所以「RR 挡不挡幻读」这个问题，**要先问是哪个库**。
MySQL 的 RR 靠行锁 + 间隙锁，教科书那句「RR 挡不住幻读」说的是它；
H2 的 RR 走快照隔离，第一次读就把整份数据钉住，幻读顺带一起挡了。

**面试官可能追问：**

- 「那级别调高有什么代价？」—— 代价在**写**不在读。同一段「读 1000 → 别人改成 555 提交 → 我写回 1100」：
  RC 下写成功，555 被人无声覆盖（丢失更新）；RR / SER 下抛 `40001`，事务被回滚。
  所以真正的成本是「**这条写必须能重试**」，业务没重试就是把「偶发数据错」换成「偶发 500」。
- 「`SERIALIZABLE` 是不是就万无一失了？」—— 不是。实测写偏斜（两行各 100、两个事务各扣 150）
  在四个级别下最终总额都是 `-100`。它们写的是不同的行，写写冲突检测不到。
  要挡得用 `SELECT ... FOR UPDATE` 把判断依据锁住，或者在应用层加锁。
- 「`READ_UNCOMMITTED` 在生产里能用吗？」—— 一般不用。H2 上它真能读到别人未提交的值
  （读到 999，对方回滚后自己变回 1000）；很多库干脆把它降级成 RC。
  想确认，先 `setTransactionIsolation` 再 `getTransactionIsolation` 读一遍，别照文档猜。

**项目里的实际案例：**

> 讲稿模板：对账任务在一个事务里两次查同一批订单，一次算总额、一次做校验，
> 中间被别的事务改了状态，两次结果对不上，任务直接抛「数据不一致」。
> 落点：**同一事务里要求「同一份视图」，要么提到 RR，要么一次查完放内存里用** ——
> 别在同一事务里对同一份数据读两遍还指望它不变。

---

### 23. `@Transactional(isolation = ...)` 写了没生效，可能是哪几种情况？

**我的回答（自己的话）：**

四种，而且**全都不报错**，这是它最难查的地方。

1. **代理没进来**：自调用 / `final` 方法 / 方法不在接口里。这时连 `getTransaction` 都没人问
   （Day 1 的 `ask=0`），级别自然是空谈。
2. **进来了但只是参与**：外层已有事务，内层 `REQUIRED` 走参与分支
   （`AbstractPlatformTransactionManager:493` 第三个参数 `false`），不进 `doBegin`，
   没人调 `setTransactionIsolation`。实测外层默认 2，内层写 `SERIALIZABLE` 还是 2。
3. **压根没开事务**：比如 `SUPPORTS` 且外部没有事务，Spring 只留一句 warn
   （`:382`「isolation level will effectively be ignored」），然后什么都不做。
4. **默认级别不等于「设成 RC」**：`@Transactional` 不写 `isolation` 时是「不下指令」，
   连接上残留什么级别就还是什么级别（`DataSourceUtils:208` 那个 `if` 只在显式写级别时才进）。

生效的那条路是这样走的（`w07/day2/IsolationWiring`，数值 1=RU 2=RC 4=RR 8=SER）：

```text
模板写 RR     事务前 2 → 事务内连接 4、线程变量 4 → 事务后 2
注解写 SER    事务内连接 8、线程变量 8 → 事务后 2
内层写 SER    外层 2、内层还是 2，不报错
```

**面试官可能追问：**

- 「怎么让它报错？」——`DataSourceTransactionManager.setValidateExistingTransaction(true)`，
  然后内层会抛 `IllegalTransactionStateException`。报错原文里带个 `(unknown)`：
  外层用默认级别时线程变量是 `null`（`:532-534` 写进去的就是 null），拼消息走了 null 分支。
  **在 Spring 内部，「默认级别」等于「没有值」。**
- 「那级别到底该写在哪一层？」——最外层。内层写什么都不算数，这是参与型事务的必然结果。
- 「事务结束后连接上的级别会还原吗？」——显式写了级别的会（`DataSourceUtils:246` 还原成**事务前那条连接的值**，
  不是数据库默认值）；没写的就不会。连接池场景下这就是隐患：谁把连接改脏了，下一个业务捡到脏的那条。

**项目里的实际案例：**

> 讲稿模板：批处理里为了「读得稳一点」，在 service 方法上写了 `isolation = REPEATABLE_READ`，
> 结果这段逻辑被另一个 `@Transactional` 方法调用，级别一点没变，还偶发 `40001` 报错
> —— 因为最外层是默认 RC，内层那句话被忽略，而真正提高级别的另有其人。
> 落点：**级别写在最外层入口上，并且写清楚为什么需要它**；内层写了只会给人错觉。

---

### 24. `PROPAGATION_NESTED` 是怎么实现的？和 `REQUIRES_NEW` 怎么选？

**我的回答（自己的话）：**

`NESTED` 的本质是**保存点**（savepoint），不是新事务。

- 不换连接、不 `begin`：在**已有事务的同一条连接**上执行 `Connection.setSavepoint("SAVEPOINT_1")`；
- 内层「提交」= `releaseSavepoint`，不是 `commit`；内层「回滚」= `rollback(savepoint)`，不是 `rollback()`；
- 真正落地要等外层 `commit`。

实测（`w07/day3/NestedTx`，两块电表：一层数事务管理器、一层数 JDBC）：

```text
S1 NESTED inner-fail（内层炸、外层 catch 住继续）
  begin=1  commit=1  rollback=0
  setSavepoint=1  rollback(sp)=1  release=1  commit=1
  库里 [1, 2, 11, 12]      <- 内层那行 22 没了，外层两行都在

S3 同场景换 REQUIRES_NEW
  begin=2  suspend=1  resume=1  rollback=1
  库里 [1, 2, 11, 12]      <- 结果一样，但多开了一个事务、多占了一条连接
```

所以选型只有两个问题：**内层要不要看见外层的未提交数据**（要就 `NESTED`），
**内层要不要独立提交**（要就 `REQUIRES_NEW`）。

**面试官可能追问：**

- 「为什么 `NESTED` 内层失败，外层还能正常提交？」——回滚走的是保存点分支
  （`AbstractPlatformTransactionManager:826`），分支里直接 `return`，**不会执行 `:845` 的
  `doSetRollbackOnly`**，共享事务上没挂 rollback-only 标记；换成 `REQUIRED` 就挂上了，
  外层 catch 住也照样 `UnexpectedRollbackException`。
- 「什么情况下 `NESTED` 是白干？」——外层自己也要滚的时候。内层返回时就把保存点
  `release` 掉了（`processCommit:732`），断点没了，外层 `rollback()` 一路到底。
  实测 S2：内层成功了，库里照样 `[1, 2]`。
- 「`NESTED` 有什么前提？」——连接必须支持保存点（JDBC 3.0），并且事务管理器的
  `nestedTransactionAllowed` 得是 `true`。注意这个开关**抽象基类默认 false、`DataSourceTransactionManager`
  构造器里改成了 true**（`:120` vs `:136`），别只看父类。
- 「开销上差多少？」——`NESTED` 多一次 `setSavepoint` + 一次 `release`，不占新连接；
  `REQUIRES_NEW` 要挂起外层、开新事务、可能要新连接。高并发下后者是连接池杀手。

**项目里的实际案例：**

> 讲稿模板：下单主流程里要「送优惠券」，券服务偶发超时。一开始用默认 `REQUIRED`，
> 券一超时整个订单回滚，用户看到的是「下单失败」；改成 `NESTED` 之后，券失败只丢券那几行，
> 订单照常提交、日志里记一条「发券失败待补」。
> 落点：**「子步骤失败不该拖垮主流程」用 `NESTED`；「子步骤必须留痕、绝不能回滚」用 `REQUIRES_NEW`。**
> 两者别混：前者外层一滚它也白干，后者才真的独立。

---

### 25. `MANDATORY` / `NEVER` / `NOT_SUPPORTED` / `SUPPORTS` 各是什么？哪个最危险？

**我的回答（自己的话）：**

这四个都是「不主动开事务」的传播，区别在**遇到已有事务时的态度**：

| 传播 | 没有外层事务时 | 已有外层事务时 |
| :--- | :--- | :--- |
| `MANDATORY` | **抛异常**（必须有事务） | 加入 |
| `NEVER` | 正常执行（不加事务） | **抛异常**（必须没有事务） |
| `NOT_SUPPORTED` | 正常执行 | **挂起外层**，自己不带事务跑 |
| `SUPPORTS` | 正常执行 | 加入 |

报错原文（实测，`w07/day3/NestedTx` S6a / S6b）：

```text
MANDATORY 无外层：IllegalTransactionStateException: No existing transaction found for
                  transaction marked with propagation 'mandatory'
NEVER 有外层：    IllegalTransactionStateException: Existing transaction found for
                  transaction marked with propagation 'never'
```

**最危险的是 `NOT_SUPPORTED`**，因为它**不报错**。它把外层事务挂起，用一条 `autocommit=true`
的连接执行，所以内层写的东西当场落地，外层回滚也带不走。实测 S6c：内层插的 46 留下了，
`commit` 计数却是 **0**（autocommit 下每条语句自己就是一个事务，没有显式 `commit()` 调用）。

**面试官可能追问：**

- 「`MANDATORY` 有什么用？」——语义断言。比如「这个方法必须挂在调用方的事务里，单独调就是 bug」，
  用它比写注释强，至少会炸。
- 「`NEVER` 和 `NOT_SUPPORTED` 都是「不要事务」，差在哪？」——`NEVER` 是**拒绝**（有事务就抛），
  `NOT_SUPPORTED` 是**暂停**（有事务就挂起，继续跑）。前者能立刻暴露问题，后者会默默放行。
- 「那 `SUPPORTS` 呢？」——「有就加入、没有就算」。适合只读查询：调用方有事务就跟着走，
  没有也不额外开一个。
- 「`NOT_SUPPORTED` 一般什么时候用？」——极少数场景，比如「写审计日志不希望被业务事务回滚带走」。
  但真要做到这点，用 `REQUIRES_NEW` 更直白；`NOT_SUPPORTED` 得到的是「没有事务保护的写」，
  很容易在出问题时才发现数据已经落了库。

**项目里的实际案例：**

> 讲稿模板：一个「发短信通知」的方法为了不影响主流程，标了 `NOT_SUPPORTED`。
> 上线后主流程回滚，通知短信却已经发出去了，还写了一条「已通知」的记录留在库里，
> 对账时被当成「已处理」。后来改成 `REQUIRES_NEW` + 明确的「通知中/已通知」状态机。
> 落点：**要让一段逻辑不受回滚影响，用 `REQUIRES_NEW` 明确表达意图；
> `NOT_SUPPORTED` 只说明「这里没有事务」，不说明「这里的写要保留」。**

### 26. `@Transactional` 写在接口方法上、父类方法上、类上，到底哪一层算数？

**一句话：先看方法、再看「方法声明所在的那个类」；而「看方法」这件事本身会顺着重写链和接口往上爬。**

查找实现在 `AbstractFallbackTransactionAttributeSource.computeTransactionAttribute`（`:165-201`），四步：

```text
第 0 步  allowPublicMethodsOnly() && !public  ->  直接 null
第 1 步  specificMethod = AopUtils.getMostSpecificMethod(method, targetClass)
第 2 步  找 specificMethod 上的注解
第 3 步  找 specificMethod.getDeclaringClass() 上的注解
第 4 步  仅当 specificMethod != method：再找原方法、原方法的声明类
```

**关键在「第 2 步的找不是单点查找」。** `findTransactionAttribute(method)` 走的是 Spring 的 find 语义
（`AnnotationsScanner:238-252` 调 `processMethodHierarchy(..., includeInterfaces=true)`），
会顺着**重写的父类方法**和**实现的接口方法**逐层找。所以：

| 摆法 | 实测结果（Spring 5.3.39） |
| :--- | :--- |
| 只有方法上有 | `REQUIRED` |
| 只有类上有 | `REQUIRED` |
| 类上只读 + 方法上默认 | `REQUIRED / ro=false`（方法赢） |
| 接口方法有、实现类没有（JDK / CGLIB 都试了） | `REQUIRED`，运行时 `begin=1` |
| 接口方法默认 + 实现类类级只读 | `REQUIRED / ro=false`（接口方法赢） |
| 父类方法有 + 子类重写无注解 | `REQUIRED`，运行时 `begin=1` |
| **类级注解写在子类 + 方法继承自父类** | **`null`，容器里连代理都不造** |

**所以两句流行说法要改：**

- 「`@Transactional` 必须写在实现类上」——不成立，写接口方法上一样生效（JDK 和 CGLIB 都读得到）。
  建议写实现类，但理由是可读性，不是「不写就不生效」。
- 「子类重写之后父类的注解失效」——也不成立（实测 `begin=1`）。

**真正会丢的只有一个组合**：类级注解写在**子类**、方法却**继承自父类**。
因为第 3 步问的是 `specificMethod.getDeclaringClass()` —— 方法声明在父类，问的就是父类，
子类那个注解从头到尾没被问过。

**面试官可能追问：**

- 「那非 public 方法呢？」——默认一票否决。`publicMethodsOnly` 默认 `true`
  （`AnnotationTransactionAttributeSource:79-80`），而且 5.3 这个类**没有 setter**，只能换构造器。
  注解驱动下那个属性源是框架自己 new 的，业务里改不了 —— 所以 protected 方法上的注解实际上就是废的。
- 「关掉开关之后 private 方法能生效吗？」——属性源能查出来，但代理拦不到（CGLIB 也不拦 private）。
  **「查得出来」和「拦得到」是两层事。**
- 「怎么快速判断事务没生效是哪一类？」——先看 Bean 是不是代理：属性一条都没读出来时，
  后处理器根本不会造代理（实测取出来的是真身，`begin=0`）。有代理但 `ask=0`，才是自调用 / final。

**落点：** 排查「事务没生效」，顺序是 **Bean 是不是代理 → 方法是不是 public → 异常类型认不认**，
不要一上来就怀疑数据库。

### 27. `@Transactional(readOnly = true)` 能防住写吗？

**不能当权限用，它只是往连接上下发一个提示。**

Spring 在 `DataSourceUtils.prepareConnectionForTransaction`（`:185-190`）里，如果属性是只读，
就调一次 `con.setReadOnly(true)`；事务收尾再还原成 `false`（`:250-254`）。
我们给连接包了一层电表，把调用序列记下来，实测是：

```text
setReadOnly(true) -> setAutoCommit(false) -> setAutoCommit(true) -> setReadOnly(false)
```

**指令确实发出去了**（第一项）。但：

- 方法体里读 `conn.isReadOnly()` 还是 `false`；
- 在只读事务里插一行，**照样成功**；
- 拿一条裸连接单独试：`setReadOnly(true)` 不抛异常、`isReadOnly()` 仍为 `false`、建表插入也过。

结论：**H2 2.2.224 把 `readOnly` 当摆设**。这条不能搬到 MySQL —— MySQL 的只读事务是真会拒绝写的。

**面试官可能追问：**

- 「那 `readOnly = true` 还有什么用？」——给 ORM / 连接池一个提示：可以做只读路由（读写分离）、
  可以跳过脏检查（Hibernate 的 `FlushMode.MANUAL`）。**性能上的收益是真的，安全上的收益是假的。**
- 「怎么确认它到底有没有生效？」——别只看 `isReadOnly()` 的返回值。
  要分开验两件事：Spring 有没有下发（装电表数 `setReadOnly` 调用）、数据库认不认（裸连接上试一次写）。
  这两个混在一起，就会得出「Spring 没设置」这种错误结论。

**落点：** 「只读」在不同数据库上语义不同，**凡是涉及只读、隔离、锁的结论，都必须带库名和版本**。
### 28. 线上说「事务没生效」，5 分钟内怎么定位到是哪一段断的？

**一句话：这条链只有四段，按「引用是不是代理 → 属性读没读出来 → 异常认不认 → 滚的时候换不换连接」顺着查，每段都有可观察的读数。**

| 段 | 断掉的样子 | 怎么确认（不用改代码） |
| :--- | :--- | :--- |
| ① 引用不是代理 | 自调用 `this.xxx()`、方法非 public、`final` 方法 | 断点里看 `AopUtils.isAopProxy(bean)`；自调用那层 `ask=0` |
| ② 属性一条没读出来 | 类级注解写在子类、方法继承自父类 | 容器里那个 Bean **根本不是代理**（`begin=0`，数据 autocommit 当场落地） |
| ③ 进了但不滚 | 受检异常 + 默认注解 | `begin=1 commit=1`，日志一切正常，数据却在库里 |
| ④ 滚不到对方 | 传播选错（内层 `REQUIRED` 想独立） | 内层失败后外层提交抛 `UnexpectedRollbackException`；或内层改动被外层带走 |

三段最容易误判的地方：

1. **「有代理」不等于「事务生效」**。`final` 方法能在代理对象上被调用，但走不到拦截器；
   更狠的是 CGLIB 下它跑在 Objenesis 造的**空壳**上，读注入字段直接
   `IllegalArgumentException: No DataSource specified`。
2. **「没报错」不等于「提交了」**。`NOT_SUPPORTED` 不报错，用 autocommit 连接跑，
   `commit` 计数是 0，数据却当场落地（实测库里多出 46）。
3. **「catch 住了」不等于「能继续」**。参与型内层失败会挂 rollback-only 标记，
   外层 catch 住也改不了，提交那一刻才炸。

**面试官可能追问：**

- 「没有电表怎么判断？」——看三样：Bean 是不是代理、异常类型、库里有没有那行。
  电表只是把「猜」变成「数」，线上拿不到电表时，这三样仍然是唯一可靠的证据。
- 「为什么先看代理，不先看数据库？」——数据库只会执行收到的 SQL。事务边界错了，
  语句本身完全正确，日志里也一切正常，所以从数据库那头查起一定查不到。

**落点：** 事务问题的排查顺序是固定的：**引用 → 属性 → 异常 → 传播**。
顺序反了，就会在「数据库是不是没提交」上浪费半天。

### 29. 你怎么证明「`NESTED` 没换连接」这种结论，而不是背下来的？

**一句话：装电表。给事务管理器和连接各装一块，数物理动作，再看两个读数对不对得上。**

`NESTED` 这个例子特别典型，因为它**在管理器那层几乎没有痕迹**：

```text
                  begin  commit  rollback  suspend   setSavepoint  release  rollback(sp)   库里 id
NESTED 内层炸          1       1         0        0             1        1             1   [1,2,11,12]
REQUIRES_NEW 同场景    2       1         1        1             0        0             0   [1,2,11,12]
```

两行**最终数据完全一样**，只有读数不同。所以「结果对不对」根本分辨不出这两种传播 ——
必须看 `begin` 是 1 还是 2、`suspend` 有没有、JDBC 层有没有保存点。

三块电表的落点：

- `CountingTxManager`：覆写 `doGetTransaction` / `doBegin` / `doCommit` / `doRollback` / `doSuspend` / `doResume`。
  **注意 `getTransaction` / `commit` / `rollback` 是 final，覆写不了** —— Spring 不让人在这三个入口做手脚。
- `SavepointMeter`：把 `DataSource` 包一层，数 `setSavepoint` / `releaseSavepoint` / `rollback(Savepoint)`。
- `RoMeter`：数 `setReadOnly` / `setAutoCommit` 的调用序列，用来分清「没下发」和「下发了库不认」。

最后把结论写成断言（`BoardCheck` 60 条，跑一遍 `exit=0`），换 Spring 版本时它会替你报警。

**面试官可能追问：**

- 「你自己写的电表会不会骗人？」——会，这一周就栽了两次：一次是抄结果时漏了 `suspend` 字段，
  一次是拿 `List.contains` 当子串搜索。两次都伪装成「结论不成立」。
  **所以断言红了先怀疑断言，再怀疑结论。**
- 「为什么不直接看日志？」——日志是自述。`begin=1 commit=1` 这种读数才是物理动作的次数；
  日志里写「事务已回滚」，跟真的 `rollback()` 调没调用是两件事。

**落点：** 能背出结论不算会；能说出「这个结论用哪块表、哪两个读数证出来的」才算。
凡是「换不换连接」「滚到哪一层」这类问题，答案都在计数器的差值里。

---

### 30. `@Async` 不生效有几种情况？线上怎么一眼判断是哪一种？

**我的回答（自己的话）：**

先给判据，再说形态 —— 因为「异步没生效」最坑的地方就是**症状一样、断点不同**。

**三个判据，缺一个就可能得出反向结论：**

| 判据 | 怎么看 | 能测出什么 |
| :--- | :--- | :--- |
| 引用是不是代理 | `AopUtils.isAopProxy(bean)` | 容器有没有装后处理器 |
| 调用方多久拿到控制权 | `callMs`：≈0 还是 ≈300 | 活有没有被交出去 |
| 方法体在哪个线程 | 方法体里 `Thread.currentThread().getName()` | **唯一不会说谎的判据** |

**三种形态（实测，`w08/day1/AsyncShapes`）：**

```text
case          proxy    callMs   done?   方法体线程                判定
A no-enable   false    322      true    main                      同步跑完（没换线程）
B external    true     0        false   SimpleAsyncTaskExecutor-2 真异步（换了线程）
C self-call   true     314      true    main                      同步跑完（没换线程）
D final       true     1        true    main                      同步跑完（没换线程）
```

1. **容器层面**：忘写 `@EnableAsync`。注解退化成注释，`proxy=false` 是最早暴露的一格。
2. **引用层面**：`this.xxx()` 自调用。外面拿的是代理，方法体里 `AopUtils.isAopProxy(this)` 却是 `false`
   —— 同一个对象，从里面看是真身。
3. **方法层面**：`final` 方法。CGLIB 靠覆写工作，final 覆写不了，拦截器没地方挂。

第三种最容易看错：它 `callMs=1ms`、`isDone=true`，看着比真异步还干净。
原因是它跑在 Objenesis 造的空壳上，构造器没跑，`this.cost` 读到 **0**，于是「睡 0ms」冒充成「异步成功」。
**所以判据必须是线程名，不是耗时。**

**面试官可能追问：**

- 「耗时为什么不能当判据？」——三个东西都能让它变 0：空壳上的 `sleep(0)`、冷启动反而让它变大（实测第一次 105ms）、
  Windows 的 15.6ms 计时精度让 300ms 睡成 310~330。线程名不受这些影响。
- 「`@Async` 和 `@Transactional` 一起用，事务还在吗？」——**不会继承外层那个**。事务的连接挂在当前线程上，
  换线程那边 `TransactionSynchronizationManager` 是空的，等于没有事务（实测账本 `[1, 2, 201]`，
  外层回滚带不走异步写的那行）。唯一的例外是异步方法自己再标一个 `@Transactional`，
  那会在子线程里**新开一个**事务（Q33 有实测）。
- 「`void` 返回值失败了怎么办？」——异常传不回调用方，只能靠 `AsyncUncaughtExceptionHandler`
  （默认实现只打一行 error），所以关键任务别用 `void`。

**项目里的实际案例：**

> 讲稿模板：一个「发短信」的方法标了 `@Async`，压测时发现接口 RT 没降。查三件事：
> Bean 是不是代理（是）、方法是不是从同类里调的（是，`this.sendSms()`）→ 改成注入自身代理或拆到另一个 Bean，
> RT 立刻从 300ms 掉到 5ms。落点：**判断异步看线程名，看耗时会被空壳和冷启动骗。**

---

### 31. 不指定 executor 时用的是什么？为什么「配了线程池」还可能没生效？

**我的回答（自己的话）：**

默认是 `SimpleAsyncTaskExecutor`：`AsyncExecutionInterceptor:158` 在找不到执行器时直接 `new` 一个。
它的 `doExecute:244-247` 就是 `new Thread(task)` + `start()` —— **一个任务一条线程，没有池，没有上限，跑完就死**。

线程名本身就是证据：`CustomizableThreadCreator:173-174` 用的是「类短名 + 递增序号」，
所以看到 `SimpleAsyncTaskExecutor-7` 就知道是谁在干活，不用反射去偷字段。

实测（8 个任务，每个 120ms）：

| 容器里有什么 | 用到的线程 | 结束后存活 | 总耗时 |
| :--- | :--- | --: | --: |
| 没有 `TaskExecutor` | `SimpleAsyncTaskExecutor-1..8`（8 个不同线程） | 0 | 268ms |
| 一个 `ThreadPoolTaskExecutor`（2 线程 `biz-`） | `biz-1`、`biz-2` | 2 | 577ms |
| 两个 `TaskExecutor`，都没叫 `taskExecutor`、也没 `@Primary` | `SimpleAsyncTaskExecutor-1..8` | 0 | 153ms |
| 两个 + 一个 `@Primary` | `pri-1`、`pri-2` | 2 | 550ms |

第三行是重点：**配了池，不等于池被用上了。** 查找顺序写死在 `AsyncExecutionAspectSupport:227-263`：

1. `getBean(TaskExecutor.class)`（`:233`）—— 有多个候选就抛 `NoUniqueBeanDefinitionException`；
2. `getBean("taskExecutor", Executor.class)`（`:239`）—— 名字不对就再失败；
3. 都失败 → 返回 `null` → 兜底 `new SimpleAsyncTaskExecutor()`。

第 2、3 步只留一句 INFO（`:256-257`），不抛异常、功能照跑，所以线上极难发现。
更反直觉的是它看起来「更快」（153ms vs 577ms），因为压根没限流 —— **拿速度当证据会得出相反的结论**。

**面试官可能追问：**

- 「默认池和 `CompletableFuture` 的默认池差在哪？」——`CompletableFuture` 用共享的 `ForkJoinPool.commonPool()`，
  并行度是 CPU 核数 - 1，线程常驻；`@Async` 的默认恰恰相反：不共享、不池化、无上限。
  同样是「异步」，默认值一个抠一个放。
- 「不配会出什么事？」——一个万次循环就是一万条线程，轻则线程创建把 CPU 吃满，
  重则 `OutOfMemoryError: unable to create native thread`。
- 「怎么让指定的那个生效？」——`@Primary`，或者把 Bean 起名 `taskExecutor`（含别名），
  或者直接在 `@Async("名字")` 上写限定符（`determineAsyncExecutor:167-170` 会先按名字找）。

**项目里的实际案例：**

> 讲稿模板：项目里有两个 `TaskExecutor`（一个给定时任务、一个给消息推送），都没标 `@Primary`。
> 结果 `@Async` 全部回落成 `SimpleAsyncTaskExecutor`，QPS 一上来线程数飙到四位数，
> 监控上看到 `SimpleAsyncTaskExecutor-2341` 这种线程名才定位到。落点：**多执行器必须有一个 `@Primary`。**

---

### 32. 事务方法里调 `@Async`，子线程里还有事务吗？为什么会出现「回滚了但多一条数据」？

**我的回答（自己的话）：**

没有。事务的上下文是**当前线程**的四件 `ThreadLocal`：连接、事务名、`readOnly` 标记、同步器列表。
`@Async` 把方法体搬到另一条线程，那边第一次 `get()` 拿到的是初始值 `null` —— 不是被清空，是从来没设过。

**实测四个读数（`w08/day2/AsyncTx` 的 A 段）：**

| 位置 | 线程 | `active` | 事务名 | 绑定连接 |
| :--- | :--- | :--- | :--- | :--- |
| 外层事务方法 | `main` | `true` | `…OrderService.placeThenAsync` | `conn#1` |
| 异步方法体 | `async-1` | `false` | `null` | `null`（写库时自己开 `conn#2`） |

两个后果，都会在线上变成事故：

1. **看不见**：外层在 `conn#1` 上写了 101 还没提交，子线程用 `conn#2` 读出来是 `[1, 2]`。
   所以「异步里查一下刚插入的那行做后续处理」这种写法必然是空的。
2. **带不走**：子线程写 201 走的是「自己开连接 + 自动提交」，一写完就落地。
   外层再抛异常回滚，账本最后是 `[1, 2, 201]` —— 101 没了，201 还在。

**这就是「明明回滚了，库里却多一条」的真身**，不是框架 bug，是线程模型的直接结果。

**三种正确写法：**

| 接法 | 实测读数 | 适用 |
| :--- | :--- | :--- |
| 事务中间直接发 | `active=false`，begin/commit 全在 `main` | 只适合「写日志、发通知」这类丢了也无所谓的事 |
| `afterCommit` 里发 | 回调里已能读到 102，数据不可回滚 | **默认推荐**：发消息、发异步任务 |
| 异步方法自己开事务 | begin/commit 都落在 `async-1` | 异步侧要独立成事务（失败不影响别人） |

**面试官可能追问：**

- 「`afterCommit` 里 `isActualTransactionActive()` 返回什么？」——`true`。因为资源清理排在回调之后。
  单看这个布尔值会误判成「事务还开着」，得配合「已经能读到刚写的数据」一起看。
- 「为什么不能像 `SecurityContext` 那样搞个 `InheritableThreadLocal` 自动继承？」——线程池会复用线程，
  「继承」只在创建那一刻发生一次，第二次任务拿到的是上一条任务留下的脏值，比没有更危险。

**项目里的实际案例：**

> 讲稿模板：下单接口事务里发异步「发券」，压测发现订单回滚了券还在。
> 查四件事：异步里 `active`（false）、绑定连接（null）、begin 线程（main）→ 确认事务没跟过去。
> 改成 `afterCommit` 里发，问题消失。落点：**跨线程的只有消息，不跨线程的才是数据。**

---

### 33. `@Async` 和 `@Transactional` 写在同一个方法上，哪个在外层？

**我的回答（自己的话）：**

**异步在外层，事务在内层。** 所以路由是「先换线程，再开事务」，事务开在子线程里，是真的。

源码只有两行：

1. `AsyncAnnotationBeanPostProcessor` 构造器里 `setBeforeExistingAdvisors(true)`（`:91-93`）；
2. 基类据此把异步 advisor 插到链的**第 0 位**：`advised.addAdvisor(0, this.advisor)`
   （`AbstractAdvisingBeanPostProcessor:76-77`）。

**实测（C 段）：**

```text
[调用 ] 线程=main     active=false（调用方本来就没事务）
[异步 ] 线程=async-1  active=true  事务名=…AsyncWorker.ownTx 绑定=conn#5
[电表 ] begin#1 [async-1] → commit#1 [async-1]
```

三件事同时对上了：`active=true`、事务名是**被调方**那个方法、`begin`/`commit` 的线程名是 `async-1`。
如果顺序反了（事务在外、异步在内），`begin` 会出现在 `main` 上，子线程里 `active` 是 `false` ——
那就变成「事务确实没了」。

**这条结论容易背反的原因：** 大多数人记住的是「`@Async` 加 `@Transactional` 会失效」，
那说的是「外层事务不会被继承」，不是「同一个方法上的事务不开」。
两句话听着像，实测差一个 `begin` 的线程名。

**面试官可能追问：**

- 「那这个事务回滚，调用方知道吗？」——不知道。异常要么进 handler（`void`），
  要么塞进 Future（`get()` 才抛）。回滚发生了，但没有任何人收到通知。
- 「为什么不是事务在外层？」——如果事务在外层，事务会绑定在调用线程上，
  子线程执行时 `TransactionSynchronizationManager` 是空的，方法体里的 `@Transactional` 等于没有。
  框架选「异步在外」正是为了让内层的 `@Transactional` 还能生效。
- 「这个顺序能改吗？」——`setBeforeExistingAdvisors(false)` 可以改（`AbstractAdvisingBeanPostProcessor:55`），
  但 `AsyncAnnotationBeanPostProcessor` 在构造器里写死了 `true`，没有 setter 暴露出来。

**项目里的实际案例：**

> 讲稿模板：一个「异步扣库存」的方法上同时标了两个注解，同事以为事务没生效，
> 结果加了个 `TransactionTemplate` 包了一层 —— 变成两个事务，重复扣。
> 用事务电表看 `begin` 的线程名，一条就够：`begin#1 [async-1]`，本来就有事务。
> 落点：**判断事务有没有，看 begin 在哪条线程上开，别看注解有几个。**

---

### 34. 异步方法里 `ThreadLocal` 和请求上下文还在吗？用 `InheritableThreadLocal` 自动继承行不行？

**我的回答（自己的话）：**

不在。`ThreadLocal` 的语义是「每条线程一份」，新线程第一次读拿到的是**初始值 `null`** ——
不是「值被清空了」，是从来没设过。所以挂在当前线程上的东西全都会消失：
事务连接、`readonly` 标记、traceId、`SecurityContext`、`RequestContextHolder`，一个不剩。

`InheritableThreadLocal` 也不是解法。它只在**新建线程**那一刻抄一次父线程的值
（JDK `Thread.java:456-458` → `ThreadLocal.createInheritedMap`），线程池的线程是复用的，
之后再也不更新。实测三种时机：

| 时机 | 读到什么 |
| :--- | :--- |
| 先 set，再 `new Thread` | `main-v1`（建线程时抄到了） |
| 池线程先建好，之后才 set | `null`（建线程时父线程没有值） |
| 池里两次任务之间改值 | `task-1`（旧值，永远不更新） |

第三种最坑：它比 `null` 危险得多。`null` 会当场报错；脏值会安静地把 A 用户的 traceId 写进 B 用户的日志，
压测或者并发一上来才暴露。

`RequestContextHolder` 同款问题：默认那个 holder 是 `NamedThreadLocal`（`:50-51`），
只有显式 `setRequestAttributes(attrs, true)` 才走可继承的那个（`:53-54`）；
而且「池线程已经建好之后」再改也来不及。

**唯一的稳定做法是 `TaskDecorator`：**

```java
TaskDecorator carry = task -> {
    RequestAttributes captured = RequestContextHolder.getRequestAttributes(); // 提交方线程抓
    return () -> {
        RequestContextHolder.setRequestAttributes(captured);                  // 工作线程放
        try { task.run(); }
        finally { RequestContextHolder.resetRequestAttributes(); }            // 跑完清
    };
};
```

能成的原理在 `ThreadPoolTaskExecutor.initializeExecutor:252-272`：它覆写了 `execute()`，
先 `decorate(command)` 再 `super.execute(...)`；`decorate()` 是在**提交任务的那条线程**上跑的，
所以能顺手抓住提交方的上下文。顺带一条：`submit()` 最后也走 `execute()`，
所以 `@Async` 返回 `Future` 同样会被装饰。

**面试官可能追问：**

- 「为什么 `finally` 里必须清？」——线程池复用线程。不清就把这次请求的 traceId 留给下一个任务，
  正好复现上面那张表的第三行。实测不清的时候，第二个任务读到的还是第一次的值。
- 「MDC 里的 traceId 也一样吗？」——一样。Logback 的 MDC 底层也是 `ThreadLocal`（`MDCAdapter`），
  所以要么装饰器里一起搬，要么每个任务自己 `MDC.put` 一次。
- 「Spring 有没有内置的搬运工？」——没有开箱即用的。`TaskDecorator` 是给你留的钩子，
  内容得自己写，因为「哪些上下文要传」只有业务知道。

**项目里的实际案例：**

> 讲稿模板：异步导出的报表里，日志全是别人的 traceId。查出来是异步线程没有请求上下文，
> 而日志模板里 `%X{traceId}` 读到的是池线程上一单的残留。
> 加了一个 `TaskDecorator`（抓 / 放 / 清三步），问题消失。
> 落点：**上下文要么显式搬，要么就别指望 —— 靠「可继承」等于靠运气。**

---

### 35. 线上说「`@Async` 没生效」，你按什么顺序查？

**我的回答（自己的话）：**

按「代理 → 线程 → 执行器 → 业务」四步，前三步走完再谈业务。每一步都有一个不会说谎的读数：

| 步 | 看什么 | 不正常的样子 | 说明什么 |
| --: | :--- | :--- | :--- |
| 1 | `AopUtils.isAopProxy(bean)` | `false` | 容器压根没装后处理器（`@EnableAsync` 没写 / 写在了不生效的配置上） |
| 2 | 方法体里的线程名 | 还是 `main` | 代理在，但调用进不去：`this.xxx()` 自调用，或者方法是 `final` / 非 `public` |
| 3 | 线程名前缀 | `SimpleAsyncTaskExecutor-` | 池没生效（多个 `TaskExecutor` 又没 `@Primary`、没叫 `taskExecutor`），静默回落 |
| 4 | 业务与事务 | —— | 前三步没走完，讨论「事务怎么没过去」没有意义 |

第 2 步最容易看错，因为**耗时也会骗人**：`final` 方法跑在 CGLIB 空壳上，`this.cost` 读到 0，
`sleep(0)` 立刻返回，`callMs=1`、`isDone=true`，看起来比真异步还干净。所以判据只能是线程名。

**四种形态的读数特征（实测）：**

| 形态 | `proxy` | 方法体线程 | 断在哪一层 |
| :--- | :--- | :--- | :--- |
| 没开 `@EnableAsync` | `false` | `main` | 容器 |
| 自调用 `this.fast()` | `true` | `main` | 引用 |
| `final` 方法 | `true` | `main` | 方法（覆写不了） |
| 正常外部调用 | `true` | `SimpleAsyncTaskExecutor-N` / 池线程 | —— |

**面试官可能追问：**

- 「第 3 步为什么看前缀而不是看配置？」——因为配置可能写了但没被选中。
  实测两个 `TaskExecutor`、都没叫 `taskExecutor`、也没 `@Primary` 时，8 个任务开了 8 条
  `SimpleAsyncTaskExecutor-`，配的池一次都没进，日志里只有一句 INFO。
  线程名是唯一能一眼看出「到底谁在干活」的东西。
- 「那为什么不能看总耗时？」——同一个坑：没池反而更快（8 条线程并行 153ms，2 线程池 577ms）。
  速度差的方向和「配置生效」的方向可以完全相反。
- 「怎么防回归？」——把这几条写成断言（`exit=1`）。W08 的封板自检就是这么做的：
  形态 4 条 / 执行器 4 条 / 事务 6 条 / 异常 3 条 / 上下文 3 条，共 20 条，改代码或换小版本时它会替你报警。

**项目里的实际案例：**

> 讲稿模板：同事说「加了 `@Async` 没效果」。三步走完：
> `isAopProxy=true`（说明注解被看见了）→ 线程名是 `main`（说明调用没进代理）→
> 看代码：同一个类里 `this.send()` 调的。改成注入自己 / 拆到另一个 Bean，一次就好了。
> 落点：**先证明「进没进代理」，再谈「池对不对」，最后才谈业务。**
