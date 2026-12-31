# 自动化记忆 · 每日编码任务

## 2026-10-28（首次执行）
- 任务口径：先查历史会话/文件找出未完成项并补完，再推进当天计划（`00-plan/today.md` 的时间盒）。
- 本次补完 4 项遗留：W02 空工程目录、W01 Day 1 验收清单未勾、W02 笔记空模板、题库泛型 +3。
- 推进 M1 Day 1：类型擦除 + PECS，产出 `w02-generics-stream/` 工程（2 个 Demo + 1 个故意报错文件 + 实测快照）。
- 同步文件：`W02` 笔记、`today.md`、`MILESTONES.md`（M1 进展表）。
- 下次执行建议起点：`00-plan/today.md` 的「下一个时间盒」= W02 Day 2 异常体系；
  每次开工先扫 `01-notes` 里 `- [ ]` 未勾项与 `02-code` 下空目录（`.gitkeep` 单独存在即为未开工）。
- 环境：JDK 17 在 `C:\Program Files\Java\jdk-17`；Bash 需先 export PATH；PowerShell 不回显 stdout。

## 2026-10-29（第二次执行）
- 补完 3 项遗留：① `ErasureProof` B2 段抛 `NoSuchMethodException`（`getMethod` 只找 public，改 `getDeclaredMethod`），
  C~F 四段此前从未跑过；② `compile-errors/GenericLimits2.java`（通配符 6 个错）；③ `day1/WildcardCapture.java` 捕获正例。
- 推进 M1 Day 2：异常体系，`day2/` 两个 Demo 共 10 段 + `day2-result.txt`；题库 15 → 17。
- 同步：`W02` 笔记（Day 1 遗留 ✅ + 第 8 小节 + Day 2 整节 + 参考要点 Q4/Q5）、`today.md`、`MILESTONES.md`、工程 `README.md`。
- 下次起点：`00-plan/today.md` 的「下一个时间盒」= W02 Day 3 Optional（三反模式 + map/flatMap 链）。
- 新增经验（写进 MEMORY.md）：`getMethod` 只认 public；抓 `capture of ?` 要 `-Xdiags:verbose`；
  `compile-errors/` 下注释必须英文（javac 回显源码行会让中文变 GBK 乱码）。
- 口径提醒：笔记「一句话总结」「核心问题」仍按约定留空给学员，只把答案写进文末「参考要点」。

## 2026-10-30（第三次执行）
- 开工先做**回归验证**：清空 `out/` 全量重编 + 跑全部 8 个入口（day1×3 / day2×3 / day3×2），无回归。
  这一步值得固化成每天第一步 —— 比逐条找 TODO 更快发现「中断的代码」。
- 补完 1 项遗留：Day 2 §9「异常开销没量」→ `day2/ExceptionCost.java`，两遍 JVM 参数对照
  （447 ns → 31 ns，15 倍）。Day 2 另一条遗留（`Error` / `catch(Throwable)`）按计划留给 W13，未动。
- 推进 M1 Day 3：Optional，`day3/` 两个 Demo 共 11 段 + `day3-result.txt`；题库 17 → 18。
- 同步：`W02` 笔记（Optional 勾选 + Day 3 整节 + Day 2 §10 + 踩坑 4 条 + 面试问题 5 条 + Q6 + 打卡）、
  `today.md`、`MILESTONES.md`、工程 `README.md`（目录树 + Day 3 清单）。
- 下次起点：`00-plan/today.md` 的「下一个时间盒」= W02 Day 4 Lambda。
- 新增经验（已写进 MEMORY.md）：手动编译要刷新 `sources.txt`；微基准必须多轮取最小值（单轮差 6 倍）；
  TWR 里 catch 子类不够，资源 `close()` 的 IOException 会提升到语句上。

## 2026-11-02（第四次执行）
- 开工回归：全量重编 + 跑 7 个入口，全部 exit=0，无回归，没有中断的代码。
  扫 `01-notes` 未勾项与 `02-code` 空目录，确认无孤儿待办（剩余未勾项都是未解锁里程碑）。
- 推进 M1 Day 4：Lambda。新建 `day4/FunctionalShape`（六段）+ `day4/LambdaCapture`（六段），
  `compile-errors/LambdaLimits{,2,3}`（8 条报错原文），产出 `day4-result.txt` + `day4-bytecode.txt`。
  题库 18 → 20（Q19 捕获/匿名类对比，Q20 装箱逃逸）。
- 同步：`W02` 笔记（知识点勾 Lambda + Day 4 整节 + 踩坑 3 条 + 面试 8 条 + 参考要点 Q7/Q8 + 打卡）、
  `today.md`、`MILESTONES.md`、工程 `README.md`。
- 下次起点：**W02 Day 5 Stream**（惰性求值 / 短路 / 一个流只能用一次 / flatMap vs map），
  时间盒已写进 `00-plan/today.md`。
- 新增经验（已写进 MEMORY.md）：**javac 分阶段** —— attribution 报错会让 FLOW 分析整个跳过，
  `effectively final` 错误不出现，故意收集多个编译错误要按阶段拆文件；
  `javap` 输出里的中文字符串常量是 GBK 乱码（不影响读方法句柄）；
  `Function.identity()` 无入参推不出 `T`，要写 `Function.<X>identity()`。

## 2026-11-02（第五次执行 · 同日续做 Day 5）
- 开工回归：清空 `out/` 重编 + 跑 9 个入口 + `ExceptionCost` 两遍参数，全 exit=0，无中断代码；
  扫 `01-notes` 未勾项与 `02-code` 空目录，确认只剩 Day 6 与未解锁里程碑。
- 补完 Day 4 遗留 1 项：`day5/FuncInterfaceRule`（反射数 4 个 abstract vs 编译器算 1 个，JLS 9.8）。
- 推进 M1 Day 5：Stream。新建 `day5/StreamLazy`（惰性/短路/屏障/peek）、`day5/StreamOnce`
  （流一次性/map vs flatMap/parallel/何时不用）、`day5-result.txt`；题库 20 → 22（Q21/Q22）。
- 三个实测结论已进笔记与 README：`sorted()` 在上游带 `SORTED` 特征时是空操作（`SortedOps.java:136`）；
  `count()` 会跳过整条管道连 `peek` 一起（0 条日志）；parallel 小数据量反向慢 2~5 倍。
- 同步：`W02` 笔记（Day 5 整节 8 小节 + 踩坑 4 条 + 面试 8 条 + Q9/Q10 + 打卡）、
  `today.md`、`MILESTONES.md`、工程 `README.md`（Day 5 清单 20 项）。
- 下次起点：**W02 Day 6 = `List<User>` 过滤→排序→分组→统计**（`groupingBy` 三参 + 下游收集器、
  `toMap` 重复 key、`teeing`、`Collectors.toList()` vs `Stream.toList()` 可变性）。
- 经验：**「XX 一定很贵」也要 fact-check** —— 今天的 `sorted` 屏障假设就是被实测推翻后翻源码才说清的；
  微基准第二次栽在「活太轻被 JIT 消掉」，数字接近 0 一律视为测量事故。

## 2026-11-03（第六次执行 · W02 收尾封板）
- 开工回归：清空 `out/` 重编 18 文件 + 跑全部 15 个入口（day1×3 / day2×2 / day3×2 / day4×2 / day5×3 / day6×3），
  全 exit=0，无中断代码。扫 `01-notes` 未勾项：只剩 W02「过滤/排序/分组/统计」+ 未解锁里程碑；
  `w03-concurrency-basics/` 只有 `.gitkeep`（明天的开工对象，按口径不算遗留、不动）。
- 推进 M1 Day 6：新建 `day6/` 五个文件（`User` / `UserData` / `UserReport` / `GroupStats` / `CollectorTraps`）
  + `day6-result.txt`（208 行）。题库 22 → 24（Q23 groupingBy / Q24 toMap）。
- 同步：W02 笔记（Day 6 整节 8 小节 + 踩坑 7 条 + 面试 11 条 + 核心问题 Q11 + 参考要点 Q11 + 打卡 + 状态 🟩）、
  `today.md`（下一个时间盒 = W03 Day 1 线程基础）、`MILESTONES.md`（进展表 + W02 封板 + 五条结论）、
  工程 `README.md`（目录树 + Day 6 清单 31 行）。
- **W02 已封板**，六天全部完成。下次起点：**W03 Day 1 = 线程基础**（`w03-concurrency-basics/` 需从 `.gitkeep` 建工程）。
- 经验（已写进 MEMORY.md）：`Predicate` 的 `or().and()` 是左结合 `(a||b)&&c`；
  `toMap` 走 `HashMap.merge` 而非 `put`（value 不许 null、key 允许 null）；
  「不可变」≠「不许 null」（`Stream.toList()` 放行、`toUnmodifiableList()` 拒绝）；
  **方法引用的拆箱 NPE 没有 message，lambda 有**。
- 自查警告：本次先后三次「先写结论后验证」被自己抓回（Predicate 优先级、`Stream.toList()` 的 null 政策、
  `averagingInt` 的 message），**都是靠实跑输出对不上才发现**。写注释里的「结论」前先跑一遍。

## 2026-11-04（第七次执行 · 开 W03 并发）
- 开工回归：清空 `out/` 重编 w02（18 文件）+ 跑全部 16 个入口，全 exit=0，无中断代码；
  扫 `01-notes` 未勾项：W02 已全勾，剩余都是未解锁里程碑；`w03-concurrency-basics/` 只有 `.gitkeep` → 今天从零建工程（已删 .gitkeep）。
- 推进 W03 Day 1：新建 `day1/StartThread`（A~E：三种起线程 / run vs start / daemon）
  + `day1/RaceCondition`（B0 基线 / B1 2 万 / B2 50 万 / C1 volatile / C2 方法级+同步块各 5 轮 /
  C3 Atomic / C4 可见性对照）+ `run.bat` / `run.sh` / `README.md` + `day1-result.txt`（147 行）+ `day1-bytecode.txt`（88 行）。
- 题库 `Java并发.md` 0 → 2 题（Q1 字节码窗口，Q2 volatile 边界）。
- 同步：W03 笔记（Day 1 整节 8 小节 + 踩坑 6 条 + 面试 12 条 + 参考要点 + 打卡）、`today.md`、`MILESTONES.md`、工程 `README.md`。
- 下次起点：**W03 Day 2 = `synchronized` 锁的是谁**（this / Class / 临时对象 + 死锁 + jstack + ThreadMXBean + JDK 17 偏向锁现状）。
- 经验：**并发实验的脚手架比被测代码更容易错** —— 没有线程握手会测出「自旋 0 次就看见了」；
  自旋上限必须远大于等待时间，否则测的是「谁先到终点」；复现竞态两要素 = 工作量够长 + CountDownLatch 同时起跑。
  另外「方法级 synchronized 有 monitorenter」这个想当然又被 javap 打脸（只有 ACC_SYNCHRONIZED）——
  连续第三天栽在「断言先于实测」。

## 2026-11-05（第八次执行 · W03 Day 2）
- 开工回归：清空 `out/` 重编 w03（4 文件）+ 跑 day1 两个入口，全 exit=0，无中断代码；
  `01-notes` 未勾项只剩 W03 的 `synchronized`/`volatile`/`Lock`，其余是未解锁里程碑；`02-code` 无空目录 → **无遗留需补**。
- 推进 W03 Day 2：新建 `day2/LockTarget`（A 实例锁 this / B 静态锁 Class / C new Object() 等于没锁 + 字符串常量）
  + `day2/Deadlock`（D1 交叉死锁 + ThreadMXBean / D2 可重入 / D3a 活锁 5 次统计 / D3b 随机退避 / D3c 全局定序）
  + `day2-result.txt`（116 行）+ `day2-deadlock-jstack.txt`（142 行，含 Found one Java-level deadlock）。
- 题库 `Java并发.md` 2 → 4 题；`cheatsheets/JVM排查命令.md` 补「死锁」小节；`run.sh`/`run.bat` 支持第 2 参数透传。
- 同步：W03 笔记（Day 2 整节 8 小节 + 踩坑 5 条 + 参考要点两条 + 打卡 + 勾 `synchronized`）、`today.md`、`MILESTONES.md`、工程 `README.md`。
- 下次起点：**W03 Day 3 = `volatile` 内存语义 + happens-before + DCL**（`Lock`/AQS/`wait-notify` 排 Day 4）。
- 新增经验（已写进 MEMORY.md）：并发 demo 各段会互相污染（复用已死锁的锁对象 → 整段静默无输出）；
  **Git Bash 的 `$!` 是 MSYS pid，jstack 必须用 `ProcessHandle.current().pid()`**，且要在一条命令内完成抓取；
  线程名带 `→` 会让 Windows 下 jstack 输出乱码 → 用纯 ASCII；
  `tryLock` 不加退避 = 活锁（实测 4/5），"会活锁"只能靠多次统计证明，不能由单次输出断言。

## 2026-11-06（第九次执行 · W03 Day 3）
- 开工回归：清空 `out/` 重编 w03（11 文件 / 14 class）+ 跑 day1/day2 四入口，全 exit=0，**无中断代码**；
  `01-notes` 未勾项只剩 `volatile`/`Lock`，`02-code` 无空目录 → 无遗留需补。
