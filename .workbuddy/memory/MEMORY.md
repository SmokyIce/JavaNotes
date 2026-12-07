# 项目长期记忆 · E:\Notes

## 这是什么

**Java 进阶学习工程**（每天 60 分钟，8K → 25K），NoteSync 同步 GitHub，iPad 上读。

**进度制：里程碑制，不是周次制。** 唯一进度来源 `00-plan/MILESTONES.md`；`today.md` 每日时间盒（开工先看、收工覆盖、末尾写「下一个时间盒」）；`java-48week-plan.md` 只是知识点字典；`PROGRESS.md` 只在封板时勾。

**三条规则**：① 60 分钟产出「知识点 / 代码 / 笔记」任意两样即算数，只有「没打开 IDE」才算失败；② **取消补课** —— 断档后从当天该做的那一小步接着走；③ 只细化当前与下一个里程碑。

## 当前状态（2026-12-07）

M0 封板 10-27 → M1 封板 11-20 → M2 Spring 内核进行中：**W05 封板 11-25、W06 AOP 封板 11-30、W07 事务封板 12-07**。

- **下一步：W08 Day 2 = 线程换了，原来那些东西还在不在**（异步 + 事务边界：子线程里 `isActualTransactionActive()` 为 false、连接绑在原线程上；三种接法各测一遍；`void` 的异常去哪了）。
- W08 Day 1（12-07）：`w08-spring-async/` 从 `.gitkeep` 建工程，`lib/` 沿 11 个 jar **无新增**。`day1/AsyncShapes`（4 形态）+ `day1/DefaultExecutor`（4 组容器 × 8 任务），`day1-result.txt` 91 行，2 入口 exit=0。
- W07 Day1：8 个形态 8/8 + 传播 P1/P2/P3。Day2：四级别 × 五现象矩阵。Day3：NESTED 八段 + 两块电表。Day4：17 行查找规则 + 7 段运行时。Day5：`day5/BoardCheck` **60 条断言 60/60**（S1 17 / S2 12 / S3 6 / S4 4 / S5 8 / S6 11 / S7 2）。
- 题库：Java基础 24 / Java并发 12 / Spring 31（M2 只要 6 道，已超额）。
- 待办：w05 的 `pom.xml` 本机没 Maven、未验证；装 Maven 后和 `run.sh day5.BoardCheck` 对撞。`readOnly` 只对 H2 成立，换 MySQL 要重跑 `BoardCheck` 的 S7。

## 目录职责

`00-plan/` 里程碑 ｜ `01-notes/stage1-basics/WNN-主题.md` 每周一份笔记（**实际全放 `stage1-basics/`**）｜ `02-code/stage1-basics/wNN-topic/` 每周一个可运行工程，跨周实验放 `lab/` ｜ `03-project/` ｜ `04-interview/question-bank/` ｜ `05-resources/`

## 工程约定与环境

- 目录小写 ASCII `wNN-topic`；包名 `com.newt.java48.wNN`；Maven 布局（`src/main/java`）不挪
- 没 Maven/Gradle → 纯 `javac` + `run.bat` / `run.sh`；`-cp` 用 **Windows 分号**（Git Bash 里也别改冒号）
- w06 起 `run.sh` 短名按 class 文件是否存在在 day1..day5 里找；全名写 `day2.AspectOrder`
- JDK 默认 17（也有 1.8/23/25）；中文输出要 `-encoding UTF-8` + `-Dfile.encoding=UTF-8`
- Bash 工具 PATH 可能坏：先 `export PATH="/c/Program Files/Java/jdk-17/bin:$PATH"`
- PowerShell 不回显 stdout → 写临时文件再 Read；读 JDK 源码 `jar xf src.zip`
- javac 中文报错在 Git Bash 是 GBK 乱码 → `-J-Duser.language=en -J-Duser.country=US`
- 加新文件后**必须刷新 `sources.txt`**，否则 ClassNotFoundException
- 笔记骨架：知识点 / 核心问题 / 代码·实验 / 踩坑 / 面试 / 一句话总结 / 打卡；**「核心问题」「一句话总结」默认留空给学员**，答案写文末参考要点

