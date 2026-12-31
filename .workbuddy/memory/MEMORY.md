# 项目长期记忆 · E:\Notes

## 这是什么

**Java 进阶学习工程**（每天 60 分钟，8K → 25K），NoteSync 同步 GitHub，iPad 上读。

**里程碑制，不是周次制。** 唯一进度来源 `00-plan/MILESTONES.md`；`today.md` 每日时间盒（开工先看、收工覆盖、末尾写「下一个时间盒」）；`java-48week-plan.md` 只是知识点字典；`PROGRESS.md` 只在封板时勾（现 **12/48**）。

**三条规则**：① 60 分钟产出「知识点 / 代码 / 笔记」任意两样即算数，只有「没打开 IDE」才算失败；② **取消补课**，断档后从当天该做的那一小步接着走；③ 只细化当前与下一个里程碑。

## 当前状态（2026-12-31）

**M0 10-27 → M1 11-20 → M2 12-10 → M3 12-31 全部封板**。当前焦点 **M4 · 线上能力**（JVM 排查 / MQ / Linux / Docker），**下一步 = W13 Day 1 JVM 内存**：`02-code/stage2-advanced/w13-jvm-memory/` 只有 `.gitkeep`（开工先删再建；纯 JDK 17、不需要 jar，`-cp out` 即可）。时间盒见 `today.md` 末尾 / `MILESTONES.md` 尾部。

- **W12 Redis 已封板（12-31，7 java / 11 class，`lib/` 6 jar，`w12-redis-basics/`）**：
  - 环境：本机 Redis **5.0.14**（`C:\Program Files\Redis`）；6379 有密码（只读看过，没写）；实验另起 **6380**（`--save "" --appendonly no --maxmemory 64mb --maxmemory-policy noeviction`，无密码不落盘，dir `/tmp/redis6380`）；**开工先 `redis-cli -p 6380 ping`，不通就后台拉起**。Maven 3.9.9（`E:\apache-maven-3.9.9`）能拉依赖；lib 6 jar：Jedis 5.1.0 + commons-pool2 + json + gson + slf4j-api + slf4j-nop。
  - Day 1（12-29）：`day1/RedisTypes` + `day1/RedisTtl`，`day1-result.txt` 126 行。数字也是字符串（非数字 `INCR` 报 `ERR value is not an integer...`）；`HGETALL` 无序；`LPUSH 1 2 3`→`[3,2,1]`、弹空 `TYPE=none`；`SDIFF` 有方向；ZSet 升序、重复 `ZADD` 返回 0（只改分）；TTL 正数/-1/-2；普通 `SET` 清 TTL；`KEEPTTL` 5.0.14 报 `ERR syntax error`；TTL 四舍五入到秒（`PEXPIRE 1900`→2、`300`→0 但键在）；过期按整个键；`SET lock token NX EX` OK/null。
  - Day 2（12-30）：`day2/CachePattern` + `day2/CacheBreak`，`day2-result.txt` 70 行。读 10 次 `dbReads=1`；先更库再删缓存 → 回源 120 `dbReads=2`；先删缓存再更库 → 缓存 100 ≠ DB 120；先更库再删缓存也有在途读窗口（`DEL -> 0` 砍空）→ 延迟双删 `DEL -> 1` 才一致；穿透 100→1（空串 `SETEX 30 ""`；无 RedisBloom 只记机制）；击穿 8→1（`SET NX EX 5` + 锁内双检 + 轮询）；雪崩 50→10（`30 + Random(20261230L).nextInt(10)`，最挤 34 秒 10 个）。
  - Day 3（12-31）：`day3/BoardCheck` 四段 **19 条断言 19/19**（五数据类型 5 / TTL 5 / 旁路缓存与两种删除顺序 5 / 穿透·击穿·雪崩 4），只钉区间/档位/固定种子；负向改坏 S1-5 → 18/19 exit=1（`cygpath -w`）；`day3/LockForeshadow`：锁过期业务没跑完（EX 1 等 1300ms 后 B 得 OK，对照锁 3 秒业务 400ms 得 null）、删了别人的锁（A 直接 `DEL` 返回 1，C 再抢 OK）、Lua 比对 token 再删（过期 token → 0、自己 token → 1）；`day3-result.txt` **85 行**，三遍一致。笔记 W12 🟩（Day1~3 整节 + 踩坑 11 + 面试 21 + 参考要点 Q1~Q3）；`Redis.md` 3 题。
