---
title: 今天做什么
date: 2026-12-29
weekday: 周二
milestone: M3 · 数据层
task: W12 Day 1 — Redis 五数据类型 + TTL
status: 已完成
---

# 今天 · 2026-12-29（周二）· 已完成

> W12 开工：先解决「能不能连上 Redis」，再在**真 Redis** 上把五种数据类型和 TTL 各跑一遍。
> 结论全部来自自己另起的 **6380** 实例（Redis 5.0.14 Windows 移植版，无密码、不落盘）；本机 6379 那个带密码的常驻实例只读看了一眼配置和 `INFO`，**没写数据**。

## 一、先查的遗留

| 检查项 | 结果 |
| :--- | :--- |
| w11 清空 `out/` 重编（6 java / 7 class）+ 六入口 | ✅ 全 exit=0（62 / 45 / 64 / 70 / 62 / 67 行）；`day3/BoardCheck` 22/22、exit=0，与 `day1-result.txt` 177 行、`day2-result.txt` 136 行一致 |
| 相邻工程 w10 `BoardCheck` | ✅ **35/35**、exit=0（另跑 ExplainCases / SlowSql 正常） |
| 相邻工程 w09 `BoardCheck` | ✅ **34/34**、exit=0（另跑 IndexCost / IndexFail / LeftPrefix / IndexShape 正常） |
| 相邻工程 w08 `AsyncBoard` | ✅ **20/20**、exit=0（编译有 1 个 javax.annotation.meta 缺失警告，不影响） |
| 相邻工程 w07 `BoardCheck` | ✅ **60/60**、exit=0 |
| `01-notes` 未勾项 | 只剩 W08 故意不勾的一格 + W11 行锁 / 间隙锁 两格（等 MySQL）+ **W12 六格（就是今天要开工的）**，无其它遗留 |
| `02-code` 空目录 | 只有 `w12-redis-basics/` 的 `.gitkeep`（今天从它建工程）；`lab/` 6 个规划目录仍空 |
| 中断的代码 | 无。12-28 → 12-29 连续，不涉及断档 / 补课 |
| MySQL | 今天没再试连（账号仍未拿到，仍 `1045`，没重置） |

## 二、今天做的事

| # | 做什么 | 产出 |
| -: | :--- | :--- |
| 1 | 确认 Redis 可用 | 读出 6379 配置里的 `requirepass`（只读）→ `AUTH` 后 `INFO server` 确认版本 **5.0.14**；实验另起 **6380**（`--save "" --appendonly no --maxmemory 64mb`） |
| 2 | 确认 Maven / 客户端依赖 | `E:\apache-maven-3.9.9` 的 Maven **3.9.9 能用** → 拉下 Jedis **5.1.0** + 依赖；`lib/` 6 个 jar（含 `slf4j-nop` 止吵） |
| 3 | 建工程 `w12-redis-basics/`（删 `.gitkeep`） | `run.sh` / `run.bat` / `README.md`；`support/R`（连 6380 / 按 `w12:` 前缀清键 / 排序打印 / 抓报错原文） |
| 4 | `day1/RedisTypes`：五种数据类型 | A String / B Hash / C List / D Set / E ZSet，每条「命令 -> 返回值」 |
| 5 | `day1/RedisTtl`：TTL 六段 | A 三档读数 / B 到期取不到 / C 覆盖写清 TTL / D `SET NX EX` 上锁 / E 秒级四舍五入 / F 键级过期 |
| 6 | `day1-result.txt`（**126 行**），两次生成 `diff` 零差异 | 快照；工程 3 java / 3 class |
| 7 | 同步笔记 / 题库 / 计划 | W12 笔记（🟨，勾前两格 + Day 1 整节 + 参考要点 Q1 + 踩坑 5 + 面试 11 + 打卡）；`Redis.md` 0 → **1 题**；`today.md`、`MILESTONES.md`、工程 `README.md` |

## 三、今天的结论

1. **五种数据类型，每种记一个反直觉点**（Redis 5.0.14，`day1-result.txt`）：

   | 类型 | 实测读数 | 反直觉在哪 |
   | :--- | :--- | :--- |
   | String | `INCR counter` 10→11→16；对 `hello world` 做 `INCR` → `ERR value is not an integer or out of range`；`SETNX` 1/0 | 存的是数字字符串，不是数字类型；`SETNX` 返回 1/0，`SET … NX` 返回 OK/null |
   | Hash | `HSET` 3 字段返回 3；`HINCRBY age` 30→31→20；对 name 报 `ERR hash value is not an integer` | `HGETALL` 字段顺序不保证（打印前排序） |
   | List | `RPUSH a b c` `[a,b,c]` → `LPUSH d` `[d,a,b,c]`；`LPUSH 1 2 3` 得 `[3,2,1]` | 弹空后 `TYPE` 变 `none`，键被自动删 |
   | Set | `SADD a b c a` 返回 3；交集 `[b,c]`、并集 `[a,b,c,d]`、`SDIFF u1 u2` `[a]`、反向 `[d]` | 去重免费；差集有方向 |
   | ZSet | `ZRANGE 0 -1 WITHSCORES` `[bob=85, carol=92, alice=100]`；`ZRANK alice` 2；`ZADD` 改已存在成员返回 0；`ZINCRBY 10 bob` → 95.0 | 升序：`ZRANGE 0 0` 是最低分；`ZADD` 返回 0 是改分不是失败 |

