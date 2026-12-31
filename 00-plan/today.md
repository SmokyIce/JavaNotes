---
title: 今天做什么
date: 2026-12-31
weekday: 周四
milestone: M3 · 数据层（封板）/ M4 · 线上能力（解锁）
task: W12 Day 3 — 收尾封板（19 条断言 + 分布式锁伏笔）
status: 已完成
---

# 今天 · 2026-12-31（周四）· 已完成

> W12 Day 3：不学新命令。把 Day 1 / Day 2 的读数写成程序自己会验的断言，把「分布式锁」的两个坑挖出来留给 W17，然后把 M3 收口。
> 环境照旧：真 Redis **5.0.14** 6380 实例（无密码、不落盘，开工先拉起）；DB 段用内存 `Map` 模拟。
> 读数是次数 / 值 / TTL 档位，不拿毫秒当证据。

## 一、先查的遗留

| 检查项 | 结果 |
| :--- | :--- |
| 6380 实验实例 | 开工时没在跑（连接被拒）→ 按 README 命令后台拉起，`redis-cli -p 6380 ping` → `PONG` |
| w12 清空 `out/` 重编（5 java / 8 class）+ day1 两入口 + day2 两入口 | ✅ 与 `day1-result.txt`（126 行）、`day2-result.txt`（70 行）逐字一致（快照头斜杠与类名点号格式上的差异不算内容差异），无中断代码 |
| 相邻工程 w11 `BoardCheck` | ✅ **22/22**、exit=0 |
| 相邻工程 w10 / w09 / w08 / w07 断言 | ✅ 35/35、34/34、20/20、60/60，全 exit=0（w08 入口名是 `AsyncBoard`） |
| `01-notes` 未勾项 | 只剩 W08 故意不勾 1 格 + W11 行锁 / 间隙锁 2 格（等 MySQL）+ W13 起未解锁；w12 六格已全勾，无其它遗留 |
| `02-code` 空目录 | 无。`w13-jvm-memory/` 只有 `.gitkeep`，是下一个时间盒的对象，按口径不算遗留 |
| 中断的代码 | 无。12-30 → 12-31 连续 |
| MySQL | 今天没再试连（账号仍未拿到，仍 `1045`，没重置） |

## 二、今天做的事

| # | 做什么 | 产出 |
| -: | :--- | :--- |
| 1 | 新建 `day3/BoardCheck`：四段 19 条断言（S1 五数据类型 5 / S2 TTL 5 / S3 旁路缓存与两种删除顺序 5 / S4 穿透·击穿·雪崩 4），FAIL 即 `exit=1` | 实测 **19/19**、`exit=0`、连跑三遍逐字一致 |
| 2 | 新建 `day3/LockForeshadow`：A 锁过期业务没跑完；B 删了别人的锁 + Lua 比对 token 再删的对照 | 一个入口，两个最小复现 |
| 3 | 生成 `day3-result.txt`（**85 行** = BoardCheck 58 + LockForeshadow 21 + 两个文件头块）；负向验证 | 连跑三遍一致；改坏 S1-5 → **18/19**、`exit=1`；工程 **7 java / 11 class** |
| 4 | 同步笔记 / 题库 / README | 笔记 W12（🟩 + Day 3 整节 5 小节 + 参考要点 Q3 + 踩坑 +3 → 11 条 + 面试 +3 → 21 条 + 打卡 12-31）；`Redis.md` 2 → **3 题**（Q3）；工程 README（§六 Day 3 + 坑 10~12 + 待办勾掉） |
| 5 | 封板同步 | `PROGRESS.md` **12/48**（W12 勾上）；`MILESTONES.md`（进展表加 12-31 行 + W12 封板段 + M3 ✅ / M4 解锁 + 下一步 + 末尾「下一个时间盒」改 W13 Day 1）；`today.md` |

## 三、今天的结论

