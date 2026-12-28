# 项目长期记忆 · E:\Notes

## 这是什么

**Java 进阶学习工程**（每天 60 分钟，8K → 25K），NoteSync 同步 GitHub，iPad 上读。

**里程碑制，不是周次制。** 唯一进度来源 `00-plan/MILESTONES.md`；`today.md` 每日时间盒（开工先看、收工覆盖、末尾写「下一个时间盒」）；`java-48week-plan.md` 只是知识点字典；`PROGRESS.md` 只在封板时勾。

**三条规则**：① 60 分钟产出「知识点 / 代码 / 笔记」任意两样即算数，只有「没打开 IDE」才算失败；② **取消补课**，断档后从当天该做的那一小步接着走；③ 只细化当前与下一个里程碑。

## 当前状态（2026-12-28）

M0 封板 10-27 → M1 封板 11-20 → M2 封板 12-10 → W09 封板 12-18（34/34）→ W10 封板 12-24（35/35）→ **W11 Day 1 完成 12-25、Day 2 完成 12-28（进行中，4/6 格）**。M3 数据层进行中。

- **W10 已封板（12-24）**：`w10-explain/` 5 java / 7 class，`lib/` 只有 h2（不起 Spring）；`ExplainCases` 12 列对号 / 10 案例 / 只能等 MySQL 清单 6 条；`SlowSql` 四条慢形状（`day1-result.txt` 112 行、`day2-result.txt` 128 行）；`day3/BoardCheck` **35 条断言 35/35**、负向改坏 S2-2 → 34/35、exit=1。`PROGRESS.md` **10/48**；W10 七格全勾、🟩；一句话总结按 today.md 留学员。
- **W11 Day 1 完成（12-25）**：`w11-mysql-transaction-lock/` 从 `.gitkeep` 建，`lib/` 仍只有 `h2-2.2.224.jar`（不起 Spring）；`support/Db`（开库 / 设级别 / account 带 `CHECK (balance >= 0)` / 报错截断 / 排版）；`day1-result.txt` **177 行**（连跑两遍逐字一致）。
  - `day1/AcidFour`：原子性 2 条写回滚 → 0 条留（事务内自己读 700/900、旁观 1000/1000；回滚后都 1000/1000；提交后都 700/900）；一致性 转账总额 2000、`balance=-1` 23513、重复主键 23505；隔离性 未提交 1000 → 提交后 800、最终 800/1200；持久性 提交 888 关连接新连接仍 888、回滚 111 不留、autocommit 222 可见（内存库只到「跨连接可见」，掉电持久待 MySQL）。
  - `day1/IsolationView`：H2 默认 2（RC）、设 RU 读回 1；矩阵：脏读 RU 发生（999→1000）其余挡；不可重复读 RU/RC 发生（1000→555）；幻读 RU/RC 发生（2→3）；RR/SER 三样全挡（快照实现挡幻读，MySQL 间隙锁机制不同 `[待验]`）。
  - `day1/MvccProbe`：两版本并存（提交前都 1000；提交后 RC/旁观 1100、RR 1000，RR commit 后才 1100）；写者持 777 未提交时普通 SELECT 读 1000 不等锁，UPDATE 同行 / `SELECT ... FOR UPDATE` 等 500ms 报 **50200**，改另一行成功提交 → 写只挡写同行与当前读；RR 快照定在**第一条读**（c1 未读时 c2 提交 444 → 首读 444；再提交 333 仍 444；自己 commit 后才 333）；丢失更新 RC 覆盖成 1100，RR/SER 报 **40001**（文案 Deadlock detected，实为快照写冲突）留 555。
