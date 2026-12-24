# 项目长期记忆 · E:\Notes

## 这是什么

**Java 进阶学习工程**（每天 60 分钟，8K → 25K），NoteSync 同步 GitHub，iPad 上读。

**里程碑制，不是周次制。** 唯一进度来源 `00-plan/MILESTONES.md`；`today.md` 每日时间盒（开工先看、收工覆盖、末尾写「下一个时间盒」）；`java-48week-plan.md` 只是知识点字典；`PROGRESS.md` 只在封板时勾。

**三条规则**：① 60 分钟产出「知识点 / 代码 / 笔记」任意两样即算数，只有「没打开 IDE」才算失败；② **取消补课**，断档后从当天该做的那一小步接着走；③ 只细化当前与下一个里程碑。

## 当前状态（2026-12-24）

M0 封板 10-27 → M1 封板 11-20 → M2 封板 12-10 → W09 封板 12-18（34/34）→ **W10 封板 12-24（35/35）**。M3 数据层进行中，**下一步 W11 MySQL 事务与锁**。

- **W10 三个时间盒全完（12-21 ×2、12-24）**，`w10-explain/` 5 java / 7 class，`lib/` 只有 `h2-2.2.224.jar`（不起 Spring）。
  - Day 1 `day1/ExplainCases`：12 列对号 / 10 条案例 C1~C10 / 只能等 MySQL 的清单 6 条；`day1-result.txt` 112 行。
  - Day 2 `day2/SlowSql`：四条慢形状各自独立内存库 `w10slow1..4`，从只有主键起步；`day2-result.txt` 128 行。
  - Day 3 **`day3/BoardCheck` 35 条断言**（S1 列对号 4 / S2 10 案例 11 / S3 慢形状 15 / S4 边界 5），实测 **35/35、exit=0、连跑两遍逐字一致**；`day3-result.txt` 92 行；负向验证改坏 S2-2（`p2.scan == 2`→`1`）→ **34/35、exit=1**（`neg-src` 副本 + `cygpath -w`）。
  - `PROGRESS.md` **10/48**；W10 七格全勾、笔记 🟩；一句话总结**按 today.md 要求留学员**（W07~W09 封板时是填了，W10 这格空着）。
  - 新读数（Day 3 顺手验的）：**`LIMIT 20 OFFSET 90000` → 90020、`LIMIT 1 OFFSET 0` → 1**（`scan = OFFSET + LIMIT` 对任意 LIMIT 成立）；**`uid > 900` 不带 LIMIT 时与 `uid >= 900` 都是 10001**（前者命中 9900、后者 10000，差值恰好抵消）→ 边界现象只在「扫进区间末尾 / 提前停」的写法里显出来，带 `ORDER BY uid LIMIT 10` 才是 110 vs 10。
- **下一步：W11 Day 1 = MySQL 事务与锁**（`w11-mysql-transaction-lock/` 从 `.gitkeep` 建；七格：ACID / 隔离级别 / MVCC / 脏读·不可重复读·幻读 / 行锁 / 间隙锁；MySQL 仍 1045 → 开工先决定继续 H2 还是再试连；W07 已做过一版 H2 隔离级别实验，可复用思路但不能直接当 W11 结论）。
- **MySQL 装了但进不去**：`E:\MySQL\MySQL Server 8.0`，3306 在听，root 密码未知（全 `1045`）。**别重置**。MySQL 版验证脚本 `w09-mysql-index/mysql-verify.sql`（**11 段**：W09 九段 + W10 Day 1 + Day 2），等账号。
- 题库：Java基础 24 / Java并发 12 / Spring **35** / MySQL **8**。
- 待办：`pom.xml` 未用 mvn 验证（本机无 Maven）；`readOnly` 只对 H2 成立；`02-code/lab/` 剩 6 个空规划目录待定；覆盖索引 / 回表收益只推算（400 vs 0）。