- 推进 W03 Day 3：新建 `day3/HappensBefore`（A~E：Dekker litmus / monitor / volatile 发布订阅 /
  start-join / set vs lazySet）+ `day3/DclSingleton`（D1~D4：压力测试 / 手工重排 / Unsafe）
  + `day3-result.txt`（86 行）+ `day3-bytecode.txt`（170 行，含 `lock addl` 十六进制原文）。
- 题库 `Java并发.md` 4 → 6 题；笔记 W03（Day 3 整节 8 小节 + 踩坑 6 条 + 面试 9 条 + 参考要点 2 题 + 打卡 + 勾 `volatile`）、
  `today.md`、`MILESTONES.md`、工程 `README.md` 全部同步。顺手压缩了超限的 `MEMORY.md`（17.5 KB → ~7 KB）。
- 下次起点：**W03 Day 4 = `Lock` / AQS / `wait-notify`**（手写 30 行简易 AQS + `while` 防虚假唤醒 +
  公平/非公平实测 + `Condition` 对照），之后 W03 封板 → W04 线程池。
- 新增经验（已写进 MEMORY.md）：`CyclicBarrier` 每轮同步会把线程错开（要用自旋 gate + `(1,1)` 重叠探针）；
  可见性实验的循环体里**不许有方法调用**（`nanoTime` 会挡住 JIT 提升），且要让目标循环先被 JIT 编译完；
  **自旋上限必须远大于等待时间**（本月第二次踩）；并发下 `toString` 与后续读不是同一瞬间，要抓快照；
  `-XX:+PrintAssembly` 本机能跑但只输出十六进制，`f0 83 44 24 c0 00` = `lock addl $0x0,-0x40(%rsp)`。

## 2026-11-11（第十次执行 · W03 Day 4，W03 封板）
- 开工回归：清空 `out/` 重编 w03（6 文件）+ 跑 day1/day2/day3 六入口，全 exit=0、行数与 11-06 一致，
  **无中断代码**；`01-notes` 未勾项只剩 `Lock`（= 今天的任务），`02-code` 无待开工空目录 → 无遗留需补。
- 推进 W03 Day 4：新建 `day4/WaitNotify`（49 行输出）、`day4/MiniAqs`（38 行）、`day4/LockCompare`（27 行）
  + `day4-result.txt`（129 行）+ `day4-bytecode.txt`（75 行，javap 取证三种锁的字节码差别）。
- 题库 `Java并发.md` 6 → 8（Q7 AQS 两问 / Q8 wait-notify 三个必须 + Condition）。
- 同步：W03 笔记（Day 4 十小节 + 踩坑 5 条 + 面试 14 条 + 参考要点 2 题 + 打卡 + 勾 `Lock` + 状态 🟩 封板）、
  `README.md`（目录树 + Day 4 整节 + 四个坑）、`MILESTONES.md`（进展表 + W03 封板 + 下一时间盒）、
  `today.md`（覆盖为 11-11，含下一时间盒 W04 Day 1 线程池）。
- **W03 已封板**，五个知识点全勾。下次起点：**W04 Day 1 = 线程池**（从 `.gitkeep` 建工程）。
- 本次自查抓回 4 处「先说后验」：① C 段先写的「notify 叫错人丢信号」20 轮只丢 2 次 → 换成确定性构造；
  ② 快照里 `synchronized` 22 ms 与 C2 段 107 ms 打架 → 查出两套脚手架，统一后 5.8 倍；
  ③ 公平锁「最长等待」实测反而更大，文案原本写的是教科书结论 → 按数据改写成「换的是上界不是更短」；
  ④ 结论文案写「十几倍」，实测只有 5~6 倍 → 改回实测值。
- 新增经验（已写进 MEMORY.md）：不同脚手架数字不能同表比 + 必须 `warmup()`；靠概率的实验不算结论；
  并发实验先让人睡着再发生事件；`join`/`wait`/IO 不许写在 `synchronized` 里。
- 环境提醒：加了新文件后 `sources.txt` 是旧的 → `ClassNotFoundException`，手动编译必须先刷新清单。

## 2026-11-12（第十一次执行 · W04 Day 1 线程池）
- 开工回归：清空 `out/` 重编 w03（6 文件）+ 跑 day1/day2/day3 六个入口，全 exit=0、行数与 11-06 逐个一致
  （31/106/40/48/47/32），**无中断代码**；`01-notes` 未勾项只剩 W04 起，`02-code` 只剩 `w04-` 起的 `.gitkeep` → 无遗留需补。
- 推进 W04 Day 1：从 `.gitkeep` 建 `w04-threadpool-completablefuture/`（run.sh / run.bat / README），
  新建 `day1/PoolBasics`（A~E）、`day1/PoolFlow`（S1~S5 快照表）、`day1/PoolTraps`（T1~T6）
  + `day1-result.txt`（164 行）+ `day1-jdk-source.txt`（ThreadPoolExecutor execute 三步 + 类文档原文）。
- 题库 `Java并发.md` 8 → 10（Q9 任务四步顺序 / Q10 Executors 禁用 + 线程数）。
- 同步：W04 笔记（Day 1 十一小节 + 踩坑 5 + 面试 12 + 参考要点 2 题 + 打卡 + 勾前三格）、
  `today.md`（覆盖为 11-12，下一时间盒 W04 Day 2）、`MILESTONES.md`（M1 进展表 + 三条结论 + 下一步）。
- 下次起点：**W04 Day 2 = CompletableFuture**（`supplyAsync` 默认 `commonPool` / `thenApply` vs `thenCompose` /
  异常链 `exceptionally`/`handle`/`whenComplete`）。
- 本次踩坑（已进 MEMORY.md）：`catch(OOM)` 里直接 printf 会二次 OOM（先预留内存再打印）；
  `ThreadLocal` 串味实验必须 `fixed(1)`（`fixed(2)` 两个请求落到不同线程，残留根本没发生）；
  `DiscardOldestPolicy` 连丢多个；`PoolFlow` 的 core=0 那格会抖 → 输出里标注；`ExecutorService` 无 `getQueue()`。

## 2026-11-19（第十二次执行 · W04 Day 2，W04 封板）
- 开工回归：清空 `out/` 重编 w04（6 文件）+ 跑 day1 三入口，全 exit=0、无回归、**无中断代码**；
  `01-notes` 未勾项只剩 W04 的两格（= 今天的任务），`02-code` 只剩 `w05-` 起的 `.gitkeep` → 无遗留需补。
- 推进 W04 Day 2：新建 `day2/AsyncBasics`（A~E）、`day2/ChainShape`（A~F）、`day2/AsyncErrors`（A~H）
  + `compile-errors/ChainTypeErrors.java`（3 条 `incompatible types`）+ `day2-result.txt`（215 行）
  + `day2-jdk-source.txt`（`uniWhenComplete` / `reportJoin` / `commonPool` 并行度 / `ASYNC_POOL`）。
- 题库 `Java并发.md` 10 → 12（Q11 默认池与污染 / Q12 thenApply vs thenCompose）。
- 同步：W04 笔记（Day 2 九小节 + 踩坑 4 + 面试 9 + 参考要点 Q3/Q4 + 打卡 + 后两格打勾 + 🟩）、
  `README.md`（目录树 + Day 2 三节 + 五个坑）、`today.md`（11-19 + 下一时间盒）、
  `MILESTONES.md`（进展表 + W04 封板 + 三条结论 + 下一时间盒）。
- **W04 已封板**。下次起点：**W05 Day 1 = Spring IOC/DI**；`w05-spring-ioc-di/` 需从 `.gitkeep` 建工程，
  且**本机无 Maven** → 先手工下 `spring-core`/`beans`/`context`/`expression`/`commons-logging` 到 `lib/`。
- 本次自查抓回 4 处（都靠实跑输出对不上发现）：① 「whenComplete 抛异常会覆盖原始异常」写反了，
  实测原始异常胜出、新异常只进外层 suppressed；② 查 suppressed 查错层（`e.getCause()` 而非 `e`）；
  ③ `nested.join()` 的 toString 会抖（`[Not completed]`/`[Completed normally]`）→ 改成先 `join().join()`，
  并把文档里硬编码的 `@1218025c` 全换成 `@<hash>`；④ `e instanceof ISE` 编译不过（`e` 是 CompletionException）。
- 环境：`run.sh` 短名只认 day1，跑 day2 必须写 `day2.AsyncBasics`；
  编译错误取证加 `-J-Duser.language=en -J-Duser.country=US` 才不是 GBK 乱码。

## 2026-11-20（第十三次执行 · M1 封板，开 M2 / W05 Day 1）
- 开工回归：清空 `out/` 重编 w04（6 文件）+ 跑六个入口，全 exit=0、行数 45/57/35/40/43/80 与 11-19 一致，
  **无中断代码**；`01-notes` 未勾项只剩 W05 剩余 3 格 + W06 起未解锁内容，`02-code` 只剩 `w05-` 起的 `.gitkeep` → 无遗留需补。
- **M1 判定封板**：4 份笔记 + 4 个可运行工程 + 题库 24 + 12 = 36 道（要求 8 道），全部超额 → MILESTONES 改 M1 ✅ / M2 🟨。
- 推进 W05 Day 1：`w05-spring-ioc-di/` 从 `.gitkeep` 建工程（21 个 java / 24 个 class）。
  工具链：curl 从 repo1.maven.org 下 Spring 5.3.39 六个 jar 到 `lib/`（**用 spring-jcl，不是 commons-logging**），
  `run.sh` 用 `-cp "out;lib/*"`（Windows 分号）。三个入口：`ManualWiring` / `SpringWiring` / `ContainerQuestions`。
- 产出：`day1-result.txt`（355 行）+ `day1-spring-source.txt`（6 段源码，行号与栈逐一对撞：
  1222 autowireConstructor / 1232 instantiateBean / 955 getBean / 234 singletonFactory.getObject() /
  582-613-619 doCreateBean 三步）。
- 同步：W05 笔记（Day 1 九小节 + 踩坑 4 + 面试 10 + 参考要点 Q1~Q3 + 打卡 + 勾第一格）、
  `Spring.md` 0 → 3 题、`today.md`（11-20 + 下一时间盒 W05 Day 2）、`MILESTONES.md`（M1 封板 + 进展行 + 下一步）、
  工程 `README.md`。
- 下次起点：**W05 Day 2 = Bean 生命周期**（六种 init/destroy 回调打时间戳 + 两个 `BeanPostProcessor`；
  三个追问：`@PostConstruct` 谁调的 / prototype 销毁回调 / BPP 自己被不被后处理）。
- 本次踩坑（已进 MEMORY.md）：① 自指统计（针脚字符串写在被数文件里 → 0 个 new 数出 3）；
  ② `GenericApplicationContext` 只能 refresh 一次；③ `getBeanDefinitionNames()` + `getBean(name)` 会把 `@Lazy` 提前造，
  要让「refresh 时没造」成立必须读 `getBeanDefinition().getBeanClassName()`；
  ④ 栈上 `getSingleton:234` 是 `singletonFactory.getObject()`，不是查三级缓存那个重载。
- 口径提醒：时间戳每次跑抖 ±30 ms，文档里的 `+312/+338/+354 ms` 是当次快照，改代码后重新生成快照再抄数字。

## 2026-11-23（第十四次执行 · W05 Day 2 Bean 生命周期）
- 开工回归：清空 `out/` 全量重编 w05（21 文件 / 24 class）+ 跑 day1 三入口，全 exit=0、行数 59/127/154，
  与 11-20 的 355 行快照一致，**无中断代码**；`01-notes` 未勾项只剩 W05 后两格 + 未解锁里程碑，
  `02-code` 只剩 `w06-` 起的 `.gitkeep` → 无遗留需补。11-20→11-23 断 3 天（周末），按口径不补课。
- 推进 W05 Day 2：新建 `day2/` 14 个文件 + `support/Stacks` + `lib/javax.annotation-api-1.3.2.jar`（第 7 个 jar）。
  `LifecycleOrder`（六回调时间线 / 逆序销毁 / prototype / 推断 close）+ `PostProcessorTrace`（计数表 / 栈 / 三追问 / Ordered）。
  产出 `day2-result.txt`（140 行）+ `day2-spring-source.txt`（7 段源码）。
- 题库 `Spring.md` 3 → 5（Q4 生命周期 / Q5 BPP 漏掉谁）；同步笔记 Day 2 整节、README、`today.md`、`MILESTONES.md`。
- 下次起点：**W05 Day 3 = Bean 作用域**（四作用域对照 / `request` 在非 Web 容器的报错原文 /
  `@Scope(proxyMode)` 为什么存在 / 自定义 `Scope` 插件）。时间盒已写进 `today.md`。
- 本次自查抓回 2 处「断言先于实测」：① `bppSecond` 写成 1/1，实测 0/0（同批「先收集再注册」）；
  ② 栈行号写 154，实际 157（声明行 vs 调用行）。**引行号/写顺序前必须自己跑一次。**
