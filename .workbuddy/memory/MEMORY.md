# 项目长期记忆 · E:\Notes

## 这是什么

**Java 进阶学习工程**（每天 60 分钟，8K → 25K），NoteSync 同步 GitHub，iPad 上读。

**里程碑制，不是周次制。** 唯一进度来源 `00-plan/MILESTONES.md`；`today.md` 每日时间盒（开工先看、收工覆盖、末尾写「下一个时间盒」）；`java-48week-plan.md` 只是知识点字典；`PROGRESS.md` 只在封板时勾。

**三条规则**：① 60 分钟产出「知识点 / 代码 / 笔记」任意两样即算数，只有「没打开 IDE」才算失败；② **取消补课**，断档后从当天该做的那一小步接着走；③ 只细化当前与下一个里程碑。

## 当前状态（2026-12-18）

M0 封板 10-27 → M1 封板 11-20 → **M2 封板 12-10（W05 11-25 / W06 11-30 / W07 12-07 / W08 12-10）**，M3 数据层进行中。

- 已完成：**W09 全封板（12-18）**：Day 1（12-11，索引省了什么）→ Day 2（12-17，索引怎么存的）→ Day 3（12-18，覆盖索引 / 回表收口 + `day3/BoardCheck` **34/34** + 负向验证 `exit=1`），七格全勾，`PROGRESS.md` 9/48。
- **下一步：W10 Day 1 = EXPLAIN 十列先对号**（`w10-explain/` 从 `.gitkeep` 建工程，`lib/` 从 w09 拷 `h2-2.2.224.jar`；先只读试连 MySQL，仍 `1045` 就继续 H2 口径；列清 `type`/`possible_keys`/`key`/`key_len`/`rows`/`filtered`/`Extra` 各回答什么，H2 能对上哪些；`ExplainCases` 造 10 条 SQL；顺手决定 `lab/04-slow-sql-explain` 删还是用）。
  ⚠️ 覆盖索引 / 回表口径：**结构已实测（叶子只存索引列+rowid、回表=`dataMap.get(rowid)`），收益只推算**（400 vs 0）；H2 `scanCount` 不数回表（`SELECT *` 与 `SELECT uid` 都 101），推算不许与实测同表。
- **MySQL 装了但进不去**：`E:\MySQL\MySQL Server 8.0`，3306 在听，root 密码未知（全 `1045`）。
  别重置它；MySQL 版验证脚本在 `w09-mysql-index/mysql-verify.sql`（9 段，含回表 Handler 对比），等账号。
  本周读数一律标「H2 上实测」，H2 的 `EXPLAIN ANALYZE` → `scanCount` 就是「扫了多少行」。
- 题库：Java基础 24 / Java并发 12 / Spring **35** / MySQL **5**。
- 待办：`pom.xml` 仍未验证（本机无 Maven，从 W05 挂到现在）；`readOnly` 只对 H2 成立，换 MySQL 要重跑 w07 `BoardCheck` 的 S7；`02-code/lab/` 七个规划目录全程是空的，要删或真用。

## 目录职责

`00-plan/` 里程碑 ｜ `01-notes/stage1-basics/WNN-主题.md` 每周一份（**实际全放 `stage1-basics/`**）｜ `02-code/stage1-basics/wNN-topic/` 每周一个可运行工程，跨周实验放 `lab/` ｜ `03-project/` ｜ `04-interview/question-bank/` ｜ `05-resources/`

## 工程约定与环境

- 目录小写 ASCII `wNN-topic`；包名 `com.newt.java48.wNN`；Maven 布局不挪
- 没 Maven → `javac` + `run.bat`/`run.sh`；`-cp` 用 **Windows 分号**（Git Bash 里也别改冒号）
- w06 起 `run.sh` 短名按 class 是否存在在 day1..day5 里找；全名写 `day2.AspectOrder`
- JDK 17（也有 1.8/23/25）；中文要 `-encoding UTF-8` + `-Dfile.encoding=UTF-8`
- Bash 工具 PATH 可能坏：先 `export PATH="/c/Program Files/Java/jdk-17/bin:$PATH"`
- PowerShell 不回显 stdout → 写临时文件再 Read；读 JDK 源码 `jar xf src.zip`
- javac 中文报错是 GBK 乱码 → `-J-Duser.language=en -J-Duser.country=US`
- 加新文件后**必须刷新 `sources.txt`**
- 笔记骨架：知识点 / 核心问题 / 代码·实验 / 踩坑 / 面试 / 一句话总结 / 打卡；**「核心问题」「一句话总结」留空给学员**，答案写文末参考要点

