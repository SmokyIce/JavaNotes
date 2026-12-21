# 项目长期记忆 · E:\Notes

## 这是什么

**Java 进阶学习工程**（每天 60 分钟，8K → 25K），NoteSync 同步 GitHub，iPad 上读。

**里程碑制，不是周次制。** 唯一进度来源 `00-plan/MILESTONES.md`；`today.md` 每日时间盒（开工先看、收工覆盖、末尾写「下一个时间盒」）；`java-48week-plan.md` 只是知识点字典；`PROGRESS.md` 只在封板时勾。

**三条规则**：① 60 分钟产出「知识点 / 代码 / 笔记」任意两样即算数，只有「没打开 IDE」才算失败；② **取消补课**，断档后从当天该做的那一小步接着走；③ 只细化当前与下一个里程碑。

## 当前状态（2026-12-21）

M0 封板 10-27 → M1 封板 11-20 → **M2 封板 12-10（W05 11-25 / W06 11-30 / W07 12-07 / W08 12-10）**，M3 数据层进行中。

- **W09 全封板（12-18）**：Day 3 封板 `day3/BoardCheck` **34/34** + 负向验证 `exit=1`，七格全勾，`PROGRESS.md` 9/48。
- **W10 Day 1 已完成（12-21）**：`w10-explain/` 建工程，`ExplainCases` 三段（12 列对号 / 10 条案例 / 只能等 MySQL 清单 6 条），`day1-result.txt` 112 行；`mysql-verify.sql` 第 10 段；W10 勾 5 格；删 `lab/04-slow-sql-explain`（`lab/` 剩 6 个空目录）。
- **W10 Day 2 已完成（12-21 · 第二个时间盒）**：`day2/SlowSql` 四条慢形状（各自独立内存库 `w10slow1..4`，从只有主键起步）：S1 `uid > 10` 100001→`ix_uid` 99001（缩窄 `uid >= 991` 901）、S2 `stat = 1` 100001→`ix_stat` 33335（配 `uid=42` 走 `ix_uid` 101/33）、S3 `UPPER(code)='42'` 100001→`ix_code` 仍 100001（改写 2/1；H2 无函数索引，生成列 `code_u` + 索引且必须改查 `code_u` 才 2/1）、S4 `OFFSET 90000` 100001→`ix_uid` 90010 + index sorted（游标 `uid >= 900` 10/10）；`day2-result.txt` 128 行；`mysql-verify.sql` 第 11 段（独立表 `slow_t`）；W10 七格全勾；`MySQL.md` 7 题。两条边界读数：**严格大于多扫边界值一整组 100 行**（`uid > 10` 99001 vs `uid >= 11` 98901；`> 900` 110 vs `>= 900` 10）、**OFFSET 扫描数 = OFFSET + LIMIT 无 +1**（90010）。
- **下一步：W10 Day 3 = 收尾封板**（`day3/BoardCheck`：列对号 + 10 条案例 + 四条慢形状 before/after + 边界现象；负向验证；笔记 🟩；`PROGRESS.md` 10/48；开 W11 MySQL 事务与锁）。
  ⚠️ 覆盖索引 / 回表口径：**结构已实测，收益只推算**（400 vs 0）；H2 `scanCount` 不数回表，推算不许与实测同表。
- **MySQL 装了但进不去**：`E:\MySQL\MySQL Server 8.0`，3306 在听，root 密码未知（全 `1045`）。
  别重置它；MySQL 版验证脚本在 `w09-mysql-index/mysql-verify.sql`（**11 段**：W09 九段 + W10 Day 1 十案例 + Day 2 慢 SQL 对比），等账号。
- 题库：Java基础 24 / Java并发 12 / Spring **35** / MySQL **7**。
- 待办：`pom.xml` 仍未验证（本机无 Maven）；`readOnly` 只对 H2 成立，换 MySQL 要重跑 w07 `BoardCheck` 的 S7；`02-code/lab/` 剩 6 个空规划目录待定。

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
- **W09/W10 只有 `h2-2.2.224.jar` 一个 jar，不起 Spring**
- sources jar 按需下到 `/tmp/ssrc`（临时目录，重下即可）

## 实测结论（按周，全文见各周笔记）