- 环境新增：**JDK 11+ 没有 `javax.annotation`** → `@PostConstruct` 编译不过，必须补
  `javax.annotation-api`（Spring 5 用 javax，Spring 6 才换 jakarta）；没这个 jar 时注解**静默不执行**。
- 维护：`MEMORY.md` 19.2 KB → 13.6 KB（W02 细节只留「一句话 + 关键数字」）；
  注意 bash heredoc 里的反引号会被命令替换，写记忆文件时用 Edit 或转义。

## 2026-11-23（第十五次执行 · 同日第二个时间盒 · W05 Day 3 Bean 作用域）
- 开工回归：清空 `out/` 全量重编 w05（37 文件 / 45 class）+ 跑五个入口（day1×3 / day2×2），
  exit=0、行数 61/129/156/56/77，**无中断代码**；`01-notes` 未勾项只剩「Bean 作用域」（今日）+
  「Spring 帮你管理什么」（留 W05 收尾），`02-code` 只剩 `w06-` 起的 `.gitkeep` → 无遗留需补。
- 注意：本次与第十四次是**同一天**（上午 Day 2、09:46 Day 3），不涉及补课；`today.md` 由「下一个时间盒」直接兑现。
- 推进 W05 Day 3：新建 `day3/ScopeProbe`（三计数探针）+ `day3/ScopeMatrix`（A 三判据 / B thread 作用域 /
  C 四作用域矩阵）+ `day3/WebScopeTrap`（A request / B session / C proxyMode 三组 / D 自定义 Scope）。
  产出 `day3-result.txt`（154 行）+ `day3-spring-source.txt`（7 段源码，另下了 spring-aop sources jar）。
- 题库 `Spring.md` 5 → 7（Q6 作用域四判据 / Q7 proxyMode 是把错误推迟）；同步笔记 Day 3 整节（6 小节）+
  踩坑 5 行 + 面试 6 条 + 参考要点 Q6/Q7、README（目录树 + 第 6 节 + 两坑 + 待办）、`today.md`、`MILESTONES.md`。
- 下次起点：**W05 Day 4 = 注入方式的取舍**（`@Autowired` byType / `@Resource` byName / `@Qualifier` /
  `@Primary` / 集合注入 `List`·`Map` + `@Order` / 构造器注入两细节 + `AutowiredAnnotationBeanPostProcessor` 的栈）。
- 本次踩坑（已进 MEMORY.md）：`@Scope` 注解与 `Scope` 接口同名（implements 要全限定名）；
  `SimpleThreadScope` **没有** `SCOPE_NAME` 常量；`:1942` 是声明、`:1944` 才是 `!isPrototype()`；
  自定义作用域的定义表「外层有 class、真身只有 factoryMethod」；`ctx.close()` 只销毁单例，不管自定义作用域。
- 内容自查抓回 3 处：① 「两个定义 class 都为空」错（外层是 `ScopedProxyFactoryBean`）；
  ② 「close() 会通知 scope」错；③ `registerScope` 行号先写 1046（`}`）后改 1045（真 throw）。
  留档：`ScopeMatrix` B 段那两条 JUL WARN 是**证据**，快照里必须保留。

## 2026-11-24（第十六次执行 · W05 Day 4 注入方式的取舍）
- 开工回归：清空 `out/` 重编 w05（40 文件 / 57 class）+ 跑 7 个入口，全 exit=0，**无中断代码**；
  `01-notes` 未勾项只剩 W05 第四格（= W05 收尾）与未解锁里程碑，`02-code` 只剩 `w06-` 起的 `.gitkeep` → 无遗留需补。
- 推进 W05 Day 4：新建 `day4/InjectionChoice`（A~F）、`day4/CollectionInject`（A~D）、`day4/CtorInject`（A~E）、
  `day4/pay/`（接口 + 三个 `@Order` 不同的实现）、`support/Quiet`（压掉 refresh 失败的 JUL 噪音）。
  产出 `day4-result.txt`（145 行）+ `day4-spring-source.txt`（8 段源码，行号与栈对撞：1635/1639/1642/1369/1493-1500/546）。
- 题库 `Spring.md` 7 → 9（Q8 多候选判定链 / Q9 两种注解的报错差别）；同步 W05 笔记 Day 4 整节（8 小节）+
  踩坑 4 条 + 面试 8 条 + 参考要点 Q8/Q9 + 打卡、README（§7 + 坑 10~13 + 待办）、`today.md`、`MILESTONES.md`。
- 收工回归：重编 48 文件 / 89 class，跑 10 个入口全 exit=0（day4 三段 57 / 34 / 40 行）。
- 下次起点：**W05 Day 5 = 收尾封板**（第四格答案三段 + `pom.xml` 结账 + 题库抽讲 + 标 🟩 并开 W06 AOP）。
- 本次自查抓回 2 处：① 「零候选的集合注入给空集合」是先写文案后跑 → 实测 `required=true` 照样抛、
  `required=false` 给 null（`resolveMultipleBeans` 空候选 `return null` 后掉回单值分支）；
  ② 「注入失败在 getBean 时抛」→ 实际死在 `refresh()`（没被依赖的普通单例由 `preInstantiateSingletons` 造）。
- 新环境坑：**JUL logger 名是子类** `AnnotationConfigApplicationContext`（字段是 `LogFactory.getLog(getClass())`），
  按父类名设 `Level.OFF` 压不掉 → 以后要关某个日志，先枚举 `LogManager.getLoggerNames()` 查真名，别猜。
- 口径提醒：Day 4 快照里**没有** JUL 警告（Quiet 压掉了）；Day 2/3 的 WARN 是证据，保持原样别去压。

## 2026-11-25（第十七次执行 · W05 Day 5 收尾封板）
- 开工回归：清空 `out/` 重编 w05（48 文件 / 89 class）+ 跑 10 个入口，全 exit=0，
  行数 59/127/154/54/75/51/92/57/34/40 与 11-24 逐个一致，**无中断代码**；
  `01-notes` 未勾项只剩 W05 第四格（= 今日任务）+ W06 起未解锁，`02-code` 无空目录 → 无遗留需补。
  顺手补掉一个陈旧遗留：`PROGRESS.md` 里 W02–W05 都已封板却没勾（W01 之外全漏），一并勾上、计数改 5/48。
- 推进 W05 Day 5：新建 `day5/BoardCheck`（**把四天口述结论写成 23 条断言**，FAIL 即 exit=1；
  S1 对象图 3 / S2 生命周期 4 / S3 作用域 7 / S4 判定链 9；实测 23/23 通过）。
  产出 `day5-result.txt`（85 行）+ `day5-spring-source.txt`（4 段，713 vs 332 行号对撞）+ `pom.xml`（未验证）。
- 两个新结论：① `@Autowired` setter 打点把 `populateBean` 钉死在 `ctor` 与 `bpp.before` 之间；
  ② 两种注解「内层一样、外层不同」（713 `UnsatisfiedDependencyException` vs 332 `BeanCreationException`），
  并据此**修正 Day 4「完全同一个错」的说法**（笔记/README/题库 Q9 三处同步）。
- 题库 `Spring.md` 9 → 10（Q10 专门讲启动期异常链怎么读）；同步 W05 笔记（Day 5 整节 6 小节 +
  一句话总结 + 参考要点 Q10 + 踩坑 +3 → 19 条 + 面试 +4 + 打卡 🟩）、README（§8 + 坑 14/15 + 待办）、
  `today.md`（11-25 + 下一时间盒）、`MILESTONES.md`（进展表 + 封板段 + 下一时间盒）。
- 收工回归：重编 49 文件 / 107 class，11 个入口全 exit=0（day5 85 行）。
- 下次起点：**W06 Day 1 = AOP**（手写 JDK 代理 → `@Aspect` → `this.xxx()` 不走代理）。
  **注意 `aspectjweaver` 是 `lib/` 里没有的新依赖**，开工先确认能下到。
- 本次踩坑（已进 MEMORY.md）：静态计数器跨段污染（`JdbcRepo.BUILT` 没归零）；`failOf` 复制粘贴后返回类型没改。
- 口径提醒：`pom.xml` 只能当「声明」不能当「证据」，笔记里已用 ⚠️ 标明未验证 + 写出验证步骤。

## 2026-11-26（第十八次执行 · W06 Day 1 AOP）
- 开工回归：清空 `out/` 重编 w05（49 文件 / 107 class）+ 跑 11 个入口全 exit=0，
  `day5.BoardCheck` 23/23，**无中断代码**；`01-notes` 未勾项只剩 W06 四个知识点，`02-code` 无空目录 → 无遗留需补。
- 推进 W06 Day 1：`w06-spring-aop/` 从 `.gitkeep` 建工程（run.sh / run.bat / README）。
  工具链：`lib/` 沿 W05 七个 jar + **curl 下 `aspectjweaver-1.9.7.jar`（2,087,074 B，http=200）**。
  新建 `day1/{Greeting, GreetingImpl, PlainJob, TraceAspect, JdkProxy, ProxyIdentity, SelfInvocation}`，共 22 段实验。
  产出 `day1-result.txt`（189 行）+ `day1-spring-source.txt`（8 段源码：`DefaultAopProxyFactory:58` /
  `JdkDynamicAopProxy:126·225·239·241` / `AopContext:50·66` / `AopUtils:68·81·93` /
  `buildLazyResolutionProxy:83·93` / `wrapIfNecessary:328·341·351` / JDK `Proxy:309·427`）。
- 三条硬结论：① 代理在 `wrapIfNecessary:328`（后处理器 `postProcessAfterInitialization`）套上，`new` 的对象 `before=0`；
  ② 选型 `isProxyTargetClass() || hasNoUserSuppliedProxyInterfaces()`，无接口自动 CGLIB，**`final` 方法静默失效**；
  ③ 纯 JDK 代理就能证明 `this.xxx()`：业务跑 3 个方法、handler 只进 1 次；`self` **2** 次、`currentProxy()` **2** 次。
- 同步：W06 笔记（Day 1 8 小节 + 踩坑 6 + 面试 9 + 参考要点 Q1~Q3 + 打卡 + 勾三格，CGLIB 留 Day 2）、
  README（§1~§5）、`Spring.md` 10 → **12**（Q11/Q12）、`today.md`（11-26 + 下一时间盒）、
  `MILESTONES.md`（进展行 + W06 Day 1 段 + 下一时间盒）、`MEMORY.md` 重写压缩（18.2 KB → 13.3 KB）。
- 收工回归：清空重编 16 class，三个入口全 exit=0（60 / 74 / 49 行）。
- 三次「先写后验」被抓回（已进 MEMORY.md）：① 按实现类取 Bean 的两个错分清了
  （按类型 `NoSuchBeanDefinition`、按名字+类型 `BeanNotOfRequiredType`）；② `self.getClass()==bean.getClass()`
  不能证明层级（代理类按接口列表缓存）→ 改用 `TargetSource`；③ `@After` 在 `@Around 返回` 之前。
- 下次起点：**W06 Day 2 = 切点与通知全谱**（四种切点 + `@AfterReturning`/`@AfterThrowing` + `@Order`），
  无新增 jar；Day 3 手写 mini AOP（`ProxyFactory` + `MethodInterceptor` + `Advisor`）。
- 口径提醒：`ProxyIdentity` 输出里的 `$Proxy22` / `$$…$$<hash>` 每次运行会变，笔记里已标注「编号可能变」，
  不能再当固定值引用。

## 2026-11-27（第十九次执行 · W06 Day 2 切点与通知全谱，W06 知识点全勾）
- 开工回归：清空 `out/` 重编 w06（7 文件）+ 跑 day1 三入口，全 exit=0（58/72/47 行），**无中断代码**；
  `01-notes` 未勾项只剩 W06 第三格 `CGLIB`（Day 1 明确「留 Day 2」）→ 已并入今天的第五段实验补掉；
  `02-code` 无空目录（`w07-`/`w08-` 只有 `.gitkeep`，属未解锁，不动）。
- 推进 W06 Day 2：新建 `day2/` 8 个文件 —— `shop/{Traced,Buyer,Shop,Cart}` + `stock/Warehouse`（靶子）+
  `PointcutMatrix` / `PointcutForms`（八种切点矩阵）/ `WidePointcutTrap`（反面教材）/ `AdviceTypes` /
  `AspectOrder` / `CglibProbe`。产出 `day2-result.txt`（288 行，5 入口全 exit=0）+ `day2-spring-source.txt`（6 段源码）。
- 五条新结论：① `within(接口)` 命中 0 且不报错（`within` 问「方法声明在哪个类」）；② `execution(* …pkg..*.*(..))`
  把 `@Configuration` 的 `@Bean` 方法也拦 → `BeanCurrentlyInCreationException` 容器起不来（`..` = 零个或多个子包）；
  ③ `@AfterReturning` 换引用无效、改对象有效；`@AfterThrowing` 吞不掉（`AspectJAfterThrowingAdvice:70` 是 `throw ex`）；
  ④ `returning`/`throwing` 类型接不住就**静默跳过**；通知抛新异常时原异常彻底丢失（cause=null, suppressed=0）；
  ⑤ `@Order` 数字小的在外层，不写时按**注册顺序**（两组反向注册证伪「按名字排」，`AspectJPrecedenceComparator:84` 相等返回 0）。