## 依赖 / jar

- W05、W06 `lib/`（8 个）：Spring **5.3.39** 的 core / beans / context / expression / aop + **spring-jcl**（不是 commons-logging）+ `javax.annotation-api-1.3.2` + `aspectjweaver-1.9.7`
- **Spring 5 用 `javax.*`，6 才用 `jakarta.*`** —— 下错包不报错，只是注解静默不执行
- 手写 CGLIB 包名是 `org.springframework.cglib`（Spring 5 重打包），不是 `net.sf.cglib`
- **W07 `lib/`（11 个）**：上面 8 个 + `spring-tx` + `spring-jdbc` + `h2-2.2.224`。**没 H2 只能验「拦截器进没进」，验不了回滚**
- H2：`jdbc:h2:mem:txdb;DB_CLOSE_DELAY=-1`；`DriverManagerDataSource` 每次 `getConnection()` 新开连接（这是「看不见未提交数据」的前提）

## 实测结论（按周，全文见各周笔记）

- **W01 集合**：`MyHashMap` 对拍 20 万次 0 不一致；「链表 8 转红黑树」还缺两前提 —— 容量 ≥ 64 且 key 可比较。
- **W02 泛型/异常/Stream**：擦除擦实参留声明（实参藏在子类 Signature）；CCE 抛在 get 不在 add；包装是**切栈**不是丢栈，**`finally` 里的 `return` 才真把异常变没**；`Predicate` 的 `or().and()` 是左结合（不报错只少数据）；`toMap` 走 merge（value 不许 null）；`count()` 跳过整条管道连 peek 一起。
- **W03 并发**：`count++` 四条字节码，窗口在 `iadd`→`putfield`；`synchronized(new Object())` 比真锁快 7 倍且丢 284 万（「加锁反而更快」几乎一定是锁没生效）；DCL 坑是「引用先于构造发布」（x86 测不出）；手写 AQS「park 返回 ≠ 拿到锁」（200 万次里 87500 次）。
- **W04 线程池/CF**：顺序 核心→队列→非核心→拒绝；**队列决定 max 是否生效**；无界队列「OOM 之前一切正常」（第 176 个任务才炸）；**submit 吞异常**；CF 默认 commonPool；`allOf` 返回 null；`orTimeout` 不中断后台任务。
- **W05 IOC/DI**：价值是「3 个调用点 → 1 个装配点」；Bean 在 `refresh()` 里造完；循环依赖差别只有三行顺序（582 造→613 暴露→619 灌）；生命周期 ①构造→②BPP.before→③@PostConstruct→④afterPropertiesSet→⑤initMethod→⑥BPP.after；**prototype 销毁 0 次**；提前创建 → `not eligible for auto-proxying` = 代理套不上 = 事务/异步必然失效；`@Autowired` 多候选按**字段名**回退；集合**不是**兜底。
- **W06 AOP**：代理在 `wrapIfNecessary:328` 套上；`this.xxx()` 用纯 JDK 代理就能证；`within(接口)` 命中 0 且不报错；写宽到 `execution(* …pkg..*.*(..))` 会连 `@Configuration` 的 `@Bean` 方法都拦（`..` 是「零个或多个」子包）；**容器不是造代理的必要条件**；`setOrder()` 在裸 `ProxyFactory` 里白写；`toString` +1、`equals/hashCode` +0；封板 `day4/BoardCheck` 43/43。
- **W07 事务**：**「不滚」是主动提交**（`TransactionAspectSupport:684-689` 的 else 里直接 commit），受检异常下 `begin=1 commit=1`、看着正常但数据留库里；判据只有 `DefaultTransactionAttribute:186` 一行 RuntimeException||Error；`TransactionTemplate` 对同一受检异常反而会滚（方向相反）。**传播的本质是「换不换连接」**：REQUIRED 同 conn、内层看得见外层未提交行、外层回滚内层白干；REQUIRES_NEW 换 conn、内层只看到 2 行、外层回滚带不走。**final 方法跑在 Objenesis 造的「空壳」上**（构造器没跑 → `No DataSource specified` / NPE）；`getTransaction`/`commit`/`rollback` 都是 final，装电表只能覆写 `do*` 系列。
- **W07 注解查找（12-04）**：**四步是「方法 → 它的声明类 → 原方法 → 原声明类」，但第 2 步的 find 会顺着重写链和接口往上爬**（`AnnotationsScanner:238-252` 的 `includeInterfaces=true`）→ 注解写接口方法上、父类方法上都生效，**子类重写后父类注解也不失效**（P1/P2/P3 的 `begin` 全是 1）。两条流行说法（「必须写实现类」「重写就失效」）在 5.3 上都不成立。**唯一会丢的**：类级注解写在子类、方法继承自无参父类 —— 第 3 步问的是 `specificMethod.getDeclaringClass()`（I 段 `null`），运行时**连代理都不造**（P4 `begin=0`，数据 autocommit 落地）。非 public 一票否决（`publicMethodsOnly` 默认 true，**:79-80**，且 5.3 无 setter）。`readOnly`：电表序列 `setReadOnly(true)→setAutoCommit(false)→setAutoCommit(true)→setReadOnly(false)`，**指令下发了但 H2 2.2.224 不记也不拦** → 只对 H2 成立。
- **W07 嵌套（12-03）**：**`NESTED` 在事务管理器那层什么都没干** —— `begin=1 commit=1 rollback=0`，内层「提交」是 `releaseSavepoint`（`processCommit:732`）、「回滚」是 `rollback(savepoint)`（`processRollback:826`），`doCommit`/`doRollback` 一次都不调；光看管理器电表它和「没调过内层」长得一样，必须往 JDBC 层装第二块表。**外层能继续提交是因为没挂 rollback-only**：保存点分支命中后直接 return，走不到 `:845` 的 `doSetRollbackOnly`（换成 REQUIRED 就挂上，catch 住也照样 `UnexpectedRollbackException`）。**保存点是断点不是保护罩**：内层成功就 release，外层一炸 `rollback()` 一路到底（S2 只剩 `[1,2]`）。NESTED 与 REQUIRES_NEW 结果可完全一样（都 `[1,2,11,12]`），代价是 `begin 1 vs 2` + `suspend 0 vs 1` + 同 conn vs `conn#2`。**`nestedTransactionAllowed` 默认是开的**（抽象基类 `:120` false，`DataSourceTransactionManager:136` 构造器 true）—— 查默认值要看手上这个类。`NOT_SUPPORTED` 不报错、挂起后用 autocommit 连接跑（46 当场落地，`commit` 计数 0），比 `NEVER` 危险。
- **W07 隔离（12-02）**：H2 2.2.224 实测矩阵 —— 脏读只在 RU 发生（RU 没被降级，读到未提交 999）；不可重复读 / 幻读 / 丢失更新在 RC 全发生、RR 起全挡（H2 的 RR 是快照，不是 MySQL 的间隙锁）；**写偏斜四个级别全没挡**（各改一行，写写冲突检测不到，最终总额 -100）。级别调高的代价在写：RC 覆盖成功（丢失更新），RR/SER 抛 `40001 Deadlock detected`（其实是并发写冲突）→ 真实成本是「写要能重试」。`isolation` 落点：模板 RR 连接 2→4→2、注解 SER 连接 8；**内层写级别静默无效**（`:493` 第三个参数 false，不进 doBegin），开 `validateExistingTransaction` 才抛（消息含 `(unknown)`，因线程变量为 null）。默认级别 = 「不下指令」，不设也不还原。
- **W07 封板（12-07）**：`day5/BoardCheck` **60 条断言 60/60**（S1 属性 17 / S2 运行时 12 / S3 失效 6 / S4 传播 4 / S5 嵌套 8 / S6 隔离 11 / S7 readOnly 2），`exit=0`、连跑三遍一致。断言写法上把「是不是代理 + 计数 + 库里那行」三样绑在一起，才分得清「属性没读出来」和「代理有问题」（P4 必须同时断言 `begin=0` 且 `isAopProxy=false`）。
- **W08 异步（12-07）**：**异步只有一个判据 —— 方法体在哪个线程**；耗时会被三件事骗：`final` 方法跑在 CGLIB 空壳上（`this.cost` 是 0，`sleep(0)` 让 `callMs=1ms`、`isDone=true`）、冷启动（首次 105ms）、Windows 15.6ms 计时精度（300ms 睡成 310~330）。`AsyncShapes` 汇总四行：A 没开 `@EnableAsync` → `proxy=false`；B 外部调用 → `callMs=0` + `isDone=false` + 线程 `SimpleAsyncTaskExecutor-2`；C 自调用 → `callMs≈300`、线程 main，方法体里 `isAopProxy(this)=false`；D final → `callMs=1`、线程仍 main。**「配了池」≠「池生效」**：多个 `TaskExecutor` 又没 `@Primary`、也没一个叫 `taskExecutor` 时，`getBean(TaskExecutor.class)` → `NoUniqueBeanDefinition`，一路失败后 `AsyncExecutionInterceptor:158` 兜底 `new SimpleAsyncTaskExecutor()`，只留一句 INFO（`:256-257`）；实测 8 任务开 8 条线程且**更快**（153 vs 577ms）。默认执行器确认是 `SimpleAsyncTaskExecutor`（`doExecute:244-247` 一任务一 Thread），**线程名 = 类短名 + 递增序号**（`CustomizableThreadCreator:173-174`）→ 看名字就能反推类型；executor 每个拦截器一个实例（`:106` `SingletonSupplier`），序号跨调用连续。