1. **封板 19 条怎么分**（`day3/BoardCheck`，全部真 Redis 5.0.14 6380 实测）：

   | 段 | 条数 | 钉住什么 | 关键读数 |
   | :--- | ---: | :--- | :--- |
   | S1 五数据类型 | 5 | 每种类型一个反直觉点 | String `APPEND` 11 / 非数字 `INCR` 报 not an integer / `INCR` 10→11→16 / `SETNX` 1/0；Hash `HSET` 3 字段返回 3 / `HINCRBY age` 30→31 / `HDEL` 后剩 3 字段；List `[d, a, b, c]`、`LPUSH 1 2 3` 得 `[3, 2, 1]`、弹空 `TYPE=none`；Set `SADD a b c a` 3、`SINTER [b, c]`、`SDIFF` 双向 `[a]` / `[d]`；ZSet `bob=85,carol=92,alice=100`、`ZRANK` 2、`ZRANGE 0 0` 是 `[bob]`、重复 `ZADD` 0、`ZINCRBY` 95 |
   | S2 TTL | 5 | 三档 / 覆盖写 / 取整 / 键级 / 上锁 | -1、`EXPIRE 5` 后 1~5、`PERSIST` 1/0、不存在键 0/-2；`SET` 覆盖后 TTL -1、`KEEPTTL` 报 syntax error；`PEXPIRE 1900` → 2、`PEXPIRE 300` → 0 但键在；Hash 300ms 过期 → `HLEN=0`、`TTL=-2`；`SET NX EX` OK/null（值不被覆盖）、`DEL` 后 OK |
   | S3 旁路缓存 | 5 | 读 / 写 / 两种删除顺序 | 10 次读 `dbReads=1`；先更库（`dbWrites=1`）再 `DEL=1` → 回源 120、`dbReads=2`；先删缓存再更库 → 缓存 100 ≠ DB 120；在途读第一刀 `DEL=0`、补第二刀 `DEL=1` 才一致（`dbReads=2`） |
   | S4 穿透·击穿·雪崩 | 4 | 三兄弟的数字 | 穿透 100 → 1（空串 `GET=""` 且键在）；击穿 8 → 1（互斥重建、回源线程 1 个）；雪崩 50 → 10（固定种子分布 `{30=3, ..., 34=10, ...}`，最挤 34 秒 10 个） |

2. **写断言的三条纪律**（这次多防一个「时间」）：

   - 会变的数只钉区间或档位：TTL 写 `1~10`、`1~30`，不写「恰好 10」；`-1` / `-2` / `2` / `0` 由规则决定才钉死。
   - 不钉毫秒、不钉线程名：8 线程击穿只钉 `dbReads` 8 / 1 和「回源线程 1 个」。
   - 抖动用固定种子：`new Random(20261230L)`，分布每次一样才敢钉「最挤 34 秒 10 个」。

3. **负向验证**：把 S1-5 期望里的 `bob=85,carol=92,alice=100` 改成 `...alice=999`，单独编到临时目录跑 → **18/19、exit=1**，只有 S1-5 变红。classpath 用 `cygpath -w` 转 Windows 路径。

4. **分布式锁伏笔**（`day3/LockForeshadow`）：

   | 场景 | 过程 | 实测 |
   | :--- | :--- | :--- |
   | A 锁过期，业务没跑完 | A `SET lock:order:1 token-A NX EX 1`，业务要 1.3 秒；等 1300 ms 锁过期（`GET=null`），B `SET ... token-B NX EX 5` | `OK` —— A、B 同时在临界区；对照「锁 3 秒、业务 400 ms」B 抢锁得 `null` |
   | B 删了别人的锁 | A 拿锁 EX 1 → 过期 → B 拿 `token-B` → A 干完活直接 `DEL` → C 来抢 | `DEL -> 1`（删的是 B 的锁），C 的 `SET NX EX` 返回 `OK` |
   | 正确释放（Lua） | `if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end` | A 用过期 token-A 删 → `0`；B 用 token-B 删 → `1`（`GET=null`）；C 再抢 → `OK` |

   两难：不设 TTL → 持锁的人挂了锁永远不放；设了 TTL → 业务比 TTL 长就被第二个人抢进来。补法是续期（watchdog），W17 讲。
   为什么必须 Lua：「读 token」和「删」得是原子的一步。

5. **M3 验收**：W09 / W10 / W11 / W12 四份笔记 + 10 条 EXPLAIN 案例（`w10-explain/day1/ExplainCases`）+ Redis Demo（w12 五个入口）全齐 → M3 改 ✅，M4 解锁。

## 四、今天踩的坑