## 目录职责

`00-plan/` 里程碑 ｜ `01-notes/stage1-basics/WNN-主题.md` 每周一份（全放 `stage1-basics/`）｜ `02-code/stage1-basics/wNN-topic/` 每周一个可运行工程，跨周实验放 `lab/` ｜ `03-project/` ｜ `04-interview/question-bank/` ｜ `05-resources/`

## 工程约定与环境

- 目录小写 ASCII `wNN-topic`；包名 `com.newt.java48.wNN`；Maven 布局不挪
- 没 Maven → `javac` + `run.bat`/`run.sh`；`-cp` 用 **Windows 分号**（Git Bash 里也别改冒号）
- w06 起 `run.sh` 短名按 class 是否存在在 day1..day5 里找；全名写 `day2.AspectOrder`
- JDK 17（也有 1.8/23/25）；中文要 `-encoding UTF-8` + `-Dfile.encoding=UTF-8`
- Bash 工具 PATH 可能坏：先 `export PATH="/c/Program Files/Java/jdk-17/bin:$PATH"`；`rm -rf out && javac` 那条命令自己也要 export（否则 JDK 23 编出 major 67）
- PowerShell 不回显 stdout → 写临时文件再 Read；读 JDK 源码 `jar xf src.zip`
- javac 中文报错是 GBK 乱码 → `-J-Duser.language=en -J-Duser.country=US`
- 加新文件后**必须刷新 `sources.txt`**（`find src/main/java -name "*.java" > sources.txt`）
- Bash heredoc 含大量反引号 / 引号会 `unexpected EOF` → 用 Write 写 `.java` / `.py` 再执行
- 笔记骨架：知识点 / 核心问题 / 代码·实验 / 踩坑 / 面试 / 一句话总结 / 打卡；「核心问题」留空给学员，答案写文末参考要点

## 依赖 / jar

- W05/W06 `lib/`（8 个）：Spring **5.3.39** core / beans / context / expression / aop + **spring-jcl** + `javax.annotation-api-1.3.2` + `aspectjweaver-1.9.7`
- W07/W08 `lib/`（11 个）：上面 8 个 + `spring-tx` + `spring-jdbc` + `h2-2.2.224`；W08 Day 3 起 12 个（+ `spring-web-5.3.39`，`RequestContextHolder` 在里面，不必引 servlet-api）
- **Spring 5 用 `javax.*`，6 才用 `jakarta.*`**（下错包不报错，注解静默不执行）；手写 CGLIB 包名是 `org.springframework.cglib`
- H2：W07 `mem:txdb`、W08 `mem:asyncdb`，都带 `DB_CLOSE_DELAY=-1`；`DriverManagerDataSource` 每次新开连接
- W09/W10 只有 `h2-2.2.224.jar` 一个 jar，不起 Spring；sources jar 按需下到 `/tmp/ssrc`

## 实测结论（按周，全文见各周笔记）