## 工作方式的硬教训（每条踩过两次以上）

- **断言先于实测**（栽过：sorted 屏障、Predicate 优先级、monitorenter、bppSecond 1/1、栈行号 154 vs 157）。
- 别按上一个类的 API 猜这个类（`SimpleThreadScope` 没有 `SCOPE_NAME`）；写常量名前先 grep 源码。
- 引行号要说清「声明 / 语句 / 调用点」；栈帧行号指向**调用点**。
- 不同脚手架的数字不能放一张表；统一脚手架 + 开头 warmup 再计时；**数字接近 0 一律当测量事故**。
- 靠概率的实验不能当结论；**并发实验先让人睡着再发生事件**；`join`/`wait`/IO 不许写在 `synchronized` 里。
- 自旋上限必须远大于等待时间；可见性三件套：线程握手 + 循环体无方法调用 + 先让目标线程被编译。
- **静态计数器不归零，后一段就替前一段付账**。
- **「耗时」不能当「异步成功」的证据**：空壳上的 `sleep(0)`、冷启动、系统计时精度（Windows 15.6ms）都能让耗时看着像 0；判据只能是**方法体在哪个线程**。同理，速度变快也可能是「池没生效、压根没限流」。
- **配了中间件不等于生效**：Spring 的默认 executor / 默认隔离级别 / 默认传播，失败时都只留一句 INFO 或 WARN 然后照常跑。看到「配置齐全但行为不对」，先把「查找链」逐岔口走一遍。
- **长表格行做替换，`old_string` 必须带整行边界**（12-02 栽过，今天在 MILESTONES 又栽一次：把 W07 Day 5 那行的开头换成了新行，正文悬空）。改完立刻用 `grep -n` 看首尾几行。
- 复制粘贴的函数签名最容易留下（方法体返回 Throwable、签名还是上下文类型）。
- 收集多个编译错误要按 javac 阶段拆文件（attribution 报错会让 flow 整段跳过）。
- `catch (OutOfMemoryError)` 里不能直接 printf（二次 OOM），先预留内存。
- 读注册表用 `getBeanDefinition(name).getBeanClassName()`（`getBean` 会触发构造）；`GenericApplicationContext` 只能 refresh 一次。
- **Spring 栈行号能和 sources jar 对撞**：下 `spring-*-5.3.39-sources.jar` 逐行核对。
- **会抖的输出不能当证据**（`$ProxyN`、`$$<hash>`、`[Not completed]`、线程数、时间戳）。
- **手动编译时包声明和文件位置能脱节** → 报错落在调用方，只说 cannot find symbol。
- **`System.out` 重定向不看 `-Dfile.encoding`**：JDK 17 用 `sun.stdout.encoding`，快照要加 `-Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8`。
- **`rm -rf out && javac` 那条命令自己也要 `export PATH`**，否则用 JDK 23 编出 major 67、用 17 跑就 UnsupportedClassVersionError（11-30 踩过、12-01 复发）。验法：`javap -v | grep major` 应为 **61**。
- 日志里的数字要么来自变量、要么别写具体值。
- **实验脚手架比被测对象更容易骗人**：验「看不见未提交」必须新开连接，用 `DataSourceUtils.getConnection()` 会拿到自己事务里那条。
- **学员说「原文档」时先问清是哪一份**（整篇 / 某节 / 上一轮回答），别猜着改文件（12-01 发生过）。
- **想在事务结束后读那条连接，`DriverManagerDataSource` 不行**（已关，报 90007）→ 用 `SingleConnectionDataSource(raw, true)`，它交出「关不掉」的代理。
- **造异常场景，初始值必须贴边界**：写偏斜第一版用两行各 1000，扣完还剩 1700，四个级别全打「被挡住」，缺陷发生了也看不出来。
- **报错文案 ≠ 错误含义**：H2 的 `40001` 写 `Deadlock detected`，实际是并发写冲突；判断以错误码为准。
- **矩阵/表格对齐要按显示宽度补空格**（中文占两格），`%-14s` 一定歪。工具方法写在 support 里，别每次肉眼调。表格标签干脆只用 ASCII，中文放正文。
- **两块电表不能各用各的 t0**：跨两条时钟比大小会造假顺序（`outer catch` 打到 `releaseSavepoint` 之前），探针要写同一条 `Trace`。
- **查「某个开关的默认值」要看手上这个类，不是它的父类**：`nestedTransactionAllowed` 抽象基类 false、`DataSourceTransactionManager` 构造器 true。
- **`autocommit=true` 时没有 `commit()` 调用，数据照样落地**：「commit 次数」不能当「有没有写入」的证据。
- **改了代码要重新生成快照，顺手核对里面的行数/数字**（今天文件头写的 184 行，去掉两块表后实际 177，六个文件都得改）。
- **`findTransactionAttribute(method)` 不是单点查找**：它走 find 语义，会顺着重写链和接口往上找。读源码读到「看得懂」不等于「不漏参数」—— 今天 17 行属性表 5 行 NG，就是因为漏看了 `includeInterfaces`。
- **造对照组的底座必须真的干净**：I 段和 P4 第一版都拿「方法上本来就有注解」的父类当底座，测出来像「类级注解生效」。**底座带一点杂质，差异就归不到想验的原因上。**
- **补空只解决中文，不解决超长**：`%-14s` 遇上 `REQUIRES_NEW/ro=false`（21 字符）照样把整列推走。值列也要留够宽度。
- **断言红了先怀疑断言**：封板第一跑三条红，两条是脚手架写错（`invoke()` 漏抄 `r.suspend`、`List.contains` 当成子串搜索），只有一条真要复核。一次调用要抄五个计数，漏一个就凭空造出一条「结论不成立」。
- **封板断言要「一条结论 = 一个可判定的读数」**：同一段里既断言 `begin` 又断言「是不是代理」，否则分不清「属性没读出来」和「代理没生效」——这两种在日志里长得一样。

## 断档口径

已三次断档（09-22→10-09、10-10→10-27、11-20→11-23）+ 周末空档。学员回来只说「把落后的补上」。正确做法：**按 MILESTONES 直接续做下一步 + 同步所有过期文件**，不问原因、不安排补课。

## 学员偏好

- 技术细节导向，不要冗长叙述；偏好「结论 + 实测数字 + 反直觉点」
- 「带我完成第 N 天」= 时间盒 + 可运行代码 + 笔记回填，不是讲一段道理
- 喜欢**反直觉但可验证**的结论；接受「物理原因」解释
- **写进笔记的文字要中国人易读**：大白话、短句、术语首次出现给中文解释，别堆英文（12-01 要求把 W02 异常整节重写）