- **W11 已封板（12-28，H2 口径，7 java / 8 class，`lib/` 只有 h2-2.2.224.jar）**：六格勾 4 格，**行锁 / 间隙锁 不勾**（等 MySQL）。回滚 2 写→0 留、CHECK 23513 / PK 23505、未提交不可见、提交后换连接仍在；默认 RC，RU 脏读 999→1000、RU/RC 不可重复读 1000→555 与幻读 2→3、RR/SER 全挡（快照）；MVCC 两版本并存、写不阻塞快照读只挡写同行与 `FOR UPDATE`（50200）、丢更新 RC 1100 / RR·SER 40001 留 555；`ROLLBACK` 后下一条 SELECT 是新事务；RR `FOR UPDATE` 撞快照 40001 事务不作废（RC 555）；写冲突按行；**快照由第一条 SQL 定（写也算）**；无间隙锁；同主键先等锁 50200 后判唯一；真互等 40001 整笔回滚；同样 40001 有两种（快照写冲突 / 真死锁）。`BoardCheck` 22/22；`mysql-verify.sql` 10 段待验。
- **MySQL 装了进不去**：`E:\MySQL\MySQL Server 8.0`（8.0.41），3306 在听；空密码 + root/123456/mysql/1234/password 全 1045。**别重置**。`w09/mysql-verify.sql` 11 段 + `w11/mysql-verify.sql` 10 段等账号。
- 题库：Java基础 24 / Java并发 12 / Spring 35 / MySQL 11 / Redis 3。
- 待办：`pom.xml` 未用 mvn 验证；`readOnly` 只对 H2 成立；`02-code/lab/` 空规划目录待定；覆盖索引 / 回表收益只推算（400 vs 0）；W08 最后一格「接入自己的项目」故意不勾；6380 手工起（重启要重拉）；布隆过滤器 / 逻辑过期只记机制。

## 目录职责

`00-plan/` 里程碑 ｜ `01-notes/stage1-basics/WNN-主题.md`（W01–W12）与 `stage2-advanced/`（W13 起）每周一份 ｜ `02-code/stage1-basics/wNN-topic/`（W13 起 `stage2-advanced/`）每周一个可运行工程，跨周实验放 `lab/` ｜ `03-project/` ｜ `04-interview/question-bank/` ｜ `05-resources/`

## 工程约定与环境

- 目录小写 ASCII `wNN-topic`；包名 `com.newt.java48.wNN`；Maven 布局不挪
- 没 Maven → `javac` + `run.bat`/`run.sh`；`-cp` 用 **Windows 分号**；w06 起 `run.sh` 短名按 class 存在在 day1..day5 找，`run.bat` 只认 day1，跨天用全名
- JDK 17（也有 1.8/23/25）；中文要 `-encoding UTF-8` + `-Dfile.encoding=UTF-8`；Bash 先 `export PATH="/c/Program Files/Java/jdk-17/bin:$PATH"`（`rm -rf out && javac` 也要）；PowerShell 不回显 stdout → 写临时文件再 Read；javac 报错乱码加 `-J-Duser.language=en -J-Duser.country=US`
- 加新文件**必须刷新 `sources.txt`**（`find src/main/java -name "*.java" > sources.txt`）；Bash heredoc 含反引号 / 引号会 `unexpected EOF` → 用 Write 写文件再跑
- 快照用直接 `java` + `-Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8`（`./run.sh` 会把 javac 两行打进去）；文件头 `==================== dayN/Class ====================` + 空行（**斜杠不是点**）
- 笔记骨架：知识点 / 核心问题 / 代码·实验 / 踩坑 / 面试 / 一句话总结 / 打卡；「核心问题」「一句话总结」留空给学员，答案写文末「参考要点」

## 依赖 / jar