- **快照头写成 `day3.BoardCheck`**：生成脚本第一版拿类全名（带点）拼 `==== day3/Class ====`，第一遍看第一行才发现不对 → 改 `cls.replace(".", "/")` 重新生成。
- **TTL 不能钉「恰好 10」**：`SETEX 10` 后立刻读多半是 10，但慢 1 秒就是 9；断言全改区间 `1~10`。
- **`eval` 签名先 `javap`**：Jedis 5.1.0 用 `eval(String script, int keyCount, String... keysAndArgs)`，返回 `Object`（整型回复是 `Long`）。
- **主线程不在并发段占连接**：S4-3 的 8 个线程各借一条连接，池子（默认上限 8）会被借满，主线程先关掉自己的连接再 `submit`。

## 五、环境备忘

- 6380 实例启动命令（本次是后台起的）：
  `"/c/Program Files/Redis/redis-server.exe" --port 6380 --bind 127.0.0.1 --dir "$(cygpath -w /tmp/redis6380)" --save "" --appendonly no --maxmemory 64mb --maxmemory-policy noeviction`
- 跑实验：`cd 02-code/stage1-basics/w12-redis-basics && ./run.sh BoardCheck` / `./run.sh LockForeshadow`
- 负向验证：改坏的 `BoardCheck.java` 单独 `javac -d "$(cygpath -w /tmp/w12neg/out)"`，再 `-cp "$(cygpath -w /tmp/w12neg/out);out;lib/*"` 跑
- `lib/` 不变，仍 6 个 jar（jedis-5.1.0 / commons-pool2-2.12.0 / json-20231013 / gson-2.10.1 / slf4j-api-1.7.36 / slf4j-nop-1.7.36）
- 快照用直接 `java` 生成（带 `-Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8`），`./run.sh` 会把 javac 两行带进去
- 6379 常驻实例今天没碰（带密码）

---

# 下一个时间盒（60 分钟）

**W13 Day 1 · JVM 内存（从 `.gitkeep` 建 `w13-jvm-memory/`：堆里有什么 + 一个对象到底占多少字节）**

> M4 · 线上能力第一篇。前 12 周都在「用」JVM，从这一周起看它内部：对象在哪、占多大、什么时候被回收。
> 口径照旧：只信自己量出来的读数（MXBean / `jcmd` / `-Xmx` 参数对照），不拿「书上说 16 字节」当结论。

| 时间 | 做什么 | 产出 |
| -: | :--- | :--- |
| 10 分钟 | 开工回归：起 6380 → w12 清空重编（7 java / 11 class）+ day1 / day2 / day3 六个入口与三份快照逐字一致；w11 / w10 / w09 / w08 / w07 断言全绿；扫未勾项 | 全 exit=0，无中断代码 |
| 35 分钟 | 新建 `w13-jvm-memory/`（删 `.gitkeep`；`run.sh` / `run.bat` 照 w12 改包名 `com.newt.java48.w13`；**不需要 jar**，纯 JDK 17，`-cp out` 即可）；新建 `day1/HeapFootprint`：A `ManagementFactory.getMemoryMXBean()` 读堆 / 非堆、`BufferPoolMXBean` 读直接内存、`-Xmx` 参数对照；B `new` 前后 `totalMemory - freeMemory` 差（先 warmup + `System.gc()` 降噪）；C `jcmd <pid> GC.class_histogram` 对比 4 个类「每对象字节」= 对象头 12 + 字段 + 8 字节对齐 | `day1-result.txt` 两遍逐字一致 |
| 15 分钟 | 同步：W13 笔记（🟨 + 勾「堆」「对象」+ Day 1 整节 + 踩坑 + 面试 + 参考要点 + 打卡）；`today.md` 覆盖；`MILESTONES.md`（进展表 + M4 进展 + 下一个时间盒）；工程 `README.md` | 同步完 |

> ⚠️ 提醒：
> - JVM 读数会抖：堆读数先 `System.gc()` 再读、对象大小用「平均每个实例字节」并确认 `instances` 数对得上；抖的值不进断言。
> - `jcmd` 在 `C:\Program Files\Java\jdk-17\bin`；进程内取 pid 用 `ProcessHandle.current().pid()`（Git Bash 的 `$!` 是 MSYS pid）。
> - 下一个时间盒（W13 Day 2）暂定「栈 + 方法区 + 类加载」：`-Xss` 对照递归深度、`-XX:MetaspaceSize` / `Inspect`、类加载三步。
