# 项目长期记忆 · E:\Notes

## 这是什么

**Java 进阶学习工程**（每天 60 分钟，8K → 25K），NoteSync 同步 GitHub，iPad 上读。

**里程碑制，不是周次制。** 唯一进度来源 `00-plan/MILESTONES.md`；`today.md` 每日时间盒（开工先看、收工覆盖、末尾写「下一个时间盒」）；`java-48week-plan.md` 只是知识点字典；`PROGRESS.md` 只在封板时勾。

**三条规则**：① 60 分钟产出「知识点 / 代码 / 笔记」任意两样即算数，只有「没打开 IDE」才算失败；② **取消补课**，断档后从当天该做的那一小步接着走；③ 只细化当前与下一个里程碑。

## 当前状态（2026-12-28）

M0 封板 10-27 → M1 11-20 → M2 12-10 → W09 封板 12-18（34/34）→ W10 封板 12-24（35/35）→ **W11 封板 12-28（22/22）**。`PROGRESS.md` **11/48**，M3 只剩 W12 Redis。

- **W11（`w11-mysql-transaction-lock/`，7 java / 8 class，`lib/` 只有 h2-2.2.224.jar，不起 Spring）**：六格勾 4 格（ACID / 隔离级别 / MVCC / 三现象），**行锁 / 间隙锁 不勾**（等 MySQL）。
  - Day 1 三入口（AcidFour / IsolationView / MvccProbe）`day1-result.txt` 177 行；Day 2 两入口（MvccDeeper / LockScope）`day2-result.txt` 136 行；`mysql-verify.sql` 10 段两会话 `[待验]`；Day 3 `BoardCheck` **五段 22 条断言 22/22**（ACID 4 / 四级别×三现象 5 / MVCC 四追问 4 / 再深一层 5 / H2 锁口径 4），`day3-result.txt` 69 行，连跑三遍一致；负向改坏 S3-1 → 21/22、exit=1。
  - 结论（**全部 H2 2.2.224 内存库实测，MySQL 待验**）：ACID 回滚 2 写→0 留、CHECK 23513 / 主键 23505、未提交不可见、提交后换连接仍在；默认级别 2（RC）、设 RU 读回 1；RU 脏读 999→1000、RU/RC 不可重复读 1000→555 与幻读 2→3、RR/SER 全挡（快照）；MVCC 两版本并存、写不阻塞快照读只挡写同行与 `FOR UPDATE`（50200）、丢更新 RC 1100 / RR·SER 40001 留 555；Day 2：自改可见+定住快照、**ROLLBACK 后下一条 SELECT 是新事务**（555/1000）、RR `FOR UPDATE` 撞快照 40001 且事务不作废（RC 同句 555）、写冲突**按行**、**快照由事务第一条 SQL 定（写也算）**（修正 Day 1「第一条读」）、锁行不锁列、**无间隙锁**（范围锁挡不住 INSERT）、同主键先等锁 50200 后判唯一（回滚成功 / 提交 23505）、真互等 40001 整笔回滚。**同样 40001 有两种**：单写者无互等=快照写冲突，有环=真死锁。
- **下一步：W12 Redis 基础**（String/Hash/List/Set/ZSet、TTL、缓存、穿透/击穿/雪崩）；`w12-redis-basics/` 仍是 `.gitkeep`。本机 Redis 在 `C:\Program Files\Redis`，6379 在听但 `redis-cli ping` 回 `NOAUTH`（密码未知，别猜别改配置）；另见 `E:\apache-maven-3.9.9`（未验证能不能用）。
- **MySQL 装了但进不去**：`E:\MySQL\MySQL Server 8.0`（8.0.41），3306 在听；空密码 + root/123456/mysql/1234/password 全 1045。**别重置**。`w09-mysql-index/mysql-verify.sql` 11 段 + `w11/mysql-verify.sql` 10 段等账号。
- 题库：Java基础 24 / Java并发 12 / Spring 35 / MySQL **11**。
- 待办：`pom.xml` 未用 mvn 验证；`readOnly` 只对 H2 成立；`02-code/lab/` 6 个空规划目录待定；覆盖索引 / 回表收益只推算（400 vs 0）；W08 最后一格「接入自己的项目」故意不勾。

## 目录职责

`00-plan/` 里程碑 ｜ `01-notes/stage1-basics/WNN-主题.md` 每周一份（全放 `stage1-basics/`）｜ `02-code/stage1-basics/wNN-topic/` 每周一个可运行工程，跨周实验放 `lab/` ｜ `03-project/` ｜ `04-interview/question-bank/` ｜ `05-resources/`

## 工程约定与环境