- **W01 集合**：`MyHashMap` 对拍 20 万次 0 不一致；「链表 8 转红黑树」还缺两前提 —— 容量 ≥ 64 且 key 可比较。
- **W02 泛型/异常/Stream**：擦除擦实参留声明；CCE 抛在 get 不在 add；包装是**切栈**不是丢栈，`finally` 里的 `return` 才真把异常变没；`Predicate.or().and()` 左结合；`toMap` 走 merge；`count()` 跳过整条管道连 peek 一起。
- **W03 并发**：`count++` 四条字节码，窗口在 `iadd`→`putfield`；`synchronized(new Object())` 比真锁快 7 倍且丢 284 万（「加锁反而更快」几乎一定是锁没生效）；DCL 是「引用先于构造发布」（x86 测不出）；手写 AQS「park 返回 ≠ 拿到锁」（200 万次里 87500 次）。
- **W04 线程池/CF**：顺序 核心→队列→非核心→拒绝；**队列决定 max 是否生效**；无界队列「OOM 之前一切正常」；**submit 吞异常**；CF 默认 commonPool；`allOf` 返回 null；`orTimeout` 不中断后台任务。
- **W05 IOC/DI**：价值是「3 个调用点 → 1 个装配点」；生命周期 ①构造→②BPP.before→③@PostConstruct→④afterPropertiesSet→⑤initMethod→⑥BPP.after；**prototype 销毁 0 次**；提前创建 → `not eligible for auto-proxying` = 事务/异步必然失效；多候选按**字段名**回退；集合**不是**兜底。
- **W06 AOP**：代理在 `wrapIfNecessary:328` 套上；`this.xxx()` 用纯 JDK 代理就能证；`within(接口)` 命中 0 不报错；`execution(* …pkg..*.*(..))` 连 `@Configuration` 的 `@Bean` 方法都拦；容器不是造代理的必要条件；`setOrder` 在裸 `ProxyFactory` 里白写；`toString` +1、`equals/hashCode` +0；封板 43/43。
- **W07 事务**：**「不滚」是主动提交**（`TransactionAspectSupport:684-689` else 里 commit），受检异常下 `begin=1 commit=1` 数据留库；判据只有 `DefaultTransactionAttribute:186` 一行；`TransactionTemplate` 方向相反。**传播的本质是换不换连接**（REQUIRED 同 conn、内层看得见外层未提交行；REQUIRES_NEW 换 conn）。**NESTED 在管理器层什么都没干**（内层提交=`releaseSavepoint:732`、回滚=`rollback(sp):826`），保存点分支 return 走不到 `:845` 挂 rollback-only；`nestedTransactionAllowed` 在 `DataSourceTransactionManager:136` 是**开的**。**注解查找四步，第 2 步 find 会顺着重写链和接口爬**（`includeInterfaces=true`）→ 接口/父类方法上的注解都生效、子类重写不失效；唯一会丢是「类级写在子类 + 方法继承自无注解父类」（连代理都不造）；非 public 一票否决。隔离只对 H2 2.2.224：RU 不降级能脏读、RR 快照挡不可重复读/幻读、**写偏斜四级全没挡**、RR/SER 写冲突报 `40001`（文案 Deadlock，实为写冲突）。封板 `BoardCheck` 60/60。
- **W08 异步**：**判据只有一个 —— 方法体在哪个线程**；耗时会被空壳 `sleep(0)`、冷启动、15.6ms 精度骗。**「配了池」≠「池生效」**：多个 `TaskExecutor` 又没 `@Primary`、没一个叫 `taskExecutor` → `getBean` 抛 `NoUniqueBeanDefinition` → `AsyncExecutionInterceptor:158` 兜底 `new SimpleAsyncTaskExecutor()`，只留一句 INFO，8 任务开 8 线程反而更快；默认执行器就是它，线程名 = 类短名 + 序号。**异步 + 事务边界**：子线程 `active=false`、绑定 null → 看不见外层未提交行，自己写的行 autocommit 落地、外层回滚带不走（账本 `[1,2,201]`）；**`@Async`+`@Transactional` 同方法 → 异步在外层、事务在内层，事务是真的**（`AsyncAnnotationBeanPostProcessor:91-93` + `addAdvisor(0,…)`）；`afterCommit` 里 `active` 仍 true 但已能读已提交数据；`void` 异常只进 `SimpleAsyncUncaughtExceptionHandler` 一条 ERROR，数据不回滚；`Future` 不 `get()` 没人知道。**上下文**：普通 ThreadLocal 异步里 `null` 是「没设过」；`InheritableThreadLocal` 只建线程时抄一次，池复用读到上一条任务的脏值；`RequestContextHolder` 默认 `NamedThreadLocal`；`TaskDecorator` 能成靠 `ThreadPoolTaskExecutor.initializeExecutor:252-272` 覆写 `execute()` 先 decorate 再 `super.execute`，抓/放/`finally` 清三步缺一不可。封板 `AsyncBoard` 20/20。
- **W09 索引（H2 2.2.224 实测）**：`uid=42` 100001→101，**扫描 = 命中 + 1**（区间末尾探测）；`ORDER BY uid LIMIT 10` 扫 10 + `index sorted`；`stat=1` 33335；`(a,b,cc)` 七种 WHERE **2/101/1001**，跳 b 写 a+cc 扫描同「只用 a」但命中 1000→10；WHERE 书写顺序无关；四种失效（函数/运算/隐式转换/左通配）全 100001，前缀 LIKE 1113 命中 1111。树高：`MVMap.getRootPage()` 逐页数，**每页只装 24~40 条、扇出 25 上下 → 1k/1w/10w/30w 行 = 2/3/4/4 层**；主表 key=主键值、value=整行；**二级索引 key = 索引列+rowid、value=NULL**；VARCHAR 主键主表退回 rowid、主键另占树；**回表 = `dataMap.get(rowid)`**。推算（InnoDB 16KB/14B）扇出 1170、100B 行 131 行/叶、三层 1.79 亿 / 2053 万；回表 100×4=400 页访问（推算，覆盖 0），**不与实测 `scanCount` 101 同表**。覆盖判据：**SELECT 要的列 ⊆ 索引叶子给的列（索引列 + rowid）**。封板 `day3/BoardCheck` 34/34，负向验证 `exit=1`；断言只钉访问路径与代价，不钉 node 文本。
- **W10 Day 1 EXPLAIN 对号（12-21，H2 实测 + MySQL 待验）**：MySQL 8.0 的 EXPLAIN 是 **12 列**（老十列 + 5.7 新增 `partitions`/`filtered`）；H2 只能接住三样（访问路径对 `type`/`key`、`scanCount` 对 `rows` 量级、`index sorted` 对 `Extra` 免排序），`rows` 是估算 ≠ `scanCount` 实测。10 案例读数：`cc=7` 100001/1000、主键 `id=42` **`PRIMARY_KEY_5` 扫 2 命中 1**、`uid=42` 101/100、范围 601/600、跳列 `a=1 AND cc=1` 1001/10、`UPPER(code)` 100001/1、`LIKE '42%'` 1113/1111、`ORDER BY uid LIMIT 10` 10 + `index sorted`、`stat=1` 33335/33334、`SELECT uid` 101/100（与 W09 Day 1 全复现）。`possible_keys`/`key_len`/`ref`/`filtered`/优化器放弃索引/`Extra` 全套全标 **[待验]**（`mysql-verify.sql` 第 10 段）。主键扫描也是「命中 + 1」（2 = 1 + 1）；`PRIMARY_KEY_5` 是 H2 自动索引名，不进断言。
- **W10 Day 2 慢 SQL 对比（12-21，H2 实测）**：四条慢形状「无索引 / 建索引 / 对症」：S1 大范围 100001→99001→901、S2 低选择性 100001→33335→101、S3 函数包列 100001→100001→2、S4 深分页 100001→90010（+index sorted）→10；OFFSET 0/10k/50k/90k → 10/10010/50010/90010（= OFFSET+LIMIT）。**严格大于比 `>=` 多扫边界值一整组 100 行**（`uid>10` 99001 vs `>=11` 98901）；H2 无函数索引（表达式索引语法报错），生成列索引不会自动匹配原表达式；MySQL 8 函数索引 `((UPPER(code)))` 与优化器放弃索引仍 `[待验]`（第 11 段）。