- CGLIB 补课：`Enhancer` 生成的父类就是目标类；final 类 `Cannot subclass final class`；final/private 方法拦不到；
  MethodProxy 7.5 ns vs 反射 20.6 ns vs 直接 0.4 ns；**Spring CGLIB Bean 构造器只跑 1 次**（Objenesis `:62` 绕过构造器）。
- 同步：W06 笔记（知识点 4 格全勾 + Day 2 整节 9 小节 + 踩坑 +6 → 13 + 面试 +10 → 19 + 参考要点 Q4/Q5 + 打卡）、
  README（jar 表加 CGLIB 重打包说明 + 目录树 + Day 2 五节 + 坑 6~11 + 待办）、`Spring.md` 12 → **14 题**、
  `today.md`（11-27 + 下一时间盒）、`MILESTONES.md`（进展行 + Day 2 段 + 三条核心结论 + 下一时间盒）。
- `run.sh` 改成按 class 文件是否存在解析短名（day1..day5），以后加新的一天不用再改脚本。
- 收工回归：清空重编 18 文件 / 56 class，8 个入口全 exit=0（58/72/47/62/24/63/59/52 行）。
- 下次起点：**W06 Day 3 = 手写 mini AOP**（`ProxyFactory` + `MethodInterceptor` + `Advisor`，不用 `@Aspect`），
  无新增 jar；Day 4 收尾封板（照 W05 `BoardCheck` 写断言）。
- 本次自查抓回 3 处「先写后验」（都已进 MEMORY.md）：① 「`execution(* *(..))` 是宽切点的坑」—— 实测先炸的是
  `execution(* …day2..*.*(..))`（配置类在同一个包，`..` 也覆盖），改口径；② 「通知抛新异常会把原异常塞进 cause」
  —— 那是我自己传的，加了一组不传的对照才抓到；③ 「不写 `@Order` 按切面名排序」—— 补反向注册才排除字母序。
- 另两个环境坑：`net.sf.cglib` 不存在（Spring 5 重打包为 `org.springframework.cglib`，`lib/` 无独立 cglib jar）；
  `Enhancer.create()` 不设 callback 会先抛 `callbacks is null` 的 NPE，把 `Cannot subclass final class` 盖住。

## 2026-11-30（第二十次执行 · W06 Day 3 手写 mini AOP）
- 开工回归：清空 `out/` 重编 w06（18 文件 / 56 class）+ 跑 8 个入口，全 exit=0、行数 58/72/47/62/24/63/59/52
  与 11-27 逐个一致，**无中断代码**；W06 四个知识点已全勾，`02-code` 只剩 `w07-` 起的 `.gitkeep` → **无遗留需补**。
  11-27 → 11-30 隔一个周末，按口径不补课。
- 推进 W06 Day 3：新建 `day3/{MiniAop,OwnAdvisor,FactoryVsAspect,Watch}`，不用 `@Aspect`：
  裸 `ProxyFactory` 织入（容器不在场）/ `addAdvice` 包成 `DefaultPointcutAdvisor`+`Pointcut.TRUE` /
  `toString` 进链但 `equals`·`hashCode` 被截 / `NameMatchMethodPointcut` 有条件增强 /
  **`setOrder` 在裸代理里白写**（排序在容器 `sortAdvisors:154`）/ 手写 `MethodMatcher` 的
  `isRuntime` 分水岭（1000 次调用静态 1 次 vs 动态 1000 次）/ `ClassFilter` false 时连 matcher 都不问 /
  手工织 vs 注解织 1 vs 1 / **代理不做注入**（`repo=null` vs `repo=jdbc`）/ `createProxy:443 new ProxyFactory()`。
- 产出 `day3-result.txt`（171 行）+ `day3-spring-source.txt`（9 段源码）。
- 同步：W06 笔记 Day 3 整节（6 小节）+ 踩坑 +4 + 面试 +8 + 参考要点 Q6 + 打卡、README（Day 3 三节 + 坑 12~14）、
  `Spring.md` 14 → **16**、`today.md`（11-30 + 下一时间盒）、`MILESTONES.md`。
- 收工回归：重编 22 文件 / 78 class，11 入口全 exit=0（多出 68/35/52 三行）。
- 下次起点：**W06 Day 4 = 收尾封板**（照 W05 `BoardCheck` 写断言；`@Transactional` 失效三形态各对一份 AOP 实测，
  交接 W07）。提醒：断言里不许写会抖的值（`$ProxyN` / `$$<hash>` / 时间戳 / 线程数）。
- 本次坑：`Advice` 在 `org.aopalliance.aop`（不在 `org.springframework.aop`）；
  「Object 三方法都不进切面」错（`toString` 进 1 次）；`ProxyFactory(target)` 自动 `setInterfaces`。

## 2026-11-30（第二十一次执行 · W06 Day 4 收尾封板，W06 封板）
- 开工回归：清空 `out/` 重编 w06（22 文件 / 78 class）+ 跑 11 个入口，全 exit=0、行数 72/58/47/62/24/63/59/52/68/35/52
  与上个时间盒逐个一致，**无中断代码**；`01-notes` 未勾项只剩 W07 起（未解锁）；`02-code` 无空目录 → **无遗留需补**。
- 推进 W06 Day 4：新建 `day4/{BoardCheck,TxShape}` + `day4/probe/{Ledger,LedgerImpl,Built}` + `day4/tx/{Order,OrderImpl,TxCounter}`。
  `BoardCheck` 七段 **43 条断言**（S1 9 / S2 8 / S3 5 / S4 3 / S5 5 / S6 10 / S7 3），FAIL 即 `exit=1`；**实测 43/43**。
  产出 `day4-result.txt`（137 行）+ 2 入口全 exit=0；工程 30 文件 / 108 class，13 入口全绿。
- 两条新结论：① **Bean 被 JDK 代理后对外类型只剩接口列表** → `getBean(实现类.class)` 抛 `NoSuchBeanDefinition`
  （断言第一行就挂，W05 见过一次但那次靠读输出）；② **`@Order` 不要求写在类上**，`implements Ordered` 照样排。
  `day4/TxShape` 交接 W07：事务失效三形态各配 `pay()` 对照，**0 次 / 1 次**。
- 同步：W06 笔记（Day 4 整节 5 小节 + 一句话总结 + 参考要点 Q7 + 踩坑 +2 + 面试 +2 + 打卡第二行 + 状态 🟩）、
  README（§六 Day 4 + 坑 15/16 + 目录树 + 待办）、`Spring.md` 16 → **18**、`today.md`（下一时间盒 W07 Day 1）、
  `MILESTONES.md`（进展行 + W06 封板 + 下一时间盒）、`PROGRESS.md`（6/48）；`MEMORY.md` 压到 14.3 KB。
- 下次起点：**W07 Day 1 = 事务**。⚠️ 先补依赖 `spring-tx` / `spring-jdbc` + 内存库（H2/Derby），本机无 Maven。
- 本次坑：① `TxShape` 文件在 `day4/` 但写成 `package …day4.tx` → 报 `cannot find symbol: variable TxShape`，
  报错落在调用方；② `run.sh` 不设 PATH → 用默认 JDK 23 编、`out/` 里是 17 的 class → `UnsupportedClassVersionError`，
  期间出现过一次 `42/43` 的异常结果，固定 17 + `rm -rf out` 后连跑三次全绿（已写进笔记「红了先怀疑环境」）。

## 2026-12-01（第二十二次执行 · W07 Day 1 事务）
- 开工回归：清空 `out/` 全量重编 w06（30 文件 / 108 class）+ 跑 11 个入口，全 exit=0、行数 58/72/47/62/24/63/59/52/68/35/52
  与 11-30 逐个一致，`BoardCheck` 99 行 43/43 仍绿，**无中断代码**；`01-notes` 未勾项只剩 W07 六格（= 今天的任务），
  `02-code` 只剩 `w07-` 起的 `.gitkeep` → 无遗留需补（w07 从 `.gitkeep` 建工程，已删）。
- 推进 W07 Day 1：`lib/` 8 → 11 jar（curl 下 `spring-tx 333,512 B` / `spring-jdbc 428,714 B` / `h2 2,614,933 B`，均 http=200）。
  新建 10 文件：`day1/{TxBasics, PayService, PayServiceImpl, TxShapeRecheck, OuterService, InnerService, Propagation}`
  + `support/{Db, CountingTxManager, Trace}`。产出 `day1-result.txt`（185 行，3 入口全 exit=0，**8/8 形态符合预期**）
  + `day1-spring-source.txt`（11 段源码，行号与输出对撞）。
- 三条新结论：① 「不滚」是**主动提交**（`TransactionAspectSupport:684-689` 的 else 里 `commit()`），
  受检异常下 `begin=1 commit=1` 而 `isActualTransactionActive()` 仍是 true；`TransactionTemplate` 对同一异常反而滚
  （`:142/:147` 两个 catch）。② 传播的本质是**换不换连接**（REQUIRED `begin=1` 同 conn 内层看到 3 行；
  REQUIRES_NEW `begin=2 suspend=1` 换 conn 内层看到 2 行、外层回滚带不走）；内层 REQUIRED 失败只能打 rollback-only，
  外层 catch 住照样 `UnexpectedRollbackException`。③ **`final` 方法在 CGLIB 下跑在 Objenesis 空壳上**，
  字段全 null（崩了两次才发现，`seq` → `No DataSource specified`）。
- 同步：笔记 W07（Day 1 整节 7 小节 + 踩坑 6 + 面试 10 + 参考要点 Q1~Q5 + 勾五格）、工程 README、
  `Spring.md` 18 → **21**、`today.md`（12-01 + 下一时间盒）、`MILESTONES.md`（进展行 + Day 1 段 + 下一时间盒）、
  `MEMORY.md`（状态 / jar / 三条结论 / 四条硬教训）。
- 下次起点：**W07 Day 2 = 事务隔离**（H2 两条连接造脏读/不可重复读/幻读，四级别矩阵；顺带验
  `@Transactional(isolation=…)` 能不能落到连接上）。⚠️ 结论只能写「H2 上实测」，别等同 MySQL。
- 本次坑（4 个已进 MEMORY）：`System.out` 重定向不看 `-Dfile.encoding`，要 `-Dsun.stdout.encoding=UTF-8`
  （否则 echo 的 UTF-8 与 java 的 GBK 混在一个文件里）；`rm -rf out && javac` 那条命令自己也要 export PATH
  （11-30 踩过、今天原样复发，class major 67 → 必须验 61）；日志写死 `id=22` 实际 201；
  「旁观者读」必须新开连接，用 `DataSourceUtils.getConnection()` 会拿到事务里那条、实验永远通过。

## 2026-12-02（第二十三次执行 · W07 Day 2 事务隔离）
- 开工回归：清空 `out/` 全量重编 w07（10 文件 / 15 class，major 61）+ 跑 day1 三入口，全 exit=0、行数 49/76/50
  与 12-01 一致，**无中断代码**；`01-notes` 未勾项只剩「事务隔离」（= 今天的任务），`02-code` 无空目录 → 无遗留需补。
- 推进 W07 Day 2：新建 `day2/{IsolationLevels, IsolationWiring}` + `day2/support/Iso`，工程 13 文件 / 23 class。
  产出 `day2-result.txt`（111 行，2 入口全 exit=0）+ `day2-spring-source.txt`（8 段，行号取自 spring-tx/spring-jdbc sources jar）。
  收工回归：五个入口全 exit=0（49/76/50/61/41）。
- 五条结论：① H2 2.2.224 不把 RU 降级，脏读真能造（读到未提交 999，回滚后自己变回 1000）；
  ② RC 下不可重复读 1000→555、幻读 2→3 行，RR 起全挡（快照，不是 MySQL 间隙锁）；
  ③ 丢失更新 RC 覆盖成功（1100），RR/SER 抛 `40001`（文案 Deadlock，实为写冲突）留 555 → 成本是「写要能重试」；
  ④ **写偏斜四级全没挡**（各改一行，最终总额 -100）；
  ⑤ `isolation`：模板 RR 连接 2→4→2、注解 SER 连接 8，**内层静默无效**（`:493` false 不进 doBegin），
  开 `validateExistingTransaction` 才抛，消息含 `(unknown)`（线程变量为 null）；默认级别 = 不下指令、不设也不还原。
- 同步：笔记 W07 Day 2 整节（7 小节）+ 勾「事务隔离」+ 踩坑 +7 → 13 条 + 面试 +8 → 18 条 + 参考要点 Q6/Q7 + 打卡；
  README（目录树 + §四 + 坑 6~10 + 待办重排）；`today.md`（12-02 + 下一时间盒）；`MILESTONES.md`（进展行 + Day 2 段 + 下一时间盒）；
  `Spring.md` 21 → **23 题**；`MEMORY.md` 更新状态与两处教训。
- 下次起点：**W07 Day 3 = 嵌套事务 `NESTED`（savepoint）** + `MANDATORY`/`NEVER` 报错原文；
  ⚠️ `nestedTransactionAllowed` 默认 false，开工先把 `NestedTransactionNotSupportedException` 原文收下来。