- **W01 集合**：`MyHashMap` 对拍 20 万次 0 不一致；「链表 8 转红黑树」缺两前提（容量 ≥ 64、key 可比较）。
- **W02 泛型/异常/Stream**：擦除擦实参留声明；CCE 抛在 get；包装是切栈，`finally` 里 `return` 才真吞异常；`Predicate.or().and()` 左结合；`toMap` 走 merge；`count()` 连 peek 一起跳过；`sorted()` 是空操作当上游带 SORTED。
- **W03 并发**：`count++` 四字节码，窗口 `iadd`→`putfield`；`synchronized(new Object())` 快 7 倍且丢 284 万；DCL 是引用先于构造发布（x86 测不出）；手写 AQS park 返回 ≠ 拿到锁（200 万次里 87500 次）。
- **W04 线程池/CF**：顺序 核心→队列→非核心→拒绝；**队列决定 max 是否生效**；submit 吞异常；CF 默认 commonPool；`allOf` 返回 null；`whenComplete` 抛异常时原始异常胜出。
- **W05 IOC/DI**：生命周期 ①构造→②BPP.before→③@PostConstruct→④afterPropertiesSet→⑤initMethod→⑥BPP.after；prototype 销毁 0 次；提前创建 → `not eligible for auto-proxying`；多候选字段名回退；集合不是兜底；`@Autowired` vs `@Resource` 内层同外层异（713 vs 332）。
- **W06 AOP**：代理在 `wrapIfNecessary:328`；`this.xxx()` 纯 JDK 代理即可证；`within(接口)` 命中 0；宽切点连 `@Bean` 方法都拦 → 容器起不来；`setOrder` 在裸代理白写；`toString` +1、equals/hashCode +0；CGLIB 是 Objenesis 空壳（构造器只跑 1 次）；封板 43/43。
- **W07 事务**：**「不滚」是主动提交**（`TransactionAspectSupport:684-689` else 里 commit）；判据 `DefaultTransactionAttribute:186`；传播本质是换不换连接；NESTED 在管理器层什么都没干（releaseSavepoint/rollback(sp)），`nestedTransactionAllowed` 默认开；注解查找四步，find 顺重写链与接口爬 → 接口/父类注解生效、重写不失效，唯一丢失是「类级在子类 + 方法继承自无注解父类」；非 public 一票否决；隔离只对 H2：RU 能脏读、RR/SER 写冲突 `40001`（文案 Deadlock）、写偏斜四级全没挡；封板 60/60。
- **W08 异步**：判据只有「方法体在哪个线程」；配了池 ≠ 池生效（多个 TaskExecutor 无 @Primary/不叫 taskExecutor → 静默回落 SimpleAsyncTaskExecutor）；子线程 active=false 看不见外层未提交行；`@Async`+`@Transactional` 同方法 → 异步在外、事务在内；void 异常只进一条 ERROR；InheritableThreadLocal 池复用读脏值；`TaskDecorator` 靠 `ThreadPoolTaskExecutor.initializeExecutor:252-272`；封板 20/20。
- **W09 索引（H2 2.2.224）**：`uid=42` 100001→101，**扫描 = 命中 + 1**；`ORDER BY uid LIMIT 10` 扫 10 + `index sorted`；`(a,b,cc)` 七种 WHERE 2/101/1001；四种失效全 100001；树高 2/3/4/4，每页 24~40 条、扇出 25；主表 key=主键值 value=整行，二级索引 key=索引列+rowid value=NULL；回表=`dataMap.get(rowid)`；400 vs 0 是推算不与 101 同表；封板 34/34。
- **W10 EXPLAIN（12-24 封板，H2 实测 + MySQL 待验）**：8.0 的 EXPLAIN 是 **12 列**（老十列 + `partitions`/`filtered`）；H2 只有 5 列有对应（table/key 可对、type 粗对、rows 仅量级、Extra 部分可对），7 列待验（id/select_type/partitions/possible_keys/key_len/ref/filtered）；`Plan` 字段只有 `node/scan/indexSorted/directLookup/raw`，无估算字段；H2 计划原文只有 `scanCount:`、无 `rows`；两个索引都在时原文只出现被选中的 `IX_UID`，不出现 `IX_STAT`（无候选索引概念）。10 案例：C1 100001/1000、C2 主键（`PRIMARY_KEY_5`，名字不进断言）2/1、C3 101/100、C4 601/600、C5 1001/10、C6 100001/1、C7 1113/1111、C8 10/10 + index sorted、C9 33335/33334、C10 101/100。四慢形状 before→建索引→对症：S1 100001→99001→901、S2 100001→33335→101/33、S3 100001→100001（失效）→改写 2/1 / 生成列 `code_u` 且必须改查（H2 无函数索引，表达式索引直接 SQLException）、S4 100001→90010 + index sorted→游标 10/10；OFFSET 0/10k/50k/90k → 10/10010/50010/90010（= OFFSET + LIMIT，无 +1；LIMIT 20 OFFSET 90000 → 90020）；严格大于多扫边界一整组（`>10` 99001 vs `>=11` 98901，`>990` 1001 vs `>=991` 901，带 LIMIT 10 的 `>900` 110 vs `>=900` 10）；**不带 LIMIT 的 `>900` 与 `>=900` 都是 10001**（边界现象要「提前停 / 扫到区间末」的写法才显出来）。