- W05/W06 `lib/`（8）：Spring **5.3.39** core/beans/context/expression/aop + spring-jcl + javax.annotation-api-1.3.2 + aspectjweaver-1.9.7
- W07/W08（11→12）：上面 8 + spring-tx + spring-jdbc + h2-2.2.224；W08 Day 3 起 + spring-web-5.3.39
- **Spring 5 用 `javax.*`，6 才 `jakarta.*`**；手写 CGLIB 包名 `org.springframework.cglib`
- W09/W10/W11 只有 `h2-2.2.224.jar`；W12 6 个（Jedis 5.1.0 + 依赖 + slf4j-nop）；W13 起纯 JDK 不建 `lib/`

## 实测结论（一句话版，全文见各周笔记）

- **W01 集合**：MyHashMap 20 万次对拍 0 不一致；链表 8 转红黑树缺两前提（容量 ≥ 64、key 可比较）。
- **W02 泛型/异常/Stream**：擦除擦实参留声明；CCE 抛在 get；`finally` return 才真吞异常；`Predicate.or().and()` 左结合；`toMap` 走 merge；`count()` 连 peek 一起跳过；`sorted()` 上游带 SORTED 时空操作。
- **W03 并发**：`count++` 四字节码；`synchronized(new Object())` 快 7 倍且丢 284 万；DCL 引用先于构造发布（x86 测不出）；手写 AQS park 返回 ≠ 拿到锁。
- **W04 线程池/CF**：顺序 核心→队列→非核心→拒绝；队列决定 max 是否生效；submit 吞异常；CF 默认 commonPool；whenComplete 抛异常原始异常胜出。
- **W05 IOC**：生命周期 构造→BPP.before→@PostConstruct→afterPropertiesSet→initMethod→BPP.after；prototype 销毁 0 次；@Autowired vs @Resource 内层同外层异（713 vs 332）；封板 23/23。
- **W06 AOP**：代理在 `wrapIfNecessary:328`；`this.xxx()` 纯 JDK 代理可证；`within(接口)` 命中 0；宽切点拦 `@Bean` 方法容器起不来；`setOrder` 裸代理白写；CGLIB Objenesis 空壳；封板 43/43。
- **W07 事务**：不滚是主动提交（684-689）；传播本质是换不换连接；NESTED 管理器层什么都没干；注解查找顺重写链爬（接口/父类注解生效、重写不失效，唯一丢失 = 类级在子类+方法继承自无注解父类）；非 public 一票否决；封板 60/60。
- **W08 异步**：判据只有「方法体在哪个线程」；多 TaskExecutor 无 @Primary 静默回落 SimpleAsyncTaskExecutor；子线程 active=false；`@Async`+`@Transactional` 异步在外事务在内；void 异常只进一条 ERROR；InheritableThreadLocal 池复用读脏值；封板 20/20。
- **W09 索引（H2）**：`uid=42` 100001→101（**扫描=命中+1**）；`ORDER BY uid LIMIT 10` 扫 10 + index sorted；`(a,b,cc)` 七种 WHERE 2/101/1001；四种失效全 100001；树高 2/3/4/4、每页 24~40、扇出 25；主表 key=主键 value=整行，二级索引 key=索引列+rowid value=NULL；回表=`dataMap.get(rowid)`；400 vs 0 是推算；封板 34/34。
- **W10 EXPLAIN（H2）**：8.0 是 12 列、H2 只 5 列对应；10 案例（100001/1000、2/1、101/100、601/600、1001/10、100001/1、1113/1111、10+index sorted、33335/33334、101/100）；四慢形状 S1 →99001→901、S2 →33335、S3 失效→改写 2/1 或生成列 `code_u`、S4 →90010→游标 10/10；OFFSET 扫 = OFFSET+LIMIT 无 +1；封板 35/35。
- **W11 事务（H2）**：见上；封板 22/22。
- **W12 Redis（真 5.0.14 6380）**：见上；封板 19/19。Jedis 5.1.0 `ttl()` 返回 `long`；`eval(String, int, String...)` 返回 `Object`。

## 工作方式的硬教训