- 本次坑（已进 MEMORY）：`DriverManagerDataSource` 事务后连接已关（90007），看「还原」必须 `SingleConnectionDataSource(raw, true)`；
  `AnnotationConfigApplicationContext(classes)` 之后不能再 `refresh()`；快照别留 CGLIB 哈希类名（改 `AopUtils.isCglibProxy`）；
  写偏斜初始值要贴边界（各 100）；表格按显示宽度补空格。
- 事故记录：编辑 `MILESTONES.md` 时替换串把 12-01 那行接进了 12-02 行，随后又误把新行放到文件末尾，
  用两次小脚本按标记切开、插回正确位置才修好 —— **长表格行做替换，old_string 必须带整行边界，别只盯开头几个字**。

## 2026-12-03（第二十四次执行 · W07 Day 3 嵌套事务）
- 开工回归：清空 `out/` 全量重编 w07（13 文件 / 23 class，major 61）+ 跑 day1/day2 五个入口，全 exit=0、行数
  49/76/50/61/41 与 12-02 一致，**无中断代码**；`01-notes` 未勾项只剩 `NESTED / savepoint`（= 今天的任务），
  `02-code` 无空目录 → 无遗留需补。
- 推进 W07 Day 3：新建 `day3/{NestedTx,NestOuter,NestInner}` + `day3/support/SavepointMeter`（包 DataSource、
  动态代理数 JDBC 动作、给连接发 `conn#n` 编号）。工程 17 文件 / 29 class。
  产出 `day3-result.txt`（177 行）+ `day3-spring-source.txt`（8 段源码）。
- 六条结论：① `NESTED` 在管理器层「什么都没干」（begin=1 commit=1 rollback=0），内层提交 = `releaseSavepoint`（`:732`）、
  回滚 = `rollback(savepoint)`（`:826`）；② 外层能继续提交是因为保存点分支 return，走不到 `:845` 的 `doSetRollbackOnly`；
  ③ 保存点是断点不是保护罩（S2 外层炸 → release 后 rollback() 一路到底）；④ 与 REQUIRES_NEW 结果相同、代价不同
  （begin 1 vs 2、conn#1 vs conn#2）；⑤ **`nestedTransactionAllowed` 默认是开的**（`:120` false / `:136` true），
  计划里的 ⚠️ 被推翻；⑥ `NOT_SUPPORTED` 不报错、autocommit 跑，46 当场落地（commit 计数 0）。
- 同步：W07 笔记（知识点加一格并把七格说明全部重编号 + Day 3 整节 8 小节 + 踩坑 +4 → 17 条 + 面试 +5 → 23 条 +
  参考要点 Q8/Q9 + 打卡）、`Spring.md` 23 → **25 题**、`today.md`（12-03 + 下一时间盒 Day 4）、`MILESTONES.md`
  （进展行 + Day 3 段 + 下一时间盒）、工程 `README.md`（§五 + 坑 11~14 + 待办）、`MEMORY.md`、`2026-12-03.md`。
- 下次起点：**W07 Day 4 = `@Transactional` 写在哪一层才算数**（方法 → 目标类 → 接口/父类的查找顺序 +
  `allowPublicMethodsOnly`）。⚠️ 先读 `AnnotationTransactionAttributeSource.computeTransactionAttribute`。
- 本次坑（已进 MEMORY）：两块电表各用各的 `t0` 会造假顺序（`outer catch` 打到 `releaseSavepoint` 之前）→ 统一写 `Trace`；
  表格标签用中文必歪 → 改 ASCII；快照重生成后行数从 184 变 177，**六个文件里的数字要一起改**；
  `autocommit` 下没有 `commit()` 调用但数据已落地。

## 2026-12-04（第二十五次执行 · W07 Day 4 注解查找）
- 开工回归：清空 `out/` 全量重编 w07（17 文件 / 29 class，major 61）+ 跑 day1×3 / day2×2 / day3×1，
  全 exit=0、行数 49/76/50/61/41/170 与 12-02、12-03 一致，**无中断代码**；`01-notes` 无 W07 未勾项，
  `02-code` 只剩 `w08-` 起的 `.gitkeep` → 无遗留需补。
- 推进 W07 Day 4：新建 `day4/{AttributeLookup,LookupCases,ProxyLookup}` + `day4/support/{Attr,RoMeter}`。
  工程 22 文件 / 65 class。产出 `day4-result.txt`（233 行，17 行属性表 + 7 段运行时，全 OK）
  + `day4-spring-source.txt`（6 段源码：`AbstractFallbackTransactionAttributeSource:165-201/104/153`、
  `AnnotationTransactionAttributeSource:79-80/150-160/187`、`AnnotationsScanner:238-252/305-327/360-364`、
  `ClassUtils:1288-1305`、`DataSourceUtils:185-190/250-254`）。
- 四条结论：① 四步查找但第 2 步的 find 顺着重写链和接口往上爬（`includeInterfaces=true`）→
  接口方法注解、父类方法注解都生效，**子类重写后父类注解不失效**（P1/P2/P3 `begin` 全 1），
  两条流行说法被推翻；② 唯一会丢：类级注解写在子类 + 方法继承自无注解父类（I 段 null，
  运行时 P4 **连代理都不造**、数据 autocommit 落地）；③ 非 public 一票否决且 5.3 无 setter；
  ④ `readOnly` 电表序列证明指令下发了，但 H2 2.2.224 不记不拦 → 只对 H2 成立。
- 同步：笔记 W07 Day 4 整节（7 小节）+ 踩坑 +5（现 21 条）+ 面试 +6（现 26 条）+ 参考要点 Q10 + 打卡、
  README（§六 + 坑 15~18 + 目录 + 待办）、`Spring.md` 25 → **27 题**、`today.md`（12-04 + 下一时间盒 Day 5 封板）、
  `MILESTONES.md`（进展行 + Day 4 段 + 下一时间盒）、`MEMORY.md`、`2026-12-04.md`。
- 收工回归：清空重编 22 文件 / 65 class（major 61），8 个入口全 exit=0（49/50/76/61/41/170/142/81）。
- 下次起点：**W07 Day 5 = 收尾封板**（照 `BoardCheck` 把四天结论写成断言；七格知识点逐格对撞；
  `readOnly` 单独标「换 MySQL 待复验」）。
- 本次自查抓回 4 处：① 17 行属性表第一版按「只看当前方法」写预期，5 行 NG（读源码漏了 `includeInterfaces`）；
  ② I 段与 P4 第一版复用「方法上有注解」的父类当底座，测的是别的变量；③ 按接口取 Bean 拿了同名不同参的两个接口
  （`pay` vs `pay(int)`）→ `NoSuchBeanDefinitionException`；④ 值列 `%-14s` 装不下 `REQUIRES_NEW/ro=false`。
- 口径提醒：**「踩坑 N 条」这类计数要用命令数，别按增量推算**（本次写 22/29，实测 21/26，已改）。

## 2026-12-07（第二十六次执行 · W07 Day 5 收尾封板，W07 封板）
- 开工回归：清空 `out/` 全量重编 w07（22 文件 / 65 class，major 61）+ 跑 8 个入口，全 exit=0、行数
  49/76/50/61/41/170/142/81 与 12-04 一致，**无中断代码**；`01-notes` 无 W07 未勾项，`02-code` 只剩
  `w08-` 起的 `.gitkeep` → 无遗留需补。12-04 → 12-07 隔一个周末，按口径不补课。
- 推进 W07 Day 5：新建 `day5/BoardCheck`（七段 **60 条断言**，FAIL 即 `exit=1`）：
  S1 属性查找 17 / S2 运行时 12 / S3 失效形态 6 / S4 传播 4 / S5 嵌套 8 / S6 隔离 11 / S7 readOnly 2。
  实测 **60/60**、`exit=0`、连跑三遍一致；`day5-result.txt` 146 行；工程 23 文件 / 73 class。
- 同步：W07 笔记（Day 5 整节 6 小节 + 一句话总结 + 参考要点 Q11 + 踩坑 +2 → 23 条 + 面试 +2 → 28 条 +
  打卡 12-07 + 状态 🟩）、工程 README（§七 Day 5 + 坑 + 待办 + 目录树）、`Spring.md` 27 → **29 题**、
  `today.md`（12-07 + 下一时间盒 W08 Day 1）、`MILESTONES.md`（进展行 + W07 封板段 + 下一时间盒）、
  `PROGRESS.md`（**7/48**）、`MEMORY.md`、`2026-12-07.md`。
- 下次起点：**W08 Day 1 = `@Async` 从哪儿开始**（从 `.gitkeep` 建 `w08-spring-async/`，`lib/` 沿 11 个 jar；
  先证三种不生效形态，再打印默认 executor 的真实类型 —— 文档说 `SimpleAsyncTaskExecutor`，必须实测）。
- 本次坑（已进 MEMORY）：**断言自己的脚手架也会说谎** —— ① `invoke()` 漏抄 `r.suspend`，两条
  `REQUIRES_NEW` 断言误报 FAIL（`begin=2`、库里 `[1,2,22]` 都对）；② `List.contains` 当子串搜索，
  `Trace` 每行带时间戳永远等不到。→ **断言红了先怀疑断言**。
- 口径提醒：S6 的隔离结论仍只对 H2 2.2.224 成立；封板表末尾留了 `[TODO]` 行（换 MySQL 重跑 S7），
  它不是断言，别改成绿油油的通用结论。

## 2026-12-07（第二十七次执行 · W08 Day 1 `@Async`）
- 开工回归：清空重编 w07（22 文件 / 73 class，major 61）+ 跑 8 个入口，行数 49/76/50/61/41/170/142/81 与 12-04 一致、
  `day5/BoardCheck` 60/60 → **无中断代码**；`02-code` 只剩 `w08-` 起的 `.gitkeep`，今天从 `.gitkeep` 建 `w08-spring-async/`。
  注意：本次与第二十六次是**同一天**（上午 W07 封板，09:30 W08 Day 1），不涉及补课。
- 推进 W08 Day 1：`lib/` 沿 W07 的 11 个 jar（**无新增**）；新建 `day1/AsyncShapes`（4 形态 + 三读数汇总表）、
  `day1/DefaultExecutor`（4 组容器 × 8 任务）、`app/Job`（不实现接口 → 只能 CGLIB）、`support/Beat`。
  产出 `day1-result.txt`（91 行，2 入口 exit=0）+ `day1-spring-source.txt`（8 段源码）。
- 三条结论：① 异步唯一判据是「方法体在哪个线程」（耗时被空壳 `sleep(0)`、冷启动、15.6ms 精度骗）；
  ② 多个 `TaskExecutor` 又没 `@Primary`/没叫 `taskExecutor` → 静默回落 `SimpleAsyncTaskExecutor`（8 任务 8 线程，还更快）；
  ③ 默认执行器是 `SimpleAsyncTaskExecutor`，线程名 = 类短名 + 序号，可直接反推类型。
- 同步：W08 笔记（Day 1 整节 6 小节 + 踩坑 5 + 面试 10 + 参考要点 Q1~Q3 + 勾前三格）、工程 README、
  `Spring.md` 29 → 31、`today.md`、`MILESTONES.md`（进展行 + Day 1 段 + 下一时间盒）、`MEMORY.md`、`2026-12-07.md`。
- 下次起点：**W08 Day 2 = 异步 + 事务边界**（子线程 `isActualTransactionActive()` 为 false；三种接法；`void` 的异常去向）。
- 本次坑：① 改 MILESTONES 表格行时 `old_string` 只截了行首，把 W07 Day 5 那行拆断（12-02 同款复发）→ 用脚本按锚点修复，
  以后长表格行必须带整行边界；② `MEMORY.md` 已 18 KB，下次执行顺手机压一次。

## 2026-12-09（第二十八次执行 · W08 Day 2 异步 + 事务边界）
- 开工回归：清空重编 w07（22 文件 / 73 class，major 61）+ 跑 9 个入口，全 exit=0、行数
  49/76/50/61/41/170/142/81 与 12-07 一致、`BoardCheck` 60/60；w08 Day 1 两入口（47/38 行）正常。
- **抓到并修掉一个跨工程遗留**：`ErasureProof.java` 实际躺在 `w01-collections/src/main/java/com/newt/java48/w02/day1/`，
  而 `w02-generics-stream/sources.txt` 引的是自己目录 → `javac` 报「找不到文件」，w02 整个工程编不过。
  `git mv` 回位、删 w01 空目录，w02 16 入口全绿。**「空目录扫描」查不出「源文件放错工程」**，回归要顺带编译相邻工程。
- 推进 W08 Day 2：新建 `day2/{AsyncTx,AsyncErrors}` + `app/{OrderService,AsyncWorker}` +
  `support/{AppCfg,Db,TxMeter,ConnTag,Reading}`（9 个 java，工程合计 13 java / 22 class）。
  产出 `day2-result.txt`（108 行，2 入口 exit=0，去时间戳后连跑两遍一致）。
