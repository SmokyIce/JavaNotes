# W12 · Redis 基础

> **第一阶段 · 打基础（W01–W12）** ｜ 预计投入 ≈ 7 小时（每天 60 分钟）
> 状态：🟨 进行中（Day 1 完成 12-29：五数据类型 + TTL 已勾；缓存 / 穿透 / 击穿 / 雪崩 四格待后面时间盒）　｜　开始日期：2026-12-29　｜　完成日期：____-__-__

> 💡 第一阶段收口：Java / Spring / MySQL / Redis 四件套。此时开始有自己的项目雏形。

---

## 一、本周知识点

- [x] String / Hash / List / Set / ZSet
- [x] TTL
- [ ] 缓存
- [ ] 缓存穿透
- [ ] 缓存击穿
- [ ] 缓存雪崩

> Day 1（12-29）勾前两格：在真 **Redis 5.0.14** 上跑 `day1/RedisTypes`（五类型）+ `day1/RedisTtl`（TTL 六段），
> 读数见 `day1-result.txt`（126 行，两次生成逐字一致）。实例是自己另起的 **6380**（无密码、不落盘），
> 本机 6379 那个带密码的常驻实例只读看了一眼配置、没写数据。
>
> 「缓存」四格留给后面的时间盒：旁路缓存读写 + 穿透 / 击穿 / 雪崩 三兄弟各配一个能跑的最小复现。

## 二、核心问题（能用自己的话脱稿讲出来，才算学会）

1.
2.
3.

## 三、代码 / 实验

- 代码目录：`02-code/stage1-basics/w12-redis-basics/`
- 本周动手内容：

```text
day1/RedisTypes  A String / B Hash / C List / D Set / E ZSet（每种类型一组最小命令 + 返回值）
day1/RedisTtl    A TTL 三档 / B 到期取不到 / C 覆盖写清 TTL / D NX EX 上锁 / E 秒级取整 / F 键级过期
support/R        连 127.0.0.1:6380、按 w12: 前缀清键、集合排序打印、抓报错原文
```

---

### Day 1 · 2026-12-29（周二）· 「五种数据类型 + TTL：命令在真 Redis 上长什么样」

#### 1. 环境与口径（两个实例别弄混）

| 项 | 结论 |
| :--- | :--- |
| Redis 版本 | `redis-server.exe` / `redis-cli.exe` 在 `C:\Program Files\Redis`，**v5.0.14**（Windows 移植版）；`INFO server` 里 `redis_version:5.0.14`、`os:Windows` |
| 6379 常驻实例 | 在听，`PING` 回 `NOAUTH`；密码写在 `redis.windows-service.conf` 的 `requirepass` 行（只读看了一眼）。用它 `AUTH` 后只读跑了一次 `INFO server`，**没改配置、没往里面写键** |
| 6380 实验实例 | 自己另起：`--port 6380 --save "" --appendonly no --maxmemory 64mb`，无密码、不落盘，数据目录在临时目录 |
| 客户端 | `E:\apache-maven-3.9.9` 的 Maven **3.9.9 能用**（旧结论「本机无 Maven」作废）→ 拉下 `jedis-5.1.0` 及依赖；`lib/` 共 6 个 jar，含 `slf4j-nop` 止吵 |
| 快照 | `day1-result.txt` 126 行，两次生成 `diff` 零差异；`RedisTypes` 与 `RedisTtl` 各自开头都按 `w12:` 前缀清键 |

> 为什么另起 6380：6379 是别人的常驻实例，写实验键会污染它的数据；6380 想怎么 `DEL` 都行，重启就干净。

#### 2. 五种数据类型（`day1/RedisTypes`）

共同规矩：每条打印「命令 -> 返回值」，右边的注释是返回值的意思。五种 `TYPE` 实测正好是 `string / hash / list / set / zset`。

**A. String：值就是一段字节，数字也是字符串**

| 命令 | 实测 | 说明 |
| :--- | :--- | :--- |
| `SET greeting hello` | `OK` | 覆盖写，不带 NX/XX 永远成功 |
| `APPEND greeting " world"` | `11` | 返回追加后的长度 |
| `STRLEN greeting` | `11` | |
| `INCR counter`（初值 10） | `11`；`INCRBY 5` → `16` | 整条命令原子执行 |
| 对 `hello world` 做 `INCR` | `JedisDataException: ERR value is not an integer or out of range` | 存的是数字**字符串**，不是数字类型 |
| `SETNX lock 1` 两次 | `1`、`0` | 1 = 设置成功，0 = 已存在；和 `SET … NX`（OK / null）是两套返回风格 |
| `MSET a A b B` + `MGET a b none` | `[A, B, null]` | 不存在的键给 null |