## 依赖 / jar

- W05/W06 `lib/`（8 个）：Spring **5.3.39** core / beans / context / expression / aop + **spring-jcl**（不是 commons-logging）+ `javax.annotation-api-1.3.2` + `aspectjweaver-1.9.7`
- **W07/W08 `lib/`（11 个）**：上面 8 个 + `spring-tx` + `spring-jdbc` + `h2-2.2.224`。没 H2 只能验「拦截器进没进」，验不了回滚
- **W08 Day 3 起 12 个**：再加 `spring-web-5.3.39`（`RequestContextHolder` 在里面；用自己实现的 `RequestAttributes` 就够了，不必引 servlet-api）
- **Spring 5 用 `javax.*`，6 才用 `jakarta.*`** —— 下错包不报错，只是注解静默不执行
- 手写 CGLIB 包名是 `org.springframework.cglib`（Spring 5 重打包），不是 `net.sf.cglib`
- H2：W07 用 `mem:txdb`，W08 用 `mem:asyncdb`（分开防污染），都带 `DB_CLOSE_DELAY=-1`；`DriverManagerDataSource` 每次 `getConnection()` 新开连接（这是「看不见未提交数据」的前提）
- sources jar 按需下到 `/tmp/ssrc`（临时目录，重下即可）

## 实测结论（按周，全文见各周笔记）