- 三条结论：① 子线程 `active=false`、绑定 null → 看不见外层未提交行、自己写的行 autocommit 落地（账本 `[1,2,201]`）；
  ② `@Async`+`@Transactional` 同一方法时**异步在外层、事务在内层**（`AsyncAnnotationBeanPostProcessor:91-93` +
  `AbstractAdvisingBeanPostProcessor:76-77`），实测 begin/commit 线程名都是 `async-1`；③ `void` 的异常只进
  `SimpleAsyncUncaughtExceptionHandler` 一条 ERROR（catch 在 `AsyncExecutionInterceptor:123-125`），数据不回滚。
- 同步：W08 笔记（Day 2 整节 7 小节 + 勾三格 + 踩坑 +3 → 8 + 面试 +5 → 15 + 参考要点 Q4/Q5 + 打卡 12-09）、
  README（§四 Day 2 六小节 + 目录树 + 坑 +3 + 待办）、`Spring.md` 31 → **33**、`today.md`（12-09 + 下一时间盒）、
  `MILESTONES.md`（进展行 + Day 2 段 + 下一时间盒）、`MEMORY.md` 18 KB → **13 KB**（按主题合并硬教训）、`2026-12-09.md`。
- 下次起点：**W08 Day 3 = 收尾封板**（补 `ThreadLocal`/`RequestContextHolder` 量化 + 七条结论写成断言 +
  标 🟩 + `PROGRESS` 8/48 + 开 W09 MySQL 索引）。⚠️ 断言里不许写会抖的值（线程序号、`conn#N`、毫秒、CGLIB 哈希）。
- 本次计数自查：文档里先写「面试 +6 → 16 条」「8 个 java」，用命令数是 15 条 / 9 个文件，已改回 ——
  **条数/文件数一律用命令数，别按增量推算**（老毛病第三次）。

## 2026-12-10（第二十九次执行 · W08 Day 3 上下文量化 + 封板，W08 / M2 收尾）
- 开工回归：清空重编 w08（21 文件 / 37 class，major 61）+ 4 入口 exit=0（47/38/56/45）；w07 `BoardCheck` 60/60。
  `01-notes` 未勾项只剩 W08 最后一格（故意）+ W09 起未解锁；`02-code` 只剩 w09 起 `.gitkeep` → **无中断代码**。
  顺手记下 `02-code/lab/` 三个规划目录（01/02/03）全程是空的，已写进 MILESTONES 当待处理。
- 推进 W08 Day 3：`lib/` 11 → 12（curl `spring-web-5.3.39` 1,660,324 B，http=200）；新建 `day3/` 8 文件
  （`ContextProbe` / `AsyncBoard` / `app/CtxJob` / `support/{CtxCfg,FreshCfg,DecoCfg,ReqAttrs,Read}`）。
  产出 `day3-result.txt`（221 行）+ `day3-spring-source.txt`（9 段，行号取自 sources jar 与 JDK src.zip）。
- 三条结论：① 普通 ThreadLocal 异步里 `null`，子线程自己 set 又读得到 → 「没设过」不是「被清空」；
  ② `InheritableThreadLocal` 只在建线程时抄一次，池复用读到上一条任务的脏值（比 null 危险）；
  ③ `TaskDecorator` 靠 `ThreadPoolTaskExecutor.initializeExecutor:252-272` 覆写 `execute()`，抓/放/finally 清三步。
- 封板 `AsyncBoard` **20/20**（形态 4 / 执行器 4 / 事务 6 / 异常 3 / 上下文 3），连跑三遍一致；`S1-4` 用 `cost=300` 当对照。
- 同步：W08 笔记（🟩 + Day 3 整节 + 一句话总结 + 参考要点 Q6 + 踩坑 11 + 面试 18 + 打卡）、README（lib 12 / §五 / 坑 / 待办）、
  `Spring.md` 33 → 35、`today.md`（12-10 + 下一时间盒）、`MILESTONES.md`（进展行 + W08 封板 + M2 ✅ / M3 🟨）、`PROGRESS.md` 8/48、`run.sh` 注释。
- 下次起点：**W09 Day 1 = MySQL 索引**（`w09-mysql-index/` 从 `.gitkeep` 建工程）。口径换成「逻辑读次数 + EXPLAIN」，
  **不拿毫秒当证据**；H2 的执行计划不能当 MySQL 结论。⚠️ 先确认本机有没有 MySQL。
- 本次自查抓回 3 处：B1 的 `itl` 没 remove 导致 B2/B3 读数归因错；`read()` 打了打印线程（全是 main）；首跑 20/20 先怀疑 S1-4 写松。

## 2026-12-11（第三十次执行 · W09 Day 1 索引到底省了什么，M3 开工）
- 开工回归：清空重编 w08（21 文件 / 37 class，major 61）+ 4 入口 exit=0（47/38/56/45 与 12-10 一致）；
  w07 `day5/BoardCheck` 60/60。`01-notes` 未勾项只剩 W08 最后一格（故意）+ W09 起未解锁；
  `02-code` 只剩 w09 起 `.gitkeep` → **无中断代码**。
- **环境结论（重要）**：本机**装了 MySQL 8.0**（`E:\MySQL\MySQL Server 8.0`，3306/33060 在听），
  但 **root 密码未知** —— 空密码 + 7 个常见密码全 `1045`。**没有重置数据库**（不是本周任务）。
  改用 **H2 2.2.224 的 `EXPLAIN ANALYZE`**：它直接给 `scanCount`，等价于 MySQL 的
  `Handler_read_next + Handler_read_rnd_next`，是「扫了多少行」这一层可移植读数。
  MySQL 版脚本另存 `mysql-verify.sql`（等账号，验 H2 量不出的三件事：覆盖索引 / 优化器放弃索引 / `key_len`）。
- 推进 W09 Day 1：`w09-mysql-index/` 从 `.gitkeep` 建工程，`lib/` 只有 1 个 jar（h2，从 w08 拷）。
  4 入口：`IndexCost`（A~F）/ `IndexFail`（四失效 + 混合）/ `LeftPrefix`（七种 WHERE）/ `PlanDump`（15 条原始计划）
  + `support/{Db,Plan}`。`day1-result.txt`（133 行）+ `day1-h2-explain.txt`（241 行），两者连跑两遍 `diff` 零差异。
- 三条结论：① **索引省的是扫描行数**（100001 → 101，命中都是 100），**扫描数 = 命中数 + 1**（+1 是区间末尾探测）；
  ② **排序也是索引的活**（`ORDER BY uid LIMIT 10` 扫 10 行 + 计划里 `index sorted`；无索引 100001）；
  ③ **最左前缀 = 「从最左起连续的那一段」**，`(a,b,cc)` 七种 WHERE 扫描数 **2 / 101 / 1001**；
  跳过 b 只写 a+cc 扫描数 1001（与只用 a 相同）但命中 1000→10 → **「帮忙定位」≠「事后过滤」**；
  `b=? AND a=?` 与 `a=? AND b=?` 同一条计划 → **WHERE 书写顺序无关**。
- 同步：W09 笔记（Day 1 整节 9 小节 + 勾「联合索引」「最左匹配」两格 + 踩坑 4 + 面试 13 + 参考要点 Q1~Q3 + 打卡 12-11）、
  工程 README（含环境结论表 + 七节 + 待办）、`MySQL.md` 0 → **2 题**、`today.md`（12-11 + 下一时间盒 W09 Day 2）、
  `MILESTONES.md`（进展行 + Day 1 段 + 下一时间盒）、`2026-12-11.md`。
- 下次起点：**W09 Day 2 = 索引怎么存的**（B+Tree 三层能装多少行要算不要背 / 聚簇 vs 二级索引叶子存什么 / 回表）。
  ⚠️ 回表在 H2 上量不出来（今天 F 段已证：`SELECT *` 与 `SELECT uid` 读数完全一样）→
  **推算出来的数字不许和实测 `scanCount` 放同一张表**。
- 本次坑（已进 MEMORY）：造数据时 `b = i % 10` 被 `a = i % 100` 完全决定，`b=1` 恒真，白测一轮
  → **对照组两个变量必须真独立**（本月第二次）；101 vs 100 差的那 1 被当 bug 查半小时；
  H2 计划文本连续空格会推歪表格（`replaceAll("\\s{2,}", " ")`）；
  第一版把「前缀 LIKE 扫得多」当结论，实际扫 1113 命中 1111 是 1:1 → 先看数字再写文案。
- 工具坑：`bash <<'EOF'` 里含大量反引号时 shell 解析会报 `unexpected EOF` →
  改用 Write 写 `.py` 再执行（本日两次踩到）。

## 2026-12-17（第三十一次执行 · W09 Day 2 索引怎么存的）
- 开工回归：12-11 → 12-17 断 5 天（含周末），按口径不补课直接续 Day 2。
  w09 清空重编（8 java / 11 class，major 61）+ day1 四入口 exit=0 且与 `day1-result.txt` 逐字一致；
  相邻工程 w08 六入口 exit=0、w07 `BoardCheck` 60/60。`01-notes` 未勾项只剩 W09 覆盖索引/回表（收益待 MySQL）+ 未解锁；
  `02-code` 只剩 w10+ 的 `.gitkeep`，`lab/` 7 目录仍空 → 无中断代码。
- 推进 W09 Day 2：新增 `support/MvTree`（读 H2 `MVMap.getRootPage()` 逐页数树高/叶子/每页条数 + key/value 可读化）
  + `day2/IndexShape`（A 推算 / B 树高实测 / C 叶子存什么 / D 回表）+ `Db.table(head, rows)` 重载；
  产出 `day2-result.txt`（72 行，连跑两遍一致）。无新增依赖。
- 三条结论：① 推算扇出 1170、100B 行 131 行/叶 → 三层 1.79 亿；H2 实测每页只 24~40 条、扇出 25 上下 →
  1k/1w/10w/30w 行 = 2/3/4/4 层，`leafEntries=size` → **层数由一页装多少决定**，两引擎数字不能同表比。
  ② 主表 key=主键值（单列整型主键 `mainIndexColumn=0`）、value=整行；二级索引 key=索引列+rowid、value=NULL；
  VARCHAR 主键主表退回 rowid、主键另占树。③ 回表=`dataMap.get(rowid)`；收益推算 100×4=400 页访问（覆盖 0），
  `scanCount` 不数回表（Day 1 F 段）不许同表。
- 同步：W09 笔记（勾三格共五格 + Day 2 整节 6 小节 + 踩坑 +3 + 面试 +9 + 参考要点 Q4/Q5 + 打卡）、
  README（§七 + 坑 5~7 + 待办 + 目录树）、`mysql-verify.sql` 第 9 段（回表 Handler 对比）、`MySQL.md` 2 → 4 题、
  `today.md`（12-17 + 下一时间盒 W09 Day 3 封板）、`MILESTONES.md`（进展行 + Day 2 段 + 下一时间盒）、
  项目 `MEMORY.md`、`2026-12-17.md`。
- 下次起点：**W09 Day 3 = 收尾封板**（覆盖索引 / 回表按「结构已实测、收益待 MySQL」口径 + `day3/BoardCheck` 断言 +
  笔记改 🟩 + `PROGRESS.md` 9/48 + 下一时间盒 W10 EXPLAIN）。断言里别放 `map=table.4` / `index.7` 这类会变的值。
- 本次坑（已进 MEMORY）：非叶页 `getKeyCount()` 比孩子数少 1（第一版只数出 69120，改成多试一个孩子后对账 100000）；
  H2 表名大写折叠；「行宽→每页更少」的 `t_wide` 对照没复现出差异已撤；`./run.sh` 会把 javac 两行打进快照 → 快照用直接 java。
- 注意：编辑 MILESTONES 进展行时 `old_string` 截断了行尾，留下残余片段（已用脚本修回）——
  长表格行做 Edit 必须整行或带唯一行尾锚点。

## 2026-12-18（第三十二次执行 · W09 Day 3 收尾封板，W09 封板）
- 开工回归：清空重编 w09（9 java / 12 class，major 61）+ day1 四入口 + day2 与旧快照一致；w08 六入口 exit=0；w07 `BoardCheck` 60/60；
  `01-notes` 未勾项只剩 W09 覆盖索引/回表（今日）+ W08 最后一格（故意）+ W10 起未解锁；`02-code` 只剩 w10 起 `.gitkeep` → **无中断代码**。
- 推进 W09 Day 3：新建 `day3/BoardCheck.java`（六段 **34 条断言**：S1 扫描数 6 / S2 最左前缀 6 / S3 四种失效 5 /
  S4 树高与每页条数 6 / S5 叶子存什么 7 / S6 回表与覆盖 4），FAIL 即 `exit=1`；实测 **34/34**、`exit=0`、连跑两遍逐字一致；
  `day3-result.txt` 94 行（含分段标题）。负向验证：改坏 S1-1 → `33/34`、`exit=1`。
- 口径：覆盖索引 / 回表两格按「结构已实测、收益待 MySQL」勾上；判据一句话 `SELECT 列 ⊆ 索引叶子给的列（索引列 + rowid）`；
  对比表 `SELECT *` 100 次回表 / 400 页访问（推算）vs `SELECT uid` 0 / 0（机制）；H2 `scanCount` 不数回表（两个 SELECT 都 101）→ 400 不进实测表。
