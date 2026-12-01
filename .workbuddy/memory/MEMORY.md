# 项目长期记忆 · E:\Notes

## 这是什么

**Java 进阶学习工程**（每天 60 分钟，8K → 25K），NoteSync 同步 GitHub，iPad 上读。

**进度制：里程碑制，不是周次制。** 唯一进度来源 `00-plan/MILESTONES.md`；`today.md` 每日时间盒（开工先看、收工覆盖、末尾写「下一个时间盒」）；`java-48week-plan.md` 降级为知识点字典；`PROGRESS.md` 只在封板时勾。

**三条规则**：① 60 分钟产出「知识点 / 代码 / 笔记」任意两样即算数，只有「没打开 IDE」才算失败；② **取消补课** —— 断档后从当天该做的那一小步接着走；③ 只细化当前与下一个里程碑。

## 当前状态（2026-12-01）

M0 封板 10-27；**M1 封板 11-20**；M2 · Spring 内核进行中：**W05 封板 11-25**，**W06 AOP 封板 11-30**（四个时间盒全完成，43 条断言 43/43），**W07 事务 Day 1 完成 12-01**。

| 周 | 状态 |
| :--- | :--- |
| W01 集合 | ✅ `MyHashMap` 对拍 20 万次 0 处不一致 |
| W02 泛型/异常/Optional/Lambda/Stream/收集器 | ✅ 封板 11-03 |
| W03 并发（4 天） | ✅ 封板 11-11 |
| W04 线程池 / CompletableFuture | ✅ 封板 11-19 |
| W05 Spring IOC/DI（5 天） | ✅ 封板 11-25 |
| W06 Spring AOP（4 天） | ✅ 封板 11-30（`day4/BoardCheck` 43 条断言） |
| W07 Spring 事务 | 🟨 Day 1 完成 12-01（8 个形态 8/8 + 传播 P1/P2/P3），`事务隔离` 待 Day 2 |

- **下一步：W07 Day 2 = 事务隔离**（H2 两条连接造脏读/不可重复读/幻读，四级别矩阵）。
- 题库：`Java基础.md` 24、`Java并发.md` 12、`Spring.md` **21**（M2 只要 6 道，已超额）。
- 已知待办：w05 的 `pom.xml` 已写但**本机没 Maven、未验证**；装 Maven 后要和 `run.sh day5.BoardCheck` 对撞。

## 目录职责

`00-plan/` 计划里程碑 ｜ `01-notes/stageX-basics/WNN-主题.md` 每周一份笔记（**实际全放在 `stage1-basics/`**）｜ `02-code/stage1-basics/wNN-topic/` 每周一个可运行工程，跨周实验放 `lab/` ｜ `03-project/` ｜ `04-interview/question-bank/` 题库 ｜ `05-resources/` cheatsheets

## 工程约定与环境

- 目录小写 ASCII `wNN-topic`；包名 `com.newt.java48.wNN`；**Maven 布局**（`src/main/java`）不挪
- 本机没 Maven/Gradle → 纯 `javac` + `run.bat` / `run.sh`；`-cp` 用 **Windows 分号**（Git Bash 里也别改冒号）
- w06 起 `run.sh` 短名**按 class 文件是否存在**在 day1..day5 里找（加新的一天不用改脚本）；全名写 `day2.AspectOrder`
- JDK 默认 17（也有 1.8/23/25）；中文输出要 `-encoding UTF-8` + `-Dfile.encoding=UTF-8`
- Bash 工具 PATH 可能损坏：先 `export PATH="/c/Program Files/Java/jdk-17/bin:$PATH"`
- PowerShell 不回显 stdout → 写临时文件再 Read；读 JDK 源码 `jar xf src.zip java.base/java/util/X.java`
- javac 中文报错在 Git Bash 是 GBK 乱码 → 加 `-J-Duser.language=en -J-Duser.country=US`；`compile-errors/` 注释必须英文
- 加了新文件后**必须刷新 `sources.txt`**，否则 `ClassNotFoundException`
- 笔记骨架：知识点 / 核心问题 / 代码·实验 / 踩坑 / 面试 / 一句话总结 / 打卡。**「核心问题」「一句话总结」默认留空给学员**，答案写文末「参考要点」