- **W01 集合**：`MyHashMap` 对拍 20 万次 0 不一致；「链表 8 转红黑树」还缺两前提 —— 容量 ≥ 64 且 key 可比较。
- **W02 泛型/异常/Stream**：擦除擦实参留声明；CCE 抛在 get 不在 add；包装是**切栈**不是丢栈，`finally` 里的 `return` 才真把异常变没；`Predicate.or().and()` 左结合；`toMap` 走 merge；`count()` 跳过整条管道连 peek 一起。
- **W03 并发**：`count++` 四条字节码，窗口在 `iadd`→`putfield`；`synchronized(new Object())` 比真锁快 7 倍且丢 284 万（「加锁反而更快」几乎一定是锁没生效）；DCL 是「引用先于构造发布」（x86 测不出）；手写 AQS「park 返回 ≠ 拿到锁」（200 万次里 87500 次）。
- **W04 线程池/CF**：顺序 核心→队列→非核心→拒绝；**队列决定 max 是否生效**；无界队列「OOM 之前一切正常」；**submit 吞异常**；CF 默认 commonPool；`allOf` 返回 null；`orTimeout` 不中断后台任务。
- **W05 IOC/DI**：价值是「3 个调用点 → 1 个装配点」；生命周期 ①构造→②BPP.before→③@PostConstruct→④afterPropertiesSet→⑤initMethod→⑥BPP.after；**prototype 销毁 0 次**；提前创建 → `not eligible for auto-proxying` = 事务/异步必然失效；多候选按**字段名**回退；集合**不是**兜底。
- **W06 AOP**：代理在 `wrapIfNecessary:328` 套上；`this.xxx()` 用纯 JDK 代理就能证；`within(接口)` 命中 0 不报错；`execution(* …pkg..*.*(..))` 连 `@Configuration` 的 `@Bean` 方法都拦（`..` = 零个或多个子包）；容器不是造代理的必要条件；`setOrder` 在裸 `ProxyFactory` 里白写；`toString` +1、`equals/hashCode` +0；封板 43/43。
- **W07 事务（合并）**：**「不滚」是主动提交**（`TransactionAspectSupport:684-689` else 里 commit），受检异常下 `begin=1 commit=1` 数据留库；判据只有 `DefaultTransactionAttribute:186` 一行；`TransactionTemplate` 方向相反。**传播的本质是换不换连接**（REQUIRED 同 conn、内层看得见外层未提交行；REQUIRES_NEW 换 conn）。**NESTED 在管理器层什么都没干**（内层提交=`releaseSavepoint:732`、回滚=`rollback(sp):826`），外层能继续提交是因为保存点分支 return，走不到 `:845` 挂 rollback-only；`nestedTransactionAllowed` 在 `DataSourceTransactionManager:136` 是**开的**。**注解查找四步，第 2 步 find 会顺着重写链和接口爬**（`AnnotationsScanner:238-252` 的 `includeInterfaces=true`）→ 接口/父类方法上的注解都生效、子类重写也不失效；唯一会丢的是「类级写在子类 + 方法继承自无注解父类」（连代理都不造）；非 public 一票否决。隔离结论只对 H2 2.2.224 成立：RU 不降级能脏读、RR 起快照挡住不可重复读/幻读、**写偏斜四级全没挡**、RR/SER 写冲突报 `40001`（文案 Deadlock，实为写冲突）。封板 `BoardCheck` 60/60。
- **W08 异步 Day 1（12-07）**：**判据只有一个 —— 方法体在哪个线程**；耗时会被三件事骗（CGLIB 空壳上 `sleep(0)` 让 `callMs=1`、冷启动 105ms、Windows 15.6ms 精度 300→310~330）。**「配了池」≠「池生效」**：多个 `TaskExecutor` 又没 `@Primary`、没一个叫 `taskExecutor` → `getBean(TaskExecutor.class)` 抛 `NoUniqueBeanDefinition` → `AsyncExecutionInterceptor:158` 兜底 `new SimpleAsyncTaskExecutor()`，只留一句 INFO（`:256-257`），8 任务开 8 线程且**更快**（153 vs 577ms）。默认执行器就是它（`doExecute:244-247` 一任务一线程），**线程名 = 类短名 + 序号**（`CustomizableThreadCreator:173-174`）；executor 每拦截器一实例（`:106` `SingletonSupplier`），序号跨调用连续。
- **W08 Day 2（12-09，异步 + 事务边界）**：子线程 `active=false`、`getResource(ds)=null` → ① 看不见外层未提交行（另一条连接）② 自己写的行 autocommit 落地、外层回滚带不走（账本 `[1,2,201]`，101 没了）。**`@Async` + `@Transactional` 同一方法 → 异步在外层、事务在内层，事务是真的**：`AsyncAnnotationBeanPostProcessor:91-93` 的 `setBeforeExistingAdvisors(true)` + `AbstractAdvisingBeanPostProcessor:76-77` 的 `addAdvisor(0,…)`，实测 `begin`/`commit` 线程名都是 `async-1`。`afterCommit` 里 `active` 仍为 `true`（清理排在回调后）但已能读到已提交数据 —— 发消息/发异步的正经位置。**`void` 的异常只有一个去向**：`AsyncExecutionInterceptor:123-125` catch 后交给 `SimpleAsyncUncaughtExceptionHandler` 打一条 ERROR，数据不回滚；`Future` 才会随 `get()` 抛 `ExecutionException`，**不 get 就没人知道**。
- **W08 Day 3（12-10，上下文 + 封板）**：普通 `ThreadLocal` 在异步里是 `null`，但**在子线程自己 set 又读得到** → `null` 是「没设过」不是「被清空」；`RequestContextHolder` 默认 holder 就是 `NamedThreadLocal`（`:50-51`）。**`InheritableThreadLocal` 只在建线程那一刻抄一次**（JDK `Thread:456-458`）：池先建再 set → `null`；池复用 → 读到上一条任务的 `task-1`，**脏值比 null 危险**（不报错，把 A 的 traceId 写进 B 的日志）。`TaskDecorator` 能成，只因 `ThreadPoolTaskExecutor.initializeExecutor:252-272` 覆写了 `execute()` 先 `decorate` 再 `super.execute`（`decorate` 在提交方线程跑）；`submit()` 也走 `execute()`（`:376`），所以 `Future` 返回值同样被装饰；抓 / 放 / `finally` 清三步缺一不可。封板 `AsyncBoard` **20/20**（形态 4 / 执行器 4 / 事务 6 / 异常 3 / 上下文 3）。
- **W09 索引（H2 2.2.224 实测，不起 Spring，`lib/` 只有 h2）**：Day 1 `scanCount`：`uid=42` 100001→101，**扫描 = 命中 + 1**（区间末尾探测）；`ORDER BY uid LIMIT 10` 扫 10 + `index sorted`；`stat=1` 33335；`(a,b,cc)` 七种 WHERE **2/101/1001**，跳 b 写 a+cc 扫描同「只用 a」但命中 1000→10（过滤≠定位）；WHERE 书写顺序无关；四种失效（函数/运算/隐式转换/左通配）全 100001，前缀 LIKE 1113 命中 1111。Day 2 读 `MVMap.getRootPage()` 逐页数：**每页只装 24~40 条（30 万到 48）、扇出 25 上下 → 1k/1w/10w/30w 行 = 2/3/4/4 层**，`leafEntries=size`；主表 key=主键值（单列整型主键 `mainIndexColumn=0`）、value=整行；**二级索引 key = 索引列+rowid、value=NULL**；VARCHAR 主键主表退回 rowid、主键另占树；**回表 = `dataMap.get(rowid)`**。推算（InnoDB 假设 16KB/14B）：扇出 1170、100B 行 131 行/叶、1KB 15 行/叶 → 三层 1.79 亿 / 2053 万；回表命中 100×树高 4=400 页访问（推算，覆盖 0）。Day 3 封板 `day3/BoardCheck` **34/34**（扫描 6 / 最左 6 / 失效 5 / 树高 6 / 叶子 7 / 回表覆盖 4），负向验证 `exit=1`；覆盖判据一句话：**SELECT 要的列 ⊆ 索引叶子给的列（索引列 + rowid）**；对比表 400 vs 0 标「推算 / 机制」，H2 两个 SELECT 都 101 → 400 不进实测表；断言只钉访问路径与代价，不钉 node 文本（`b=? AND a=?` 的 H2 文本条件顺序随书写走）。