**B. Hash：一个键下面挂一张字段表**

| 命令 | 实测 |
| :--- | :--- |
| `HSET user:1` 三个字段 | 返回 `3`（新增字段数） |
| `HEXISTS name / phone` | `true / false` |
| `HSETNX name bob`（name 已存在） | `0`，不改；`HSETNX phone 138` → `1` |
| `HINCRBY age 1`、`HINCRBY age -11` | `31` → `20`；对 name 做 `HINCRBY 1` → `ERR hash value is not an integer` |
| `HGETALL` | 5 个字段；`HDEL email` → 1，`HLEN` → 4 |

> `HGETALL` 的字段顺序不保证，打印前按字段名排序 —— 快照才每次一样。练的时候别把它当有序 Map 用。

**C. List：有序、可重复、两头进出**

| 命令 | 实测 |
| :--- | :--- |
| `RPUSH tasks a b c` | 长度 `3` → `[a, b, c]` |
| `LPUSH tasks d` | 长度 `4` → `[d, a, b, c]`（从左边进） |
| `LPOP` / `RPOP` | `d` / `c`，剩 `[a, b]` |
| `LINDEX 0` / `LINDEX -1` | `a` / `b` |
| 弹空后再 `LPOP` | `null`，不报错 |
| `LPUSH list:lp 1 2 3` | `[3, 2, 1]`（逐个插左边，顺序反过来） |
| 弹空后 `TYPE tasks` | `none` —— **列表空了键自动被删** |

**D. Set：无序、去重，能直接算交并差**

| 命令 | 实测 |
| :--- | :--- |
| `SADD u1 a b c a` | `3`（重复的 a 不算，返回实际新增数） |
| `SISMEMBER b / z` | `true / false`，`SCARD` → 3 |
| `SADD u2 b c d` 后 `SINTER` | `[b, c]` |
| `SUNION` | `[a, b, c, d]` |
| `SDIFF u1 u2` / 反过来 `SDIFF u2 u1` | `[a]` / `[d]` —— 差集有方向 |
| `SREM u1 a` | `1`，剩 `[b, c]` |

**E. ZSet：每个成员带一个分数，按分数升序排**

| 命令 | 实测 |
| :--- | :--- |
| `ZADD rank 100 alice 85 bob 92 carol` | `3` |
| `ZRANGE 0 -1 WITHSCORES` | `[bob=85, carol=92, alice=100]`（**升序**） |
| `ZREVRANGE 0 -1 WITHSCORES` | `[alice=100, carol=92, bob=85]` |
| `ZRANK alice` | `2`（名次从 0 起，**最低分排第 0**） |
| `ZRANGE 0 0` | `[bob]` —— 取的是最低分，不是第一名 |
| `ZADD rank 88 alice` | 返回 **`0`**：成员已在，不新增，只把分数 100 改成 88 |
| `ZINCRBY rank 10 bob` | `95.0`（85 → 95），顺序立刻变成 `[alice=88, carol=92, bob=95]` |
| `ZRANGEBYSCORE 90 100` | `[carol, bob]`（闭区间），`ZCOUNT 85 95` → 3 |
| `ZREM alice` | `1`，`ZCARD` → 3 |

#### 3. TTL（`day1/RedisTtl`）

**A. 三个读数先分清**：`TTL` 正数 = 剩余秒；`-1` = 键在但没设过期；`-2` = 键不存在。

| 步骤 | 实测 |
| :--- | :--- |
| `SET ttl:a v; TTL` | `-1` |
| `EXPIRE ttl:a 5; TTL` | `1`、`5` |
| `PERSIST ttl:a` / 再 `PERSIST` | `1`（干掉过期时间，TTL 回 `-1`）/ `0`（本来就没有） |
| `EXPIRE 不存在的键 5` / `TTL 不存在的键` | `0` / `-2` |

**B. 到期后真的取不到**：`PSETEX ttl:temp 400 v` 后立刻 `GET=v, EXISTS=true`；等 700ms → `GET=null, EXISTS=false, TTL=-2`。
不是「值变空」，是连键一起没了。

**C. 覆盖写会把过期时间清掉**：

- `SETEX ttl:session 10 v1` → TTL `10`；
- 再来一句普通 `SET ttl:session v2` → TTL **`-1`**（过期时间没了）；
- 想保住：`SET v4 KEEPTTL` → 这台 5.0.14 报 **`ERR syntax error`**（KEEPTTL 是 6.0 才有的参数）；
  5.x 的办法是写完再补一次 `EXPIRE 10` → TTL `10`。