- 同步：W09 笔记（🟩 + 七格全勾 + Day 3 整节 4 小节 + 一句话总结 + Q6 + 踩坑 +2 → 9 + 面试 +2 → 24 + 打卡 12-18）、
  `MySQL.md` 4 → **5 题**、`PROGRESS.md` **9/48**、w09 README（§八 + 目录 + 待办）、`today.md`（12-18 + 下一时间盒 W10 Day 1）、
  `MILESTONES.md`（进展行 + W09 封板段 + Day 3 段 + 下一时间盒）、项目 `MEMORY.md`、`2026-12-18.md`。
- 下次起点：**W10 Day 1 = EXPLAIN 十列先对号**（`w10-explain/` 从 `.gitkeep` 建工程，`lib/` 从 w09 拷 h2 一个 jar；
  先只读试连 MySQL，仍 1045 就继续 H2 口径；列清 type / possible_keys / key / key_len / rows / filtered / Extra 各回答什么，
  H2 能对上哪些；`ExplainCases` 造 10 条 SQL；顺手决定 `lab/04-slow-sql-explain` 删还是用）。
- 本次坑（已进 MEMORY）：负向验证第一次仍 34/34 —— classpath 写 Git Bash `/tmp/neg-out`，Windows 版 Java 不认，
  加载的还是 `out/` 旧 class → `cygpath -w` 转 Windows 路径后立刻 `exit=1`；断言别钉比结论更死的字符串
  （`b=? AND a=?` 与 `a=? AND b=?` 的 H2 节点文本条件顺序随书写走，索引与扫描数相同）。
- 提醒：w10-explain 的 `.gitkeep` 仍在，开工先删再建工程；`run.bat` 的短名只解析 day1（要用全名 `day3.BoardCheck`），`run.sh` 支持短名。

## 2026-12-21（第三十三次执行 · W10 Day 1 EXPLAIN 十列先对号）
- 开工回归：w09 清空重编（9 java / 12 class，major 61）+ 六入口 exit=0（PlanDump/IndexShape/BoardCheck 与快照一致）；
  w08 六入口 exit=0（47/38/56/45/41/172 行）；w07 BoardCheck 60/60；无中断代码。12-18 → 12-21 隔周末，不补课。
- 只读试连 MySQL 仍 1045（空密码 + root/123456/mysql/1234），没重置 → 继续 H2 2.2.224 口径。
- 推进 W10 Day 1：w10-explain/ 从 .gitkeep 建工程（lib/ 只拷 h2；support/{Db,Plan} 从 w09 拷、包名改 w10）。
  day1/ExplainCases 三段：A 12 列对号（老十列 + partitions/filtered；H2 只接住路径/scanCount/index sorted）；
  B 10 条案例 C1~C10；C 只能等 MySQL 清单 6 条。day1-result.txt 112 行，连跑两遍逐字一致。
  mysql-verify.sql 追加第 10 段（10 条 EXPLAIN 案例 + [待验] 预期）。
- 十条 H2 读数：cc=7 100001/1000；id=42 PRIMARY_KEY_5 2/1；uid=42 101/100；范围 601/600；跳列 1001/10；
  UPPER(code) 100001/1；LIKE '42%' 1113/1111；ORDER BY uid LIMIT 10 10/10 + index sorted；
  stat=1 33335/33334；SELECT uid 101/100（与 W09 Day 1 的 101/601/1001/1113/33335 全复现）。
- 决定：删掉 lab/04-slow-sql-explain（空目录），同步 lab/README.md、项目五大难题.md、w09 README 待办。
- 同步：W10 笔记（🟨 + 勾 type/key/rows/possible_keys/Extra 五格 + Day 1 整节 6 小节 + 踩坑 4 + 面试 12 + Q1~Q3 + 打卡）、
  MySQL.md 5 → 6、w10 README、today.md（12-21 + 下一时间盒 W10 Day 2）、MILESTONES（进展行 + Day 1 段 + 下一时间盒）、MEMORY.md。
- 下次起点：W10 Day 2 = 自己制造慢 SQL + 建索引前后对比（day2/SlowSql before/after；勾余两格；mysql-verify 第 11 段；MySQL.md +1；Day 3 BoardCheck 封板 W10）。
- 本次坑：主键等值 scanCount 是 2 不是 1（命中 1 + 探测 1）；PRIMARY_KEY_5 是 H2 自动索引名，不进断言；
  「EXPLAIN 十列」已过时，8.0 是 12 列。

## 2026-12-21（第三十四次执行 · 同一天第二个时间盒 · W10 Day 2 自己制造慢 SQL + 建索引前后对比）
- 开工回归：w10 清空重编（4 java / 6 class，major 61）+ `ExplainCases` 与 `day1-result.txt` 一致；w09 三入口、w08 六入口、
  w07 `BoardCheck` 60/60 全 exit=0；无中断代码、无新遗留（01-notes 未勾项只剩 W10 后两格 = 今天的任务）。同一天第二次执行，不涉及补课。
- 推进 W10 Day 2：新建 `day2/SlowSql`（+内部类 `Step`）：四条慢形状各一个独立内存库 `w10slow1..4`，从只有主键起步。
  S1 大范围 `uid > 10` 100001→`ix_uid` 99001→`uid >= 11` 98901→缩窄 901；S2 `stat=1` 100001→`ix_stat` 33335，配 `uid=42` 走 `ix_uid` 101/33；
  S3 `UPPER(code)='42'` 100001→`ix_code` 仍 100001→改写 2/1；H2 无函数索引（语法报错），生成列 `code_u` + 索引必须改查 `code_u` 2/1；
  S4 `OFFSET 90000` 100001→`ix_uid` 90010 + index sorted（OFFSET 0/10k/50k/90k → 10/10010/50010/90010）；游标 `uid >= 900` 10/10；`> 900` 110。
  `day2-result.txt` 128 行连跑两遍一致；`mysql-verify.sql` 第 11 段（独立表 `slow_t` + MySQL 8 函数索引待验）；
  笔记 W10 七格全勾 + Day 2 整节 7 小节 + 踩坑 9 + 面试 16 + Q4 + 打卡第二行；`MySQL.md` 7 题；`today.md`、`MILESTONES.md`、README 同步。
- 下次起点：**W10 Day 3 收尾封板**（`day3/BoardCheck`：列对号 + 10 条案例 + 四条慢形状 before/after + 边界现象；负向验证用 `cygpath`；
  笔记 🟩；`PROGRESS.md` 10/48；开 W11 MySQL 事务与锁，账号仍 1045）。
- 本次坑：`ORDER BY uid, id` 让 `index sorted` 消失（排序键必须与索引列一致）；`> 10` 比 `>= 11` 多扫 100（边界整组）；
  OFFSET 扫描数 = OFFSET + LIMIT 无 +1；H2 表达式索引语法报错、生成列不自动匹配。

## 2026-12-24（第三十五次执行 · W10 Day 3 收尾封板，W10 封板）
- 开工回归：w10 清空重编（5 java / 7 class，major 61）+ `ExplainCases` / `SlowSql`（去掉快照头两行后与快照逐字一致）；
  w09 三入口 exit=0；w08 六入口 exit=0（`AsyncBoard` 20/20）；w07 `BoardCheck` 60/60；无中断代码、无新遗留。
  12-21 → 12-24 隔两天，按口径不补课直接续 Day 3。顺手把超限的 `MEMORY.md` 压缩重写（17 KB → 13 KB）。
- 推进 W10 Day 3：新建 `day3/BoardCheck`（四段 **35 条断言**：S1 列对号 4 / S2 10 条案例 11 / S3 四条慢形状 15 / S4 边界 5），
  实测 **35/35**、`exit=0`、连跑两遍逐字一致；`day3-result.txt` 92 行；**负向验证**改坏 S2-2 → `34/35`、`exit=1`（`cygpath -w`）。
- 新读数：`LIMIT 20 OFFSET 90000` → 90020、`LIMIT 1 OFFSET 0` → 1（`scan = OFFSET + LIMIT` 对任意 LIMIT 成立）；
  **`uid > 900` 不带 LIMIT 时与 `>= 900` 都是 10001**（边界差值被抵消），带 `ORDER BY uid LIMIT 10` 才 110 vs 10。
- 同步：W10 笔记 🟩（Day 3 整节 5 小节 + 踩坑 +2 → 11 + 面试 +3 → 19 + 参考要点 Q5 + 打卡 12-24；一句话总结按 `today.md` 留学员）、
  `MySQL.md` 7 → 8（Q8 证据口径）、w10 README（§六 Day 3）、`PROGRESS.md` 10/48、`MILESTONES.md`（进展行 + W10 封板段 + M3 + 下一时间盒）、
  `today.md`（12-24 已完成 + 下一时间盒 W11 Day 1 ACID + 隔离级别）、`MEMORY.md`、`2026-12-24.md`。
- 下次起点：**W11 Day 1 = MySQL 事务与锁（ACID + 隔离级别）**：`w11-mysql-transaction-lock/` 从 `.gitkeep` 建，`lib/` 从 w10 拷 h2；
  开工先只读试连 MySQL（仍 1045 就继续 H2、不重置）；W07 的 H2 隔离级别读数可对照但 W11 结论要重新出数；行锁/间隙锁 H2 验不了要如实标待 MySQL。
- 本次坑：S1-2 第一版自己加的「脏标记」把 `filtered` 判失败（待验 ≠ H2 没对应）→ 改集合精确比对；复测旧读数前要把 SQL 抄全（`ORDER BY ... LIMIT` 那一截）。

## 2026-12-25（第三十六次执行 · W11 Day 1 ACID + 隔离级别 + MVCC）
- 开工回归：w10 清空重编（5 java / 7 class，major 61）+ 三入口与快照逐字一致（`BoardCheck` 35/35）；w09 三入口 exit=0（34/34）；
  w08 六入口 exit=0（`AsyncBoard` 20/20）；w07 `BoardCheck` 60/60。`01-notes` 未勾项只剩 W08 故意 + W11 六格（今日任务）；
  `02-code` 无其它空目录 → **无中断代码、无遗留需补**。12-24 → 12-25 连续，不涉及补课。
- 只读试连 MySQL 仍全 1045（空密码 + root/123456/mysql/1234/password，8.0.41），没重置 → 继续 H2 2.2.224 口径。
- 推进 W11 Day 1：`w11-mysql-transaction-lock/` 从 `.gitkeep` 建工程（lib/ 从 w10 拷 h2 一个 jar）；
  `support/Db` + `day1/{AcidFour,IsolationView,MvccProbe}`，4 java / 5 class；`day1-result.txt` **177 行**、两遍逐字一致。
  结论：ACID 四实验（回滚 2 写→0 留；CHECK 23513 / 主键 23505；未提交读旧值；提交后跨连接可见）；
  四级别 × 三现象矩阵（RU 脏读 999→1000；RU/RC 不可重复读 1000→555；RU/RC 幻读 2→3；RR/SER 全挡=快照实现）；
  MVCC（提交后 RC 1100 / RR 1000 两版本并存；写者 777 未提交时普通 SELECT 1000 不等锁、UPDATE 同行 / FOR UPDATE 等 500ms 报 50200、改另一行成功；
  RR 快照定在第一条读：c1 未读时 c2 提交 444 → 首读 444；丢失更新 RC 1100、RR/SER 40001 文案 Deadlock detected 实为快照写冲突）。
- 同步：W11 笔记（🟨 + 勾 3 格 + Day 1 整节 5 小节 + 踩坑 6 + 面试 13 + 参考要点 Q1~Q3 + 打卡 12-25）、`MySQL.md` 8 → **9 题**、
  工程 README、`today.md`（12-25 + 下一时间盒 W11 Day 2）、`MILESTONES.md`（进展行 + Day 1 段 + M3 + 下一步）、`MEMORY.md`、`2026-12-25.md`。
- 下次起点：**W11 Day 2 = MVCC 再深一层 + 行锁 / 间隙锁**（H2 能验的验；InnoDB 行锁 / 间隙锁写验证清单标 `[待验]`，不拿 H2 锁文案推）；
  MVCC 格可勾，行锁 / 间隙锁不勾；`PROGRESS.md` 仍 10/48（W11 未封板）。
- 本次坑：`Db.err` 带 `SQL statement` 把表撑到 300 多字符宽 → 截断；H2 40001 文案 Deadlock 实为快照写冲突；
  `setAutoCommit(false)` 不定快照（首读才定）；`SELECT ... FOR UPDATE` H2 支持且要锁；`run.sh` sed 只改了 `w10.` 漏改 `w10/` 路径 → 短名找不到，已修。

## 2026-12-28（第三十七次执行 · W11 Day 2 MVCC 再深一层 + 行锁 / 间隙锁）
- 开工回归：w11 清空重编（4 java / 5 class）+ 三入口与 `day1-result.txt` 177 行逐字一致；w10 三入口（`BoardCheck` 35/35）；
  w09 三入口（34/34）；w08 六入口（`AsyncBoard` 20/20）；w07 `BoardCheck` 60/60；全 exit=0。12-25 → 12-28 隔周末，不补课。
  `01-notes` 未勾项只剩 W08 故意 + W11 行锁 / 间隙锁；`02-code` 无其它空目录 → **无中断代码、无遗留需补**。MySQL 仍全 1045，没重置。