## 依赖 / jar 备忘

- w05、w06 的 `lib/`（8 个）：Spring **5.3.39** 的 core / beans / context / expression / aop / **spring-jcl**
  （Spring 5 自带 jcl，**不是** commons-logging）+ `javax.annotation-api-1.3.2`（JDK 11+ 无 `javax.annotation`）
  + `aspectjweaver-1.9.7`（`@Aspect` 与切点解析靠它，少了编译就死）
- **Spring 5 用 `javax.*`，Spring 6 才换 `jakarta.*`**，下错包不报错、只是注解静默不执行
- `@Configuration` 被 CGLIB 代理（`$$EnhancerBySpringCGLIB$$…`），CGLIB 在 `spring-core` 内
- **手写 CGLIB 包名是 `org.springframework.cglib`**（Spring 5 重打包），不是 `net.sf.cglib`
- **W07 的 `lib/`（11 个）**：上面前 8 个原样 + `spring-tx-5.3.39`（333,512 B）+ `spring-jdbc-5.3.39`
  （428,714 B）+ `h2-2.2.224`（2,614,933 B）。**没有 H2 就只能验「拦截器进没进」，验不了「回滚」**
- H2 用 `jdbc:h2:mem:txdb;DB_CLOSE_DELAY=-1`；`DriverManagerDataSource` 每次 `getConnection()` 新开连接
  —— 这是「旁观者看不到未提交数据」的前提；反过来 `DataSourceUtils.getConnection()` 拿到的是事务里那条，会骗人

## 讲课最值钱的实测结论

**集合**：「链表 8 转红黑树」缺两前提 —— 容量 ≥ 64 且 key 可比较；key 不可比较时 JDK 比手写链表慢 6.7 倍。

**W02（泛型/异常/Stream）**：擦除擦实参留声明（实参藏在子类 `Signature`）；CCE 抛在 `get` 不在 `add`；`new RuntimeException(e)` 是切栈不是丢栈，**`finally` 里的 `return` 才真把异常变没**（447 → 31 ns）；
`Predicate` 的 `or().and()` 是左结合 `(a||b)&&c`（不报错只少数据）；`toMap` 走 `merge`（value 不许 null）；「不可变」≠「不许 null」；`count()` 跳过整条管道连 `peek` 一起。

**W03 并发**：`count++` 四条字节码，窗口在 `iadd`→`putfield`；volatile 与普通自增**指令相同**，差别只在 `ACC_VOLATILE`；
三种写法三把锁，证据用 `holdsLock` + **排队时长**；**`synchronized(new Object())` 比真锁快 7 倍且丢 284 万**（「加锁反而更快」几乎一定是锁没生效）；
`tryLock` 不加退避会活锁；**DCL 的坑是「引用先于构造发布」**（x86 测不出来）；手写 AQS：**「park 返回 ≠ 拿到锁」**（200 万次里 87500 次），慢的是挂起（≈4.2 µs）；公平锁换的是**上界**。

**W04（线程池 / CF）**：顺序 **核心 → 队列 → 非核心 → 拒绝**（线程 1→2→2→2→3→4→4）；**队列决定 max 是否生效**；
无界队列「**OOM 之前一切正常**」（第 176 个任务才炸）；**`submit` 吞异常**。
CF：默认 `commonPool`（并行度=核数-1、全 JVM 唯一，623 vs 308 ms）；`thenApply` 用错**编译通过**只得 `CF<CF<T>>`；
`allOf` 返回 **null**；**`whenComplete` 吞不掉异常**；`orTimeout` **不中断**后台任务。

**Spring IOC/DI（W05 D1）**：价值是「**3 个调用点 → 1 个装配点**」；Bean 在 `refresh()` 里造完；单例池 定义 13 / 实例 19，**原型连账都不记**；循环依赖差别只有三行顺序（582 造 → 613 暴露 → 619 灌）；**注解不是元数据是注册指令**。