**D. `SET lock token NX EX 10` 一条命令上锁**：第一次 `OK`，第二次 `null`，`TTL=10`；`DEL` 后再上锁又 `OK`。
「不存在才写」和「设过期」在一句里做完，中间没有空窗 —— 分布式锁的起点。

**E. TTL 是四舍五入到秒**：`PEXPIRE 1900`（剩 1.9 秒）后 `TTL` 读出来是 **2**，不是截断成 1；
`PEXPIRE 300` 后 `TTL` 读出来是 **0**，但**键还在**（`HLEN=2`）。要精确看用 `PTTL`（毫秒）。
所以 **`TTL == 0` 不能当「已过期」的判据**，判过期看 `EXISTS` / `GET` / `TTL == -2`。

**F. 过期是键级别的**：`HSET cart apple 3 pear 2`，`PEXPIRE 300` → 立刻 `HLEN=2, TTL=0`；等 500ms → `HLEN=0, EXISTS=false, TTL=-2`。
Hash 的字段没有单独的过期时间，整个键一起消失。

#### 4. 收口

- 五种类型各有一个「反直觉点」：String 存的是数字字符串（`INCR` 遇字母报错）；Hash 的字段顺序不保证；
  List 空了键就没了、`LPUSH 1 2 3` 得到 `[3,2,1]`；Set 差集有方向；ZSet 是**升序**、`ZADD` 返回 0 是改分不是失败。
- TTL 三档读数（正数 / -1 / -2）+ 三个坑：覆盖写清 TTL、秒级四舍五入（`TTL==0` 不代表过期）、过期按整个键算。
- 口径：以上全部是 **Redis 5.0.14（Windows 移植版）6380 实例实测**，命令行为不拿别的版本硬推；
  Redis 6 才有的 `KEEPTTL` 在这台机器上是报错原文，不是客户端问题。

---

## 四、踩坑与 Bug 复盘

| 现象 | 原因 | 排查过程 | 解决 | 底层原理 |
| :--- | :--- | :--- | :--- | :--- |
| `SET v4 KEEPTTL` 抛 `JedisDataException: ERR syntax error` | `KEEPTTL` 是 Redis 6.0 才加的选项，5.0.14 不认 | 先手写 `SetParams.setParams().keepttl()` 跑，报错原文带 `ERR syntax error`；再查 `INFO server` 版本 5.0.14 | 5.x 改成「先 SET 再 `EXPIRE`」，并把报错原文留在快照里当版本证据 | 客户端只负责拼命令，参数合不合法由服务端版本决定 |
| `PEXPIRE 300` 后 `TTL` 读出 0，`HLEN` 却还是 2 | `TTL` 对秒数四舍五入（`(ttl+500)/1000`），0.3 秒 → 0，但键还没到期 | 同一行里顺手打了 `HLEN` 和后面的 `EXISTS`，等 500ms 后才变 0 / false | 判过期只看 `EXISTS` / `GET` / `TTL == -2`，不拿 `TTL == 0` 当判据；要精度用 `PTTL` | 整秒数只是粗略展示值，不是毫秒余量的截断 |
| `PEXPIRE 1900` 后 `TTL` 是 2 而不是 1 | 同样因为四舍五入：1.9 秒进位成 2 | 与 300ms→0 的读数对照，凑齐「四舍五入」两端 | 记成「`TTL` 是四舍五入后的整秒，不是向下取整」 | 同上 |
| 弹空 List 后 `TYPE tasks` 变 `none` | 空 List / 空 Set / 空 Hash 会被自动删除 | 段末顺手打 `TYPE` 发现，收尾 `KEYS w12:*` 里没有 tasks | 写进结论；以后不要依赖「空容器还在」 | Redis 不存空容器，最后一个元素/字段被删时键一并回收 |
| `HGETALL` / `SMEMBERS` 不保证返回顺序 | 无序结构的遍历顺序不保证 | 快照要求两次 `diff` 一致 → 打印前统一 `showSorted` 排序 | 工具方法里排序后输出，注释写明原因 | Hash 底层编码随大小与版本变化，Set 也没有顺序语义 |

## 五、面试会怎么问