- 目录小写 ASCII `wNN-topic`；包名 `com.newt.java48.wNN`；Maven 布局不挪
- 没 Maven → `javac` + `run.bat`/`run.sh`；`-cp` 用 **Windows 分号**；w06 起 `run.sh` 短名按 class 存在在 day1..day5 找，`run.bat` 只认 day1，跨天用全名
- JDK 17（也有 1.8/23/25）；中文要 `-encoding UTF-8` + `-Dfile.encoding=UTF-8`；Bash 先 `export PATH="/c/Program Files/Java/jdk-17/bin:$PATH"`（`rm -rf out && javac` 同一条命令也要）
- PowerShell 不回显 stdout → 写临时文件再 Read；javac 中文报错乱码加 `-J-Duser.language=en -J-Duser.country=US`
- 加新文件**必须刷新 `sources.txt`**（`find src/main/java -name "*.java" > sources.txt`）；Bash heredoc 含反引号会 `unexpected EOF` → 用 Write 写文件再 `cat >>`
- 快照用直接 `java` + `-Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8`（`./run.sh` 会把 javac 两行打进去）；文件头 `==================== dayN/Class ====================` + 空行
- 笔记骨架：知识点 / 核心问题 / 代码·实验 / 踩坑 / 面试 / 一句话总结 / 打卡；「核心问题」「一句话总结」按约定留空给学员，答案写文末「参考要点」

## 依赖 / jar

- W05/W06 `lib/`（8）：Spring **5.3.39** core/beans/context/expression/aop + spring-jcl + javax.annotation-api-1.3.2 + aspectjweaver-1.9.7
- W07/W08（11→12）：上面 8 + spring-tx + spring-jdbc + h2-2.2.224；W08 Day 3 起 + spring-web-5.3.39
- **Spring 5 用 `javax.*`，6 才 `jakarta.*`**；手写 CGLIB 包名 `org.springframework.cglib`
- W09/W10/W11 只有 `h2-2.2.224.jar` 一个 jar

## 实测结论（一句话版，全文见各周笔记）

- **W01 集合**：MyHashMap 20 万次对拍 0 不一致；「链表 8 转红黑树」缺两前提（容量 ≥ 64、key 可比较）。
- **W02 泛型/异常/Stream**：擦除擦实参留声明；CCE 抛在 get；包装是切栈，`finally` return 才真吞异常；`Predicate.or().and()` 左结合；`toMap` 走 merge；`count()` 连 peek 一起跳过；`sorted()` 上游带 SORTED 时空操作。
- **W03 并发**：`count++` 四字节码；`synchronized(new Object())` 快 7 倍且丢 284 万；DCL 引用先于构造发布（x86 测不出）；手写 AQS park 返回 ≠ 拿到锁（200 万次里 87500 次）。
- **W04 线程池/CF**：顺序 核心→队列→非核心→拒绝；队列决定 max 是否生效；submit 吞异常；CF 默认 commonPool；allOf 返回 null；whenComplete 抛异常原始异常胜出。
- **W05 IOC/DI**：生命周期 构造→BPP.before→@PostConstruct→afterPropertiesSet→initMethod→BPP.after；prototype 销毁 0 次；提前创建 → not eligible for auto-proxying；多候选字段名回退；集合不是兜底；@Autowired vs @Resource 内层同外层异（713 vs 332）；封板 23/23。
- **W06 AOP**：代理在 `wrapIfNecessary:328`；`this.xxx()` 纯 JDK 代理可证；`within(接口)` 命中 0；宽切点拦 `@Bean` 方法 → 容器起不来；`setOrder` 在裸代理白写；toString +1、equals/hashCode +0；CGLIB 是 Objenesis 空壳；封板 43/43。
- **W07 事务**：「不滚」是主动提交（684-689 else commit）；判据 `DefaultTransactionAttribute:186`；传播本质是换不换连接；NESTED 在管理器层什么都没干，`nestedTransactionAllowed` 默认开；注解查找四步 + find 顺重写链与接口爬 → 接口/父类注解生效、重写不失效，唯一丢失是「类级在子类+方法继承自无注解父类」；非 public 一票否决；隔离只对 H2：RU 脏读、RR/SER 40001、写偏斜四级全没挡；封板 60/60。
- **W08 异步**：判据只有「方法体在哪个线程」；配了池 ≠ 池生效（多 TaskExecutor 无 @Primary/不叫 taskExecutor → 静默回落 SimpleAsyncTaskExecutor）；子线程 active=false 看不见外层未提交行；`@Async`+`@Transactional` 同方法 → 异步在外、事务在内；void 异常只进一条 ERROR；InheritableThreadLocal 池复用读脏值；TaskDecorator 靠 `ThreadPoolTaskExecutor.initializeExecutor:252-272`；封板 20/20。
- **W09 索引（H2）**：`uid=42` 100001→101（**扫描=命中+1**）；`ORDER BY uid LIMIT 10` 扫 10 + index sorted；`(a,b,cc)` 七种 WHERE 2/101/1001；四种失效全 100001；树高 2/3/4/4、每页 24~40、扇出 25；主表 key=主键 value=整行，二级索引 key=索引列+rowid value=NULL；回表=`dataMap.get(rowid)`；400 vs 0 是推算；封板 34/34。
- **W10 EXPLAIN（H2 实测，MySQL 待验）**：8.0 是 **12 列**；H2 只有 5 列对应、7 列待验；`Plan` 只有 node/scan/indexSorted/directLookup/raw；10 案例（100001/1000、主键 2/1、101/100、601/600、1001/10、100001/1、1113/1111、10 + index sorted、33335/33334、101/100）；四慢形状 S1 100001→99001→901、S2 →33335→101/33、S3 失效→改写 2/1 或生成列 `code_u`（H2 无函数索引）、S4 →90010 + index sorted→游标 10/10；OFFSET 扫描 = OFFSET+LIMIT 无 +1；严格大于多扫边界一整组（带 LIMIT 才显 110 vs 10，不带都是 10001）；封板 35/35。
- **W11 事务（H2 实测，MySQL 待验）**：见上「当前状态」；封板 22/22。