**生命周期（W05 D2）**：①构造 → ②`BPP.before` → ③`@PostConstruct` → ④`afterPropertiesSet` → ⑤`initMethod` → ⑥`BPP.after`；销毁 ⑦`@PreDestroy` → ⑧`destroy` → ⑨`destroyMethod`；
**`@PostConstruct` 是后处理器调的**，属性注入**没有回调**；销毁逆序且依赖方先死；**prototype 销毁 0 次**；
BPP 计数：正常 Bean **2/2**、同批 BPP 与提前创建 **0/0**；提前创建 → `not eligible for auto-proxying` = **代理套不上 = 事务/异步必然失效**。

**作用域（W05 D3）**：`singleton`/`prototype` **不在 `scopes` 表里**；判据：singleton 是·是·`1+1`、prototype 否·否·`0+0`；
`request` 报 `No Scope registered`，**refresh 不报、getBean 才报**；`@Scope(proxyMode)` 是**把解析推迟到调用时**（`1/1/1` → `2/3/4`）；`ctx.close()` **只销毁单例**。

**注入取舍（W05 D4）**：判定链 **`@Qualifier` → `@Primary` → `@Priority` → 名字 → `resolveNotUnique`**；
**`@Autowired` 不纯按类型**（多候选按**字段名**回退，`@Primary` 在名字之前）；`@Resource` 默认名 = 字段名，**点名时不查类型**；
`Map` **不排序**；**集合不是兜底**：`required=true` 零候选照样抛、`required=false` 给 **null**；注入失败死在 **`refresh()`**。

**W05 封板（D5）**：23 条断言全绿；属性注入位置**钉死**（`ctor → inject → bpp.before → @PostConstruct`）；两种注解「内层一样、外层不同」（713 vs 332）。

**Spring AOP（W06 D1–D2）**：代理在 `wrapIfNecessary:328` 套上，选型 `isProxyTargetClass() || hasNoUserSuppliedProxyInterfaces()`（`:58`）；
`this.xxx()` 用纯 JDK 代理就能证（业务跑 3 方法、handler 只进 1 次）；`self` 是三层，证据只能用 `TargetSource`（类名会戳穿）；
`this` 1 / `self` 2 / `currentProxy()` 2。
**`within(接口)` 命中 0 且不报错**；写宽到 `execution(* …pkg..*.*(..))` 会连 `@Configuration` 的 `@Bean` 方法都拦
（`..` 是「**零个或多个**子包」）→ 容器 `BeanCurrentlyInCreationException`，线索是栈里 `<Cfg>$$EnhancerBySpringCGLIB.shop(<generated>)`；
`@Aspect` 反而豁免（`isInfrastructureClass` 用 `isAspect`）。八种切点矩阵 **1·1·6·8·0·4·5·1**；
`args()` 看运行时实参、`execution` 看声明类型；`@AfterReturning` 换引用无效 / 改对象有效；`@AfterThrowing` 吞不掉（`:70 throw ex`）；
`returning`/`throwing` 接不住就**静默跳过**；通知抛新异常顶掉原异常且 `cause=null`·`suppressed=0`；
`@Order` 小的在外层，不写时按**注册顺序**；CGLIB 父类就是目标类、final 类 `Cannot subclass final class`、
**Spring CGLIB Bean 构造器只跑 1 次**（Objenesis `:62`）。

**手写 mini AOP（W06 D3）**：**容器不是造代理的必要条件**（`main` 里 `new` + `ProxyFactory` 就织得进去）；
`@Aspect` 的产物就是 `ProxyFactory`（`createProxy:443`），注解只多做「扫包 / 排序 / 选 Bean」；
`addAdvice(x)` = `addAdvisor(new DefaultPointcutAdvisor(x))`，默认切点 `Pointcut.TRUE`（**「全局增强」= 切点恒真**）；
**`setOrder()` 在裸 `ProxyFactory` 里白写**（排序在容器 `sortAdvisors:154`）；
`Object` 三方法不是一类：`toString` **+1**、`equals`/`hashCode` **+0**（`JdkDynamicAopProxy:194·198`，前置条件 `!equalsDefined`/`!hashCodeDefined`）；
`ClassFilter` false 时**连 matcher 都不问**（`:66` 短路）；**`isRuntime()` 决定能否缓存**（静态 1000 次算 1 次 vs 动态算 1000 次）；
**代理不做注入**；`Advice` 在 `org.aopalliance.aop`；`ProxyFactory(target)` 构造器里就 `setInterfaces(...)`（`:49`）。