- Redis 五种数据类型各适合存什么？项目里哪一步你会选 Hash 而不是 String？
- `INCR` 为什么是原子的？为什么不等于「先把值 `GET` 出来 `+1` 再 `SET` 回去」？
- `SETNX` 和 `SET key value NX EX` 有什么区别？后者为什么更适合做锁？
- List 和 Set 都能放多个值，什么时候用 List、什么时候用 Set？ZSet 比 Set 多出来的「分数」解决了什么排序需求？
- `ZRANGE 0 -1` 和 `ZREVRANGE` 的顺序你确定吗？`ZADD` 更新已存在成员返回 0，是失败吗？
- `TTL` 返回 `-1` 和 `-2` 分别什么意思？`TTL` 返回 0 的时候键一定过期了吗？
- 对一个带过期时间的键再执行一次普通 `SET`，过期时间还在吗？5.x 和 6.x 的写法差在哪？
- 过期是「到点立刻删」还是「读到了才删 / 定期抽查删」？为什么 Redis 不逐个精确删？
- Hash 里能不能只给某个字段设置过期时间？（键级过期 vs 字段级）
- 用 `SET NX EX` 做分布式锁，锁过期了业务还没跑完会出什么问题？怎么续期、怎么防误删？
- `KEYS *` 在生产上为什么不能随便用？（今天实验只在本地 6380 上用，后续可以挪到 `SCAN`）

## 六、一句话总结

>

---

## 每日打卡（每天 60 分钟：复习 10 + 核心 35 + 输出 15）

| 日期 | 星期 | 学习内容 | 用时 | 产出物 | ✅ |
| :--- | :--- | :--- | ---: | :--- | :--: |
| 12-29 | 二 | W12 Day 1：Redis 五数据类型 + TTL（自起 6380 实例，Jedis 5.1.0，Maven 拉依赖） | 60 min | `w12-redis-basics/` 工程 + `day1/RedisTypes`、`day1/RedisTtl` + `day1-result.txt`（126 行） | ✅ |
|  | 三 |  |  |  |  |
|  | 四 |  |  |  |  |
|  | 五 |  |  |  |  |
|  | 六 |  |  |  |  |
|  | 日 |  |  |  |  |

---

## 参考要点（先自己答，再对照）

**Q1 · 五种数据类型各有什么特征？TTL 有哪些坑？**

**五种类型各记一个「反直觉点」**（全部 Redis 5.0.14 实测，`day1-result.txt`）：

| 类型 | 存什么 | 实测反直觉点 |
| :--- | :--- | :--- |
| String | 一段字节，数字也是字符串 | 对 `hello world` 做 `INCR` 报 `ERR value is not an integer or out of range`；`SETNX` 返回 1/0，`SET … NX` 返回 OK/null |
| Hash | 一个键下挂字段表 | `HGETALL` 字段顺序不保证；`HINCRBY` 对非整数字段报 `ERR hash value is not an integer` |
| List | 有序、可重复、两头进出 | `LPUSH 1 2 3` 得 `[3,2,1]`；弹空后 `TYPE` 变 `none`（键被自动删） |
| Set | 无序、去重、交并差 | `SADD a b c a` 返回 3；`SDIFF u1 u2` 是 `[a]`，反过来 `[d]` |
| ZSet | 成员 + 分数，按分数升序 | `ZRANGE 0 0` 是最低分不是第一名；`ZADD` 更新已存在成员返回 `0`（只改分）；`ZINCRBY` 后排名立刻变 |

**TTL 一句话**：`TTL` 三个值 `-1`（没设过期）/ `-2`（键不存在）/ 正数（剩余秒，**四舍五入**）。
三个坑：

1. **普通 `SET` 覆盖写会清掉过期时间**（实测 `SETEX 10` 后普通 `SET` → `TTL=-1`）；
   6.0+ 用 `KEEPTTL`，这台 5.0.14 报 `ERR syntax error`，只能写完补 `EXPIRE`。
2. **`TTL` 是整秒四舍五入**：1900ms → 2，300ms → 0 但键还在；判过期看 `EXISTS` / `GET` / `TTL == -2`，别用 `TTL == 0`。
3. **过期是键级别的**：`PEXPIRE` 给 Hash 设 300ms，字段跟着整个键一起消失（`HLEN` 2→0）；字段没有单独 TTL。

**上锁的最小写法**：`SET lock token NX EX 10` —— 第一次 `OK`、第二次 `null`，一把命令同时完成「不存在才写」+「设过期」；
后面要追问的「业务没跑完锁先过期」「删了别人的锁」留到分布式锁那一节展开。

**口径**：以上来自自己起的 6380 实例（Redis 5.0.14，Windows 移植版），6379 常驻实例只读 `INFO`、没写数据；
换 Redis 6/7 时 `KEEPTTL` 那一条结论会变，其余命令行为以对应版本实测为准。