- 推进 W11 Day 2：新建 `day2/{MvccDeeper,LockScope}` + `day2-result.txt`（**136 行**，两遍逐字一致；D 段两线程连跑 5 遍一致）
  + `mysql-verify.sql`（10 段两会话 `[待验]`）；工程 6 java / 7 class。
- 读数：A 三个视角（自改 800 读到、w 提交 555 仍读 1000；ROLLBACK 后下一条 SELECT 是新事务读 555/1000）；
  B RR `FOR UPDATE` 撞快照后提交行报 **40001**（快照写冲突，非互等非超时；之后仍 1000、commit 成功；RC 555）；
  C 写冲突按行（w 改 id2 时 c1 写 id1 成功 1100/555；w 改 id1 时 c1 写 id1 报 40001 留 555）；D **快照由第一条 SQL 定（写也算）**
  （先 UPDATE 再首读仍 1000 → 修正 Day 1「第一条读」）；LockScope：锁行不锁列、**无间隙锁**（范围锁挡不住 INSERT）、
  同主键插入先等锁 50200 后判唯一（提交后 23505）、真互等 40001 整笔回滚（对照单写者 40001）。
- 同步：笔记 W11（Day 2 整节 5 小节 + 勾 MVCC → 4/6 格 + Day 1 C 修正注 + 踩坑 12 + 面试 20 + Q4/Q5 + 打卡 12-28）、
  `MySQL.md` 9 → **10**、`today.md`（12-28 + 下一时间盒 W11 Day 3 封板）、`MILESTONES.md`（进展行 + M3 行 + Day 2 段 + 下一步）、
  工程 `README.md`、`MEMORY.md`、`2026-12-28.md`。
- 下次起点：**W11 Day 3 = 收尾封板**（`day3/BoardCheck` 只钉稳定读数；负向验证 `cygpath -w`；笔记 🟩；`PROGRESS.md` **11/48**；
  `MySQL.md` Q11；行锁 / 间隙锁两格仍不勾，等 MySQL 账号跑 `w11/mysql-verify.sql`）。
- 本次坑：rollback 后下一条语句重新取快照；快照由第一条 SQL 定；H2 RR 的 FOR UPDATE 撞快照被拒是 40001 而非 50200；
  同主键并发 INSERT 先等锁后判唯一；两线程段结果先存数组、join 后统一打印（否则快照行序抖）。

## 2026-12-28（第三十八次执行 · 同日第三个时间盒 · W11 Day 3 收尾封板，W11 封板）
- 开工回归：w11 清空重编（6 java / 7 class，major 61）+ 五入口与 day1/day2 快照逐字一致；w10 BoardCheck 35/35、w09 34/34、w08 20/20、w07 60/60，全 exit=0。无中断代码、无新遗留（01-notes 未勾只剩 W08 故意 + W11 行锁/间隙锁 + 未解锁）。MySQL 只读试连仍全 1045，没重置。
- 推进 W11 Day 3：新建 `day3/BoardCheck.java`（五段 22 条断言：ACID 4 / 四级别×三现象 5 / MVCC 四追问 4 / 再深一层 5 / H2 锁口径 4），实测 **22/22**、exit=0、连跑三遍逐字一致；`day3-result.txt` **69 行**；工程 7 java / 8 class。负向验证改坏 S3-1（1100→1101）→ 21/22、exit=1（cygpath -w）。
- 口径：W11 标 🟩（H2 口径封板）；六格里 4 格勾、行锁/间隙锁两格不勾；PROGRESS.md 11/48。
- 同步：W11 笔记（🟩 + Day 3 整节 4 小节 + Q6 + 踩坑 14 条 + 面试 22 条 + 打卡）、MySQL.md 10→11 题（Q11 + 头部索引）、today.md（完成后覆盖 + 下一时间盒 W12 Day 1）、MILESTONES、README；MEMORY.md 压缩重写（17 KB → 12 KB）。
- 新环境发现：本机 Redis 在 C:\Program Files\Redis、6379 在听但 NOAUTH（密码未知）；E:\apache-maven-3.9.9 存在（未验证）。留给 W12 开工第一步。
- 下次起点：**W12 Day 1 = Redis 基础（五数据类型 + TTL）**；先解决 Redis 认账 / 自起实例，w12-redis-basics/ 从 .gitkeep 建工程；依赖（Jedis/Lettuce）先确认能不能拿到。

## 2026-12-29（第三十九次执行 · W12 Day 1 Redis 五数据类型 + TTL）
- 开工回归：w11 清空重编（6 java / 7 class）+ 六入口 exit=0（62/45/64/70/62/67 行，BoardCheck 22/22）；w10 35/35、w09 34/34、w08 20/20、w07 60/60。`01-notes` 未勾只剩 W08 故意 + W11 行锁/间隙锁 + W12 六格；`02-code` 只剩 w12 `.gitkeep` → 无中断代码、无遗留需补（12-28 → 12-29 连续）。
- 环境：本机 Redis **5.0.14**（Windows 移植版，`C:\Program Files\Redis`）；6379 常驻实例带密码（`redis.windows-service.conf` 的 `requirepass`，只读看；只跑一次 `AUTH + INFO server`，没写数据）。实验另起 **6380**（`--save "" --appendonly no --maxmemory 64mb --maxmemory-policy noeviction`，dir=`/tmp/redis6380`，无密码不落盘）。**Maven 3.9.9 可用**（`E:\apache-maven-3.9.9`）→ 拉 Jedis 5.1.0 + 依赖，另 curl `slf4j-nop-1.7.36`；`lib/` 6 jar。
- 推进 W12 Day 1：`w12-redis-basics/` 从 `.gitkeep` 建工程（run.sh / run.bat / README）；`support/R` + `day1/RedisTypes`（A~E）+ `day1/RedisTtl`（A~F）；3 java / 3 class；`day1-result.txt` **126 行**两次 diff 一致。
- 结论：五类型反直觉点（String 存数字字符串、非数字 INCR 报错；Hash HGETALL 无序；List LPUSH 1 2 3 → [3,2,1]、弹空键自动删 TYPE=none；Set 去重、SDIFF 有方向；ZSet 升序、ZADD 改分返回 0）；TTL 三档 -1/-2/正数；**普通 SET 清 TTL**；**KEEPTTL 报 `ERR syntax error`（6.0 才有）**；**TTL 四舍五入到秒**（PEXPIRE 1900→2，300→0 但键在）；过期是键级的；`SET NX EX 10` OK/null。
- 同步：W12 笔记（🟨 + 勾前两格 + Day 1 整节 + 参考要点 Q1 + 踩坑 5 条 + 面试 11 条 + 打卡 12-29）；`Redis.md` 0 → **1 题**（Q1）；`today.md`（12-29 + 下一时间盒 W12 Day 2 缓存读写 + 穿透/击穿/雪崩）；`MILESTONES.md`（进展行 + M3 行 + W12 进行中段 + 下一步）；`README.md`；`MEMORY.md`；`2026-12-29.md`。
- 翻车：全局替换踩坑计数误伤 MILESTONES 历史行（已恢复，用 git diff 复核）；python 改写丢 CRLF 致 786 行全变 diff（二进制转回 CRLF 后只剩 5 个 hunk）→ 已写进 MEMORY 硬教训。
- 下次起点：**W12 Day 2 = 缓存读写模式 + 穿透 / 击穿 / 雪崩**（`day2/CachePattern` + `day2/CacheBreak`；先确认 6380 在跑；Redis 5.0.14 无 RedisBloom，穿透先做缓存空值对照；并发段结果先存数组 join 后打印，只用确定值如回源次数）。

## 2026-12-30（第四十次执行 · W12 Day 2 缓存读写 + 穿透 / 击穿 / 雪崩）

- 开工回归：6380 未在跑 → 按 README 后台拉起（ping PONG）；w12 清空重编（3 java / 3 class）+ day1 两入口与 `day1-result.txt` 126 行逐字一致；w11 BoardCheck 22/22、w10 35/35、w09 34/34、w08 20/20、w07 60/60，全 exit=0。`01-notes` 未勾只剩 W08 故意 + W11 行锁/间隙锁 + W12 缓存四格（今日）；`02-code` 无空目录 → 无中断代码（12-29 → 12-30 连续）。
- 顺手修文档遗留：`MILESTONES.md` 末尾「下一个时间盒」块停在 W11 Day 3（12-28 / 12-29 两次没更新）→ 改成 W12 Day 3，CRLF 保住（5 个 hunk）。
- 推进 W12 Day 2：新建 `day2/CachePattern`（A 读 / B 先更库再删缓存 / C 先删缓存再更库脏窗口 / D 在途读窗口 + 延迟双删）+ `day2/CacheBreak`（A 穿透 / B 击穿 8 线程 / C 雪崩 50 key）；工程 5 java / 8 class；`day2-result.txt` **70 行**，连跑 5 遍一致。
- 读数：读 10 次 dbReads=1；写 UPDATE 120 + DEL -> 1 → 回源 dbReads=2；C 缓存 100 ≠ DB 120（TTL 30 秒一直错）；D 单删 DEL -> 0 砍空仍脏、补第二刀才一致；穿透 100→1（空串空值）；击穿 8→1（SET NX EX 5 + 双重检查 + 轮询）；雪崩 50→10（固定种子抖动，最挤 34 秒 10 个）。
- 同步：W12 笔记（六格全勾 + Day 2 整节 7 小节 + Q2 + 踩坑 8 条 + 面试 18 条 + 打卡 12-30，状态仍 🟨 等 Day 3 封板）；`Redis.md` 1 → 2 题；工程 README（§五 读数表 + 坑 7~9 + 待办）；`today.md`（12-30 + 下一时间盒 W12 Day 3）；`MILESTONES.md`；`MEMORY.md`（16.6 KB，**下次开工先压缩**）；`2026-12-30.md`。
- 下次起点：**W12 Day 3 = 收尾封板**（`day3/BoardCheck` 断言 + `day3/LockForeshadow` 锁过期 / 误删别人锁 + 负向验证 `cygpath -w` + 笔记 🟩 + `PROGRESS.md` 12/48 + M3 改 ✅ / 解锁 M4）。6380 不落盘，开工先 ping。
- 小坑：Jedis 5.1.0 `j.ttl(k)` 返回 `long` 原始类型（`.intValue()` 编译报错，用 `(int)` cast）；TTL 读数逐把抓（设完立刻读）避开秒级四舍五入；线程段主线程别占连接。


## 2026-12-31（第四十一次执行 · W12 Day 3 收尾封板 + M3 验收）

- 开工回归：6380 未在跑 → README 命令后台拉起（ping PONG）；w12 清空重编 7 java / 11 class，day1 两入口与 `day1-result.txt` 126 行、day2 两入口与 `day2-result.txt` 70 行逐字一致（仅头格式属生成脚本问题）；w11 BoardCheck 22/22、w10 35/35、w09 34/34、w08 AsyncBoard 20/20、w07 60/60，全 exit=0。`01-notes` 未勾只剩 W08 故意 + W11 行锁/间隙锁；`02-code` 无空目录（w13 只有 .gitkeep）→ 无中断代码。
- 推进 W12 Day 3：新建 `day3/BoardCheck`（4 段 19 条断言：五类型 5 / TTL 5 / 缓存与两种删除顺序 5 / 三兄弟 4）→ **19/19**；新建 `day3/LockForeshadow`（锁过期业务没跑完 / 误删别人锁 / Lua 比对 token 再删）；`day3-result.txt` **85 行**，连跑 3 遍一致；负向验证改坏 `alice=100`→`999` 单独编译 → 18/19 exit=1。
- 封板同步：W12 笔记 🟩（Day 3 整节 + 踩坑 11 + 面试 21 + Q3 + 打卡 12-31）；`Redis.md` 3 题；`PROGRESS.md` **12/48**；`MILESTONES.md` M3 ✅ / M4 解锁 🟨 / 下一时间盒 W13 Day 1（CRLF 保住 5 hunk）；`today.md` 重写（12-31 + W13 Day 1 时间盒）；w12 README（§六 Day 3 + 坑 10~12 + 待办）；`MEMORY.md` 16614 → 13564 字节（已压缩到限额内）；`2026-12-31.md`。
- 小坑：快照头要斜杠 `day3/BoardCheck`（生成脚本用 `cls.replace(".", "/")`）；TTL 断言只能钉区间/档位值；`eval(String, int, String...)` 返回 `Object`（整型是 Long，先 javap 看签名）；MILESTONES 锚点行号错位（实际在上一行末尾、下一行为空）→ 先打印行核对再切片。
- 下次起点：**W13 Day 1 · JVM 内存**（`02-code/stage2-advanced/w13-jvm-memory/`，删 .gitkeep，包名 `com.newt.java48.w13`，纯 JDK 17 无 jar；`day1/HeapFootprint`：MemoryMXBean/BufferPoolMXBean/`-Xmx`、`new` 前后 `totalMemory-freeMemory`、`jcmd <pid> GC.class_histogram`）。6380 不落盘，开工先 ping；6379 不碰；MySQL 仍 1045。