- **先跑再说**：断言先于实测；断言红了先怀疑断言/脚手架；对照组底座干净、两变量真独立；**长表格行做 Edit 必须带整行边界**；别按上个类的 API 猜（`javap` 对一眼）；**条数/文件数一律用命令数**；改代码后重生成快照并核对行数。
- **改老文件别伤历史**：`MILESTONES.md` 是 **CRLF**，改写用 python 按行号 / 整行定位（显式 `\r\n`，写完数 `\r\n` 与 lone `\n`）；**不要全局 `replace("踩坑 6 条", …)`**（会误伤历史行）；python heredoc 含引号易 `unexpected EOF` → Write 写 `.py` 再跑；改完用 `git diff @@` 复核只剩预期 hunk。
- **数字与证据**：不同脚手架数字不同表，先 warmup，接近 0 视为测量事故；推算与实测不同表（标 `[推算]`）；会抖的值不进断言（`$ProxyN`、`$$<hash>`、时间戳、线程数、conn hash、自动约束名、`{0}` 文案）；跟时间有关的读数只钉区间/档位（`1~10`、`-1`、`-2`、`2`、`0`）；静态计数器 / 内存库每段独立；表格按显示宽度补空格；断言只钉错误码不钉文案；**永远绿的断言只是装饰**，负向验证要 `cygpath -w` 确认跑的是改坏那份 class。
- **证据口径**：耗时不能当异步/索引证据；配了中间件 ≠ 生效；autocommit 没 commit 也落库；报错文案 ≠ 含义（以错误码为准）；读数带「哪条线程读的」。
- **并发脚手架**：靠概率的实验不算结论；先让人睡着再发生事件；join/wait/IO 不进 synchronized；自旋上限远大于等待时间；循环体里不放方法调用；验「不可见未提交」必须新开连接；多线程结果先写数组、join 后统一打印；主线程不在并发段占连接（池子会借满）。
- **环境 / Spring**：收集多个编译错误按 javac 阶段拆文件；`getMethod` 只找 public；包声明与文件位置能脱节（回归顺带编译相邻工程）；栈帧行号指向调用点；CGLIB 代理 `getTransaction/commit/rollback` 是 final；快照生成脚本里文件头 `cls.replace(".", "/")`。

## 断档口径

已多次断档（09-22→10-09、10-10→10-27、11-20→11-23、12-07→12-09、12-11→12-17、12-21→12-24、12-25→12-28）+ 周末空档。学员只说「把落后的补上」时：**按 MILESTONES 直接续做下一步 + 同步所有过期文件**，不问原因、不安排补课。

## 学员偏好

- 技术细节导向，不要冗长叙述；偏好「结论 + 实测数字 + 反直觉点」
- 「带我完成第 N 天」= 时间盒 + 可运行代码 + 笔记回填，不是讲一段道理
- 喜欢**反直觉但可验证**的结论；接受「物理原因」解释
- **写进笔记的文字要中国人易读**：大白话、短句、术语首次出现给中文解释，别堆英文

## 自动化执行备忘

每日自动化（`automations/b80b478f…/memory.md` 记每次执行）：① 先回归（起 6380 → 清空 out 重编当前工程 + 跑全部入口与快照逐字一致，顺带相邻工程断言：w11 22/22、w10 35/35、w09 34/34、w08 `AsyncBoard` 20/20、w07 60/60）② 扫 `01-notes` 未勾项与 `02-code` 空目录 / `.gitkeep` ③ 按 `today.md` 时间盒推进 ④ 同步 笔记 / 题库 / PROGRESS / today.md / MILESTONES / README ⑤ 写日志 + 压 MEMORY ⑥ 发 automation result + present_files。
封板周末尾：笔记标 🟩 + Day N 整节（封板为什么写成断言 / 几段几条 / 实测与负向验证 / 收口）+ 参考要点 +Q + 踩坑/面试计数用命令数 + 打卡；`PROGRESS.md` 勾周；题库 Q 头部索引别忘了；MILESTONES 收尾三件：进展表新行、封板段、末尾「下一个时间盒」块（别让它过期停在上上个时间盒）。