## 工作方式的硬教训（按主题合并）

**先跑再说**
- **断言先于实测**（栽过：sorted 屏障、`monitorenter`、栈行号、`begin` 与代理分不清）。写进注释/笔记的「结论」前先跑一遍。
- **造对照组的底座必须干净**（拿「本来就有注解」的父类当底座，测出来像另一个变量生效）。
- **断言红了先怀疑断言**：封板第一跑三条红，两条是脚手架写错（漏抄 `suspend`、`List.contains` 当子串）。
- **长表格行做替换，`old_string` 必须带整行边界**（12-02、12-07 各栽一次）；改完 `grep -n` 看首尾。
- 别按上一个类的 API 猜这个类（`SimpleThreadScope` 没有 `SCOPE_NAME`）；常量名先 grep 源码。

**数字与测量**
- 不同脚手架的数字不能同表；统一脚手架 + 开头 `warmup()`；**数字接近 0 一律当测量事故**。
- **推算和实测不许同表**：`[推算]` 要写在输出那一行上（12-17 回表 400 vs `scanCount` 101）；H2 的 B 树数字（每页 24~40 条、扇出 25）不是 InnoDB 的（推算 1170），两边只能比公式。
- **H2 内部结构可实测**：`MVMap.getRootPage()` 公开；节点页 `getKeyCount()` = 孩子数 - 1（第一版漏最后一个孩子，69120 vs 100000）；表名查找要 `toUpperCase()`（H2 折叠大写）；`t_wide` 对照证不出「行越宽每页越少」→ 没弄清机制不写。
- **会抖的输出不能当证据**（`$ProxyN`、`$$<hash>`、时间戳、线程数、`conn@identityHashCode` → 用 `ConnTag` 发 `conn#N`）。
- **静态计数器不归零，后一段就替前一段付账**；换库/换表也要 `reset()`。
- 改代码后重生成快照，顺手核对文件头写的行数与实际。
- 表格按显示宽度补空格（中文占两格）；`%-14s` 遇超长值照样推走整列；标签尽量只用 ASCII。