## 工作方式的硬教训

**先跑再说**
- **断言先于实测**；**断言红了先怀疑断言 / 脚手架**；一个读数不够就再加一个「只能有一种解释」的读数。
- **造对照组的底座必须干净**；两个变量必须真独立；造异常场景初始值贴边界。
- **长表格行做替换，`old_string` 必须带整行边界**（栽过三次）；改完 `grep -n` 看首尾。
- 别按上一个类的 API 猜这个类；常量先 grep 源码。
- **条数 / 文件数一律用命令数，别按增量推算**；改代码后重生成快照并核对行数与文件头。

**数字与测量**
- 不同脚手架的数字不能同表；开头 `warmup()`；**数字接近 0 一律当测量事故**。
- **推算和实测不许同表**（`[推算]` 写在输出那行）；H2 的 B 树数字不是 InnoDB 的。
- **会抖的输出不能当证据**（`$ProxyN`、`$$<hash>`、时间戳、线程数、conn hashCode）。
- 静态计数器 / 同一内存库跨段会污染 → 每段独立库或 `reset()`。
- 表格按显示宽度补空格（中文两格）；标签尽量 ASCII；**断言别钉比结论更死的字符串**（计划条件顺序随 WHERE 写法走）。
- 快照用直接 `java` + `-Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8`（`./run.sh` 会把 javac 两行打进去）；快照头两行是 `==================== dayN/Class ====================` + 空行。

**证据口径**
- 耗时不能当异步成功 / 索引收益；**配了中间件 ≠ 生效**（看查找链逐岔口）；`autocommit=true` 没 commit 也落库；报错文案 ≠ 含义（以错误码为准）；读数要带「哪条线程读的」。
- **永远绿的断言只是装饰**：封板第一条要能失败才叫证据。
- **负向验证要确认跑的是改坏的那份 class**：Windows 版 Java 不认 Git Bash `/tmp` 路径，用 `cygpath -w` 转。

**并发脚手架**
- 靠概率的实验不能当结论；先让人睡着再发生事件；`join`/`wait`/IO 不进 `synchronized`；自旋上限远大于等待时间；循环体里不放方法调用；验「不可见未提交」必须新开连接（`SingleConnectionDataSource(raw, true)`）。

**环境 / Spring**
- 收集多个编译错误按 javac 阶段拆文件；`getMethod` 只找 public。
- **包声明和文件位置能脱节**；「空目录扫描」查不出源文件放错工程 → 回归要顺带编译相邻工程。
- 栈帧行号指向调用点；查默认值看手上这个类；CGLIB 代理 `getTransaction/commit/rollback` 是 final，装电表覆写 `do*`。

## 断档口径

已多次断档（09-22→10-09、10-10→10-27、11-20→11-23、12-07→12-09、12-11→12-17、12-21→12-24）+ 周末空档。学员只说「把落后的补上」时：**按 MILESTONES 直接续做下一步 + 同步所有过期文件**，不问原因、不安排补课。

## 学员偏好

- 技术细节导向，不要冗长叙述；偏好「结论 + 实测数字 + 反直觉点」
- 「带我完成第 N 天」= 时间盒 + 可运行代码 + 笔记回填，不是讲一段道理
- 喜欢**反直觉但可验证**的结论；接受「物理原因」解释
- **写进笔记的文字要中国人易读**：大白话、短句、术语首次出现给中文解释，别堆英文