## 工作方式的硬教训

- **先跑再说**：断言先于实测；断言红了先怀疑断言/脚手架；对照组底座干净、两变量真独立；**长表格行做 Edit 必须带整行边界**（栽过三次）；别按上个类的 API 猜；**条数/文件数一律用命令数**；改代码后重生成快照并核对行数。
- **数字与证据**：不同脚手架数字不同表，先 warmup，接近 0 视为测量事故；推算与实测不同表（标 `[推算]`）；会抖的值不进断言（`$ProxyN`、`$$<hash>`、时间戳、线程数、conn hash、自动约束名、`{0}` 文案）；静态计数器 / 内存库每段独立；表格按显示宽度补空格（中文两格）；断言只钉错误码不钉文案、不钉谁被回滚；**永远绿的断言只是装饰**，负向验证要确认跑的是改坏那份 class（`cygpath -w`）。
- **证据口径**：耗时不能当异步/索引证据；配了中间件 ≠ 生效；autocommit 没 commit 也落库；报错文案 ≠ 含义（以错误码为准）；读数带「哪条线程读的」。
- **并发脚手架**：靠概率的实验不算结论；先让人睡着再发生事件；join/wait/IO 不进 synchronized；自旋上限远大于等待时间；循环体里不放方法调用；验「不可见未提交」必须新开连接；多线程结果先写数组、join 后统一打印。
- **环境 / Spring**：收集多个编译错误按 javac 阶段拆文件；`getMethod` 只找 public；包声明与文件位置能脱节，「空目录扫描」查不出源文件放错工程（回归顺带编译相邻工程）；栈帧行号指向调用点；查默认值看手上这个类；CGLIB 代理 `getTransaction/commit/rollback` 是 final，装电表覆写 `do*`。

## 断档口径

已多次断档（09-22→10-09、10-10→10-27、11-20→11-23、12-07→12-09、12-11→12-17、12-21→12-24、12-25→12-28）+ 周末空档。学员只说「把落后的补上」时：**按 MILESTONES 直接续做下一步 + 同步所有过期文件**，不问原因、不安排补课。

## 学员偏好

- 技术细节导向，不要冗长叙述；偏好「结论 + 实测数字 + 反直觉点」
- 「带我完成第 N 天」= 时间盒 + 可运行代码 + 笔记回填，不是讲一段道理
- 喜欢**反直觉但可验证**的结论；接受「物理原因」解释
- **写进笔记的文字要中国人易读**：大白话、短句、术语首次出现给中文解释，别堆英文

## 自动化执行备忘

每日自动化（`automations/b80b478f…/memory.md` 记每次执行）：① 先回归（清空 out 重编当前工程 + 跑入口，顺带相邻工程 `BoardCheck`）② 扫 `01-notes` 未勾项与 `02-code` 空目录 ③ 按 `today.md` 时间盒推进 ④ 同步 笔记 / 题库 / PROGRESS / today.md / MILESTONES / README ⑤ 写记忆 ⑥ 发 automation result + present_files。
封板周末尾：笔记标 🟩 + Day N 整节（含「封板为什么写成断言 / 几段几条 / 实测与负向验证 / 收口」）+ 参考要点 +Q + 踩坑/面试计数用命令数 + 打卡；`PROGRESS.md` 勾周；题库 Q 头部索引别忘了。