**证据口径**
- **「耗时」不能当「异步成功」**；速度变快也可能是「池没生效、压根没限流」。
- **配了中间件不等于生效**：默认 executor / 默认隔离级别 / 默认传播，失败时只留一句 INFO 或 WARN 照常跑。看到「配置齐全但行为不对」，先把查找链逐岔口走一遍。
- **`autocommit=true` 时没有 `commit()` 调用，数据照样落地** —— commit 次数不能当「有没有写入」。
- **报错文案 ≠ 错误含义**（H2 `40001` 写 Deadlock，实为并发写冲突），以错误码为准。
- 一个读数不够就再加一个「只能有一种解释」的读数（`afterCommit` 的 `active=true` 就是靠「已能读到 102」拆开的）。
- **读数要带「是哪条线程读的」**：`println(Thread.currentThread())` 打的是打印线程，不等于读变量的线程（12-10 栽过）→ 让被调方把「值 + 线程名」一起返回。
- **线程本地变量每段之前必须 `remove()`**：不清就让池线程带着上一段的值进来，读数会归因到错的变量上（12-10 B2/B3 都读到 `main-v1`）。
- **永远绿的断言只是装饰**：封板第一条要能失败才叫证据（12-10 S1-4 把 `cost` 设 300ms 当对照，否则 `final` 那格怎么跑都绿）。
- **负向验证要确认跑的是改坏的那份 class**：12-18 改坏一条期望做验证，classpath 写了 Git Bash 的 `/tmp/neg-out`，Windows 版 Java 不认，加载的还是 `out/` 旧 class，仍报 34/34 → 用 `cygpath -w` 转 Windows 路径后立刻 33/34、`exit=1`。断言也别钉比结论更死的字符串（H2 计划文本按书写顺序打印条件，`b=? AND a=?` 与 `a=? AND b=?` 的 node 文本不同、索引与扫描数相同）。

**并发脚手架**
- 靠概率的实验不能当结论；**先让人睡着再发生事件**；`join`/`wait`/IO 不许写在 `synchronized` 里。
- 自旋上限必须远大于等待时间；可见性三件套：线程握手 + 循环体无方法调用 + 先让目标线程被编译。
- **实验脚手架比被测对象更容易骗人**：验「看不见未提交」必须新开连接；想在事务结束后读那条连接要用 `SingleConnectionDataSource(raw, true)`（`DriverManagerDataSource` 已关，90007）。
- 造异常场景初始值必须贴边界（写偏斜用 1000 扣 150 根本看不出来）。

**环境**
- `rm -rf out && javac` 那条命令自己也要 `export PATH`，否则 JDK 23 编出 major 67；验法 `javap -v | grep major` 应为 **61**。
- `System.out` 重定向不看 `-Dfile.encoding`，快照要加 `-Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8`。
- 收集多个编译错误要按 javac 阶段拆文件（attribution 报错会让 flow 整段跳过）；`getMethod` 只找 public。
- **手动编译时包声明和文件位置能脱节** → 报错落在调用方，只说 cannot find symbol（12-09：`ErasureProof.java` 躺在 w01 目录，w02 编译报「找不到文件」）。
- 「空目录扫描」只能看有没有开工，**看不出「源文件放错工程」** —— 回归要顺带编译相邻工程。

**Spring 特化**
- 栈行号能和 sources jar 对撞（`spring-*-5.3.39-sources.jar`）；**栈帧行号指向调用点**，声明行/语句行要说清。
- **CGLIB 代理是 Objenesis 造的空壳**：构造器没跑、字段全默认值 → `final` 方法读字段得 null/0，`No DataSource specified`；通过代理引用读实例字段也读到壳上的 null（传值要用参数或 `Future`）。
- `getTransaction`/`commit`/`rollback` 都是 final，装电表只能覆写 `do*`。
- 查「某个开关的默认值」看手上这个类，不是父类。

## 断档口径

已多次断档（09-22→10-09、10-10→10-27、11-20→11-23、12-07→12-09）+ 周末空档。学员只说「把落后的补上」时：**按 MILESTONES 直接续做下一步 + 同步所有过期文件**，不问原因、不安排补课。

## 学员偏好

- 技术细节导向，不要冗长叙述；偏好「结论 + 实测数字 + 反直觉点」
- 「带我完成第 N 天」= 时间盒 + 可运行代码 + 笔记回填，不是讲一段道理
- 喜欢**反直觉但可验证**的结论；接受「物理原因」解释
- **写进笔记的文字要中国人易读**：大白话、短句、术语首次出现给中文解释，别堆英文