- **W11 Day 2 完成（12-28，进行中）**：工程 **6 java / 7 class**；新增 `day2/{MvccDeeper,LockScope}` + `day2-result.txt` **136 行**（两遍一致，D 段两线程连跑 5 遍一致）+ `mysql-verify.sql`（10 段两会话 `[待验]`）。**4/6 格已勾（本次勾 MVCC）；行锁 / 间隙锁 不勾（等 MySQL）**。
  - `MvccDeeper`：A 三个视角（自改 id2=800 读到 800、w 提交 id1=555 仍读 1000；**ROLLBACK 后下一条 SELECT 是新事务，读 555/1000**）；B 当前读撞快照（RR 首读 1000 → w 提交 555 → 普通 SELECT 1000 → `FOR UPDATE` 报 **40001**（快照写冲突、非互等、非超时）→ 之后仍 1000、commit 成功、commit 后 555；RC 同句 555）；C 写冲突按行（RR 下 w 改 id2 时 c1 写 id1 成功 1100/555；w 改 id1 时 c1 写 id1 报 40001 留 555；RC 同交错 1100）；D **快照由第一条 SQL 定（写也算）**：先 UPDATE id2=800、w 提交 555、首次 SELECT 读 id1 仍 1000、commit 后 555（修正 Day 1「第一条读」说法；`setAutoCommit(false)` 不算）。
  - `LockScope`：A 锁行不锁列（c1 改 id1.balance 未提交，c2 改 id1.owner 也 50200；改 id2 成功）；B 没有间隙锁（范围当前读 / 范围写未提交时 c2 `INSERT id=3=500` 成功，改已有 id2 才 50200）；C 同主键插入先等锁（50200，文案 `{0}`）后判唯一（前一个回滚 → 成功；前一个提交 → 23505）；D 真互等死锁（两线程各持一行互要对方，后发起那条 40001 Deadlock detected 整笔回滚、id2=800 也没了；先发起提交后 700/701）。
- **下一步：W11 Day 3 = 收尾封板**（`day3/BoardCheck` 只钉稳定读数 + 负向验证 + 笔记 🟩 + `PROGRESS.md` 11/48 + `MySQL.md` Q11；行锁 / 间隙锁两格仍不勾，等 MySQL 账号跑 `mysql-verify.sql`）。
- **MySQL 装了但进不去**：`E:\MySQL\MySQL Server 8.0`（8.0.41），3306 在听，root 未知（空密码 + root/123456/mysql/1234/password 全 1045）。**别重置**。`w09-mysql-index/mysql-verify.sql` 11 段 + `w11-mysql-transaction-lock/mysql-verify.sql` 10 段等账号。
- 题库：Java基础 24 / Java并发 12 / Spring **35** / MySQL **10**。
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
- W09/W10/W11 只有 `h2-2.2.224.jar` 一个 jar，不起 Spring；sources jar 按需下到 `/tmp/ssrc`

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

- **W11 事务（12-25 Day 1，H2 2.2.224 实测 + MySQL 待验）**：ACID 四个最小实验（回滚 2 写→0 留；CHECK 23513 / 主键 23505；未提交别人读旧值；提交后跨连接可见，内存库不验掉电）。四级别 × 三现象：RU 脏读 999→1000、RU/RC 不可重复读 1000→555、RU/RC 幻读 2→3；RC 起挡脏读、RR/SER 三样全挡（H2 快照实现；MySQL InnoDB RR 靠间隙锁，待验）。MVCC：提交前都读 1000，提交后 RC/旁观 1100、RR 仍 1000（RR commit 后才 1100）；写者未提交 777 时普通 SELECT 读 1000 不等锁，写同行 / `FOR UPDATE` 等锁 500ms 报 50200，改另一行成功 → 写只挡写同行与当前读；RR 快照定在第一条读（c1 未读时 c2 提交 444 → 首读 444）；丢失更新 RC 覆盖 1100、RR/SER 40001（H2 文案写 Deadlock detected，实为快照写冲突）留 555。
- **W11 Day 2（12-28，H2 实测 + MySQL 待验）**：事务 = 自己改动 + 定住快照；**ROLLBACK 后下一条 SELECT 是新事务**（读 555/1000）；RR 的 `FOR UPDATE` 撞上「快照后被提交改过的行」报 **40001**（快照写冲突，RC 同句 555，commit 仍成功）；写冲突**按行**（w 改 id2 时 c1 写 id1 成功 1100/555）；**快照由第一条 SQL 定（写也算）**（先 UPDATE 再首读仍是 1000 → 修正 Day 1「第一条读」）；H2 无间隙锁（范围当前读/范围写未提交，同范围 INSERT 新行成功）；同主键并发插入先等锁 50200 后判唯一（提交后 23505）；真互等 40001 整笔回滚（与单写者 40001 同名不同因）。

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
- 多线程段的结果先写进数组、`join()` 后统一打印（线程直接 print 会让快照行序抖，两遍不一致）；谁被选中回滚是实现的判法，别当规律。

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