## 工作方式的硬教训

**先跑再说**
- **断言先于实测**（栽过：sorted 屏障、`monitorenter`、栈行号、`begin` 与代理分不清）。写进注释/笔记的「结论」前先跑一遍；**断言红了先怀疑断言/脚手架**。
- **造对照组的底座必须干净**；两个变量必须真独立；造异常场景初始值贴边界。
- **长表格行做替换，`old_string` 必须带整行边界**（12-02、12-07、12-17 各栽一次）；改完 `grep -n` 看首尾。
- 别按上一个类的 API 猜这个类（`SimpleThreadScope` 没有 `SCOPE_NAME`）；常量名先 grep 源码。
- **条数/文件数一律用命令数，别按增量推算**；改代码后重生成快照并核对行数与文件头。

**数字与测量**
- 不同脚手架的数字不能同表；统一脚手架 + 开头 `warmup()`；**数字接近 0 一律当测量事故**。
- **推算和实测不许同表**：`[推算]` 写在输出那一行；H2 B 树数字不是 InnoDB 的，两边只能比公式。
- **会抖的输出不能当证据**（`$ProxyN`、`$$<hash>`、时间戳、线程数、conn hashCode → 用 `ConnTag` 发 `conn#N` 或 `conn#n`）。
- **静态计数器不归零，后一段就替前一段付账**；换库/换表也要 `reset()`。
- 表格按显示宽度补空格（中文占两格）；`%-14s` 遇超长值照样推走整列；标签尽量只用 ASCII。
- **断言别钉比结论更死的字符串**（H2 计划条件顺序随 WHERE 书写走）。
- **对照实验的排序键要和索引列一致**：多带一列（`ORDER BY uid, id`）会让 `index sorted` 消失、退回全表（12-21 栽过）；H2 生成列索引不会自动匹配原表达式，查询必须写那一列。
- 快照用直接 `java` + `-Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8`（`./run.sh` 会把 javac 两行打进去）；`System.out` 重定向不看 `-Dfile.encoding`。