2. **TTL 的三档读数 + 三个坑**：

   - 读数：正数 = 剩余秒；`-1` = 键在但没设过期；`-2` = 键不存在。`EXPIRE` 对不存在的键返回 `0`，`PERSIST` 成功 `1` / 再调 `0`。
   - 坑 A **覆盖写清 TTL**：`SETEX 10 v1` 后普通 `SET v2` → `TTL=-1`；`KEEPTTL` 在这台 5.0.14 上报 `ERR syntax error`（6.0 才加的选项），5.x 只能写完补 `EXPIRE`。
   - 坑 B **`TTL` 是四舍五入到秒**：`PEXPIRE 1900` → `TTL=2`；`PEXPIRE 300` → `TTL=0` 但 `HLEN` 还是 2（键还在）。判过期看 `EXISTS` / `GET` / `TTL == -2`，别用 `TTL == 0`；要精确用 `PTTL`。
   - 坑 C **过期是键级别的**：`HSET cart` 两个字段后 `PEXPIRE 300`，等 500ms → `HLEN 2→0`、`EXISTS=false`；字段没有单独 TTL。
   - 上锁：`SET lock token NX EX 10` 第一次 `OK`、第二次 `null`、`TTL=10` —— 一条命令同时完成「不存在才写」+「设过期」。

3. **口径**：以上全部是 Redis 5.0.14（Windows 移植版）6380 实例实测；6379 常驻实例没写数据。`KEYS` 只在本地实验里用于清前缀，生产要换 `SCAN`。

## 四、今天踩的坑

- **`KEEPTTL` 在这台机器上直接报 `ERR syntax error`**：一开始按「6.x 的写法」写进 `RedisTtl` C 段，跑出来才想起版本是 5.0.14 —— 把报错原文留进快照，改成「5.x 写完补 `EXPIRE`」，顺带记下版本差异。
- **`TTL` 返回 0 不代表过期**：`PEXPIRE 300` 那行 `TTL` 读出来是 0，但同一行 `HLEN` 还是 2；**1900ms 读出来是 2** 也是同一原因（四舍五入），两处凑一起才把这机制说清。
- **`HGETALL` / `SMEMBERS` 顺序不保证**：快照要两次 `diff` 一致，所以打印前统一排序，并把「为什么排序」写进注释。
- **`run.bat` 只认 day1 短名**；`run.sh` 支持短名，快照要直接 `java`（`run.sh` 会带出 javac 两行）。

## 五、环境备忘

- 6380 实例启动命令（每次开机后手动起一次，本次是后台起的）：
  `"/c/Program Files/Redis/redis-server.exe" --port 6380 --bind 127.0.0.1 --dir "$(cygpath -w /tmp/redis6380)" --save "" --appendonly no --maxmemory 64mb --maxmemory-policy noeviction`
- 跑实验：`cd 02-code/stage1-basics/w12-redis-basics && ./run.sh RedisTypes` / `./run.sh RedisTtl`
- `lib/` 6 个 jar：jedis-5.1.0 / commons-pool2-2.12.0 / json-20231013 / gson-2.10.1 / slf4j-api-1.7.36 / slf4j-nop-1.7.36
- 6379 常驻实例密码在 `C:\Program Files\Redis\redis.windows-service.conf` 的 `requirepass` 行（只读，没改）；`redis.windows.conf` 里那行是注释掉的
- `E:\apache-maven-3.9.9\bin\mvn.cmd` 能用（默认跑在 JDK 25 上，打印 jansi/Unsafe 警告但不影响下载）

---

# 下一个时间盒（60 分钟）

**W12 Day 2：缓存读写模式 + 穿透 / 击穿 / 雪崩**

> W12 还剩「缓存」四格。Day 2 不学新命令：把缓存当「数据库前面的一层」来用，每个问题配一个能跑的最小实验。

| 时间 | 做什么 | 产出 |
| -: | :--- | :--- |
| 10 分钟 | 开工回归：起 6380（若没在跑）→ `./run.sh RedisTypes` / `RedisTtl` 两次 `diff` 对齐快照；w11 `BoardCheck` 22/22；扫 `01-notes` 未勾项（应只剩 W12 缓存四格 + 两处故意 / 待 MySQL） | 全 exit=0，无中断代码 |
| 25 分钟 | 新建 `day2/CachePattern`（旁路缓存读：命中 / 未命中回源并回填；更新：先更新库再删缓存，配一组「先删缓存再更新库」的脏窗口读数；用内存 Map 当 DB、6380 当缓存） | 一个入口 + 读数快照 `day2-result.txt` |
| 15 分钟 | 新建 `day2/CacheBreak`：穿透（查不存在的 key，对照「缓存空值」）、击穿（热点 key 过期瞬间 N 线程同时回源，对照互斥重建）、雪崩（一批 key 同一秒过期 vs TTL 加随机抖动）—— 三种各一段读数 | 一个入口 + 读数 |
| 10 分钟 | 笔记 W12（勾缓存四格 + Day 2 整节 + 参考要点 Q2）+ `Redis.md` +1 题 + `README.md` / `today.md` / `MILESTONES.md` | 同步 |

> ⚠️ 提醒：
> - **6380 不落盘**，重启后数据为空；每段实验开头仍用 `w12:` 前缀清键，保证快照可重跑。
> - 用并发线程做击穿实验时，结果先写数组、join 后统一打印（防止行序抖）；读数只用「回源次数」这类确定值，不拿毫秒当证据。
> - 结论口径写清是「Redis 5.0.14 实测」还是「代码层面的机制」；布隆过滤器本机没有模块（RedisBloom），穿透先做「缓存空值」对照即可。