**W06 封板（D4）**：`day4/BoardCheck` **43 条断言 43/43**、FAIL 即 `exit=1`（S1 9 / S2 8 / S3 5 / S4 3 / S5 5 / S6 10 / S7 3）。
三条写断言的纪律：**不断言会抖的值**（`$ProxyN`/`$$<hash>`/时间戳/线程数只进「实测值」）；**每个 0 次配一个 1 次对照**
（否则分不清「切点没命中」和「代理没生效」，后者是第四种故障）；**静态字段先归零**。
两条新结论：① **Bean 一旦被 JDK 代理，对外的「类型」就只剩接口列表** —— `getBean(实现类.class)` 连候选都算不上
（W05 D1 见过一次，那次靠读输出、这次靠断言）；② **`@Order` 不要求写在类上**，`implements Ordered` 照样排
（`AnnotationAwareOrderComparator` 既认 `@Order` 也认 `Ordered`）。
`day4/TxShape` 交接 W07：`@Transactional` 失效三形态（`this` 调用 / 方法不在接口里 / `final` 方法）各配 `pay()` 对照
—— **0 次 / 1 次**，只用「只 count++ 的 `MethodInterceptor`」替身，因为本机没库、真 `DataSourceTransactionManager` 测出的是「连不上库」。

**W07 事务（D1，有 H2 了，全部真实测出）**：**「不滚」是主动提交** —— `TransactionAspectSupport:684-689` 的 `else` 里
直接 `commit()`（注释原文 *We don't roll back on this exception*），所以受检异常下 `begin=1 commit=1`、
`isActualTransactionActive()` 仍是 `true`，一切看着正常数据却留库里；判据只有 `DefaultTransactionAttribute:186`
一行 `RuntimeException || Error`。**`TransactionTemplate` 对同一个受检异常反而会滚**（`:142` catch RuntimeException|Error、
`:147` catch Throwable → `UndeclaredThrowableException`）—— 同一份代码两套边界，方向相反。
**传播的本质是「换不换连接」**：REQUIRED `begin=1` 同 `conn`、内层看得见外层未提交行（3 行）、外层回滚内层白干；
REQUIRES_NEW `begin=2 suspend=1 resume=1`、换 `conn`、内层只看到 2 行、外层回滚带不走（库里留 `[1,2,22]`），
时间线 `begin#1→suspend#1→begin#2→commit#1→resume#1→rollback#1`；内层 REQUIRED 失败只能
`doSetRollbackOnly`（`:839-845`）打标记，外层 `catch` 住照样 `UnexpectedRollbackException`（`:867-873`）。
**`final` 方法在 CGLIB 代理下跑在 Objenesis 造的「空壳」上**（构造器没跑、字段没拷），所以它不只是「没事务」——
读 `this.ds` 直接 `No DataSource specified`、读 `this.seq` NPE。`getTransaction`/`commit`/`rollback` 都是 **final**，
装电表只能覆写 protected 的 `doGetTransaction`/`doBegin`/`doCommit`/`doRollback`/`doSuspend`/`doResume`。
做法：8 个形态统一成「**写一行→失败**」，看脏数据留没留下 —— 事务失效的症状不是「数据没进去」。

## 工作方式上的硬教训（每条都踩过两次以上）