**证据口径**
- **耗时不能当异步成功**；速度变快也可能是「池没生效」。
- **配了中间件不等于生效**：默认 executor / 隔离级别 / 传播，失败时只留 INFO 或 WARN；看查找链逐岔口走。
- **`autocommit=true` 时没有 `commit()` 也照落库**；commit 次数不能当「有没有写入」。
- **报错文案 ≠ 错误含义**（H2 `40001` 写 Deadlock，实为写冲突），以错误码为准。
- 一个读数不够就再加一个「只能有一种解释」的读数。
- **读数要带「哪条线程读的」**；ThreadLocal 每段之前必须 `remove()`。
- **永远绿的断言只是装饰**：封板第一条要能失败才叫证据。
- **负向验证要确认跑的是改坏的那份 class**：Windows 版 Java 不认 Git Bash `/tmp` 路径，用 `cygpath -w` 转；否则仍是 `/tmp/neg-out` 不存在、加载旧 `out/` 旧 class 全绿。

**并发脚手架**
- 靠概率的实验不能当结论；**先让人睡着再发生事件**；`join`/`wait`/IO 不许写在 `synchronized` 里；自旋上限远大于等待时间；循环体里不放方法调用；验「不可见未提交」必须新开连接（`SingleConnectionDataSource(raw, true)`）。

**环境 / Spring**
- `rm -rf out && javac` 那条命令自己也要 `export PATH`，否则 JDK 23 编出 major 67（验法 `javap -v | grep major` 应为 61）。
- 收集多个编译错误按 javac 阶段拆文件；`getMethod` 只找 public。
- **手动编译时包声明和文件位置能脱节** → 报错落在调用方只说 cannot find symbol；「空目录扫描」查不出源文件放错工程 → 回归要顺带编译相邻工程。
- 栈行号能和 sources jar 对撞；**栈帧行号指向调用点**；查默认值看手上这个类。
- **CGLIB 代理是 Objenesis 空壳**：构造器没跑、字段默认值；`getTransaction`/`commit`/`rollback` 是 final，装电表覆写 `do*`。
- Bash heredoc 含大量反引号会 `unexpected EOF` → 用 Write 写 `.py` 再执行。

## 断档口径

已多次断档（09-22→10-09、10-10→10-27、11-20→11-23、12-07→12-09、12-11→12-17）+ 周末空档。学员只说「把落后的补上」时：**按 MILESTONES 直接续做下一步 + 同步所有过期文件**，不问原因、不安排补课。

## 学员偏好

- 技术细节导向，不要冗长叙述；偏好「结论 + 实测数字 + 反直觉点」
- 「带我完成第 N 天」= 时间盒 + 可运行代码 + 笔记回填，不是讲一段道理
- 喜欢**反直觉但可验证**的结论；接受「物理原因」解释
- **写进笔记的文字要中国人易读**：大白话、短句、术语首次出现给中文解释，别堆英文