- **断言先于实测**：反复栽（`sorted` 屏障、`Predicate` 优先级、`monitorenter`、`bppSecond` 的 1/1、栈行号 154 vs 157）。
- **别按上一个类的 API 猜这一个类**（`SimpleThreadScope` 没有 `SCOPE_NAME`）；写常量名先 `grep` 源码。
- **引行号要说清「声明 / 语句 / 调用点」**；栈帧行号指向**调用点**。
- **不同脚手架的数字不能放一张表**；统一脚手架 + 开头 `warmup()` 再计时；**数字接近 0 一律当测量事故**。
- **靠概率的实验不能当结论**（`notify` 叫错人 20 轮只丢 2 次）；要构造必然发生的场景。
- **并发实验先让人睡着再发生事件**；`join`/`wait`/IO **不许写在 `synchronized` 里**。
- **自旋上限必须远大于等待时间**；可见性试验三件套：线程握手 + 循环体不许有方法调用 + 让目标线程先被编译。
- **并发 demo 各段会互相污染**；**静态计数器不归零，后一段就替前一段付账**。
- **复制粘贴的函数签名最容易留下**（方法体返回 `Throwable`、签名还是上下文类型 → 4 个编译错）。
- **`jstack` 要在一条命令内**「起进程→等→读 `ProcessHandle.current().pid()`→jstack」；Git Bash 的 `$!` 是 MSYS pid。
- 收集多个编译错误要**按 javac 阶段拆文件**（attribution 报错会让 flow 整段跳过）。
- **`catch (OutOfMemoryError)` 里不能直接 `printf`**（二次 OOM）：先预留内存再打。
- **自指统计会把针脚藏起来**（数源码 `new X(` 时别把针脚写在被数文件里）。
- **`getBeanDefinitionNames()` + `getBean(name)` 会触发构造** → 读注册表用 `getBeanDefinition(name).getBeanClassName()`。
- **`GenericApplicationContext` 只能 `refresh` 一次**。
- **Spring 栈行号能和 sources jar 对撞**：下 `spring-*-5.3.39-sources.jar` → `jar xf` → 逐行核对。
- **「同类」≠「同实例」≠「同一层」**：JDK 代理类按接口列表缓存；证明层级看 `TargetSource` / `getTarget()`。
- **会抖的输出不能当证据**（`$ProxyN` 编号、`$$<hash>`、`[Not completed]`）。
- **JUL logger 名是子类**（`LogFactory.getLog(getClass())`），按父类名压不掉 → 先枚举 `LoggerNames` 查真名。
- **手动编译时包声明和文件位置可以脱节**（文件在 `day4/`、写的 `package …day4.tx`）→ 报错落在**调用方**
  而不是出错的文件上，只说 `cannot find symbol`。
- **`System.out` 重定向不看 `-Dfile.encoding`**：JDK 17 用 `sun.stdout.encoding`（默认控制台代码页 GBK），
  生成快照必须加 `-Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8`，否则 echo 的 UTF-8 和 java 的 GBK 混在一个文件里。
- **`rm -rf out && javac` 那条命令自己也要 `export PATH`**：`run.sh` 里的 export 只对它那个进程有效，
  否则用默认 JDK 23 编出 major 67、17 跑就 `UnsupportedClassVersionError`（11-30 踩过，12-01 原样复发）。
  验法：`javap -v -cp out X | grep major` 应为 **61**。
- **日志里的数字要么来自变量、要么别写具体值**（`InnerService` 写死 `id=22`，实际是 201）。
- **实验脚手架比被测对象更容易骗人**：判断「别人能不能看见未提交数据」时，读数据必须**新开连接**，
  用 `DataSourceUtils.getConnection()` 会拿到自己事务里那条，结论永远是「看不见」。

## 断档与恢复的口径

已出现三次断档（09-22→10-09、10-10→10-27、11-20→11-23）＋多次周末空档（含 11-27→11-30）。学员回来后只说「把落后的补上」，不解释原因。正确做法：**按 MILESTONES 现状直接续做下一步 + 同步所有过期文件**，不问「这些天怎么了」，不安排补课。

## 学员偏好

- 技术细节导向，不要冗长叙述；喜欢「结论 + 实测数字 + 反直觉点」
- 「带我完成第 N 天」= 当天时间盒 + 可运行代码 + 笔记回填，不是讲一段道理
- 喜欢**反直觉但可验证**的结论；「本地跑不出来」接受「物理原因」解释
