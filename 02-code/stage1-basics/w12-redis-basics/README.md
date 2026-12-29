# W12 · Redis 基础

> M3 最后一周（W09 索引 → W10 EXPLAIN → W11 事务与锁 → W12 Redis）。
> Day 1（12-29）：五种数据类型（String / Hash / List / Set / ZSet）+ TTL，全部在**真 Redis** 上跑，读数来自 `day1-result.txt`。
> 缓存 / 穿透 / 击穿 / 雪崩 留给后面的时间盒，笔记里那四格还没勾。

## 一、环境（12-29 实测）

| 项 | 结论 |
| :--- | :--- |
| 本机 Redis | `C:\Program Files\Redis`，`redis-server.exe` / `redis-cli.exe`，**v5.0.14**（Windows 移植版，官方 5.0 没有 Windows 版） |
| 6379 常驻实例 | 在听，但 `PING` 回 `NOAUTH`。密码写在 `redis.windows-service.conf` 的 `requirepass` 一行（只读看了一眼，**没改配置、没往这个实例写数据**），用它 `AUTH` 后 `INFO server` 能看到 `redis_version:5.0.14` |
| 实验用实例 | **自己另起的 6380**：无密码、不落盘（`--save "" --appendonly no`），数据目录在临时目录，不污染常驻实例 |
| 客户端 | 本机 `E:\apache-maven-3.9.9` 的 **Maven 3.9.9 能用**（默认跑在 JDK 25 上）→ 用它拉下 **Jedis 5.1.0** 及依赖到 `lib/`，不用再手工 curl |
| `lib/` 6 个 jar | `jedis-5.1.0` / `commons-pool2-2.12.0` / `json-20231013` / `gson-2.10.1` / `slf4j-api-1.7.36` / `slf4j-nop-1.7.36`（最后一个是止吵的，不然 slf4j 会往 stderr 打「找不到绑定」） |
| JDK | 17（`run.sh` 里固定了 PATH，不设会被 PATH 里更靠前的 JDK 编成别的 major 版本） |

### 起 6380 实例（每次开机后跑一次）

```bash
"/c/Program Files/Redis/redis-server.exe" --port 6380 --bind 127.0.0.1 \
  --dir "$(cygpath -w /tmp/redis6380)" --save "" --appendonly no \
  --maxmemory 64mb --maxmemory-policy noeviction
```

> 起完另开一个终端：`redis-cli -p 6380 ping` 回 `PONG` 就行。
> 代码默认连 `127.0.0.1:6380`，可用 `-Dredis.host=` / `-Dredis.port=` 覆盖。

## 二、怎么跑

```bash
cd 02-code/stage1-basics/w12-redis-basics
./run.sh RedisTypes      # 五种数据类型
./run.sh RedisTtl        # TTL 六段
./run.sh day1.RedisTtl   # 全名也可（run.bat 只认 day1 短名）
```

`run.sh` 每次会先重编（`find src/main/java -name "*.java" > sources.txt`）。生成快照请直接 `java`，
不要用 `./run.sh`（它会把 `[1/2] javac …` 两行打进文件）：

```bash
java -Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8 \
  -cp "out;lib/*" com.newt.java48.w12.day1.RedisTypes
```

## 三、目录

```text
w12-redis-basics/
├── README.md
├── run.sh / run.bat
├── sources.txt
├── day1-result.txt                 # 126 行，两次生成逐字一致
├── lib/                            # 6 个 jar（Jedis 5.1.0 + 依赖 + slf4j-nop）
└── src/main/java/com/newt/java48/w12/
    ├── support/R.java              # 连 6380 / 按 w12: 前缀清键 / 排版 / 抓报错原文
    └── day1/
        ├── RedisTypes.java         # A String / B Hash / C List / D Set / E ZSet
        └── RedisTtl.java           # A TTL 三档 / B 到期取不到 / C 覆盖写清 TTL / D NX EX / E 取整 / F 键级过期
```

## 四、Day 1 实测读数（http://127.0.0.1:6380，Redis 5.0.14，全部来自 `day1-result.txt`）

| 类型 | 关键命令 | 实测 | 反直觉 / 要记的点 |
| :--- | :--- | :--- | :--- |
| String | `SET/GET/APPEND/STRLEN` | `APPEND` 返回追加后长度 11；`INCR` 10→11→16 | 存进去是「数字字符串」；对非数字做 `INCR` 报 `ERR value is not an integer or out of range` |
| String | `SETNX` | 第一次 `1`、第二次 `0` | 0/1 不是布尔；和 `SET … NX`（返回 OK/null）是两套返回风格 |
| Hash | `HSET`（多字段）/ `HSETNX` / `HINCRBY` | `HSET` 3 个字段返回 3；`HINCRBY age` 30→31→20；对 name 做 `HINCRBY` 报 `ERR hash value is not an integer` | `HGETALL` 字段顺序不保证 → 打印前按字段名排序 |
| List | `RPUSH/LPUSH/LPOP/RPOP/LINDEX` | `RPUSH a b c` → `[a,b,c]`；再 `LPUSH d` → `[d,a,b,c]`；`LPUSH 1 2 3` → `[3,2,1]` | 两头都能进出；**列表清空后键自动被删**（`TYPE` 变成 `none`） |
| Set | `SADD/SINTER/SUNION/SDIFF` | `SADD a b c a` 返回 3；交集 `[b,c]`、并集 `[a,b,c,d]`、差集 `[a]`（反过来 `[d]`） | 去重是免费的；`SMEMBERS` 无顺序 → 排序后打印；`SDIFF` 有方向 |
| ZSet | `ZADD/ZRANGE WITHSCORES/ZRANK/ZINCRBY/ZRANGEBYSCORE` | `ZRANGE 0 -1 WITHSCORES` → `[bob=85, carol=92, alice=100]`；`ZRANK alice` = 2；`ZADD` 已存在成员返回 **0** 只改分；`ZINCRBY 10 bob` → 95.0，排名立刻变 | **升序**：`ZRANGE 0 0` 是最低分；`ZRANGEBYSCORE` 是闭区间 |
| TTL | `TTL` 三档 | 没设过期 `-1`；键不存在 `-2`；`PERSIST` 成功 `1`、再 `PERSIST` `0`；对不存在的键 `EXPIRE` 返回 `0` | 三个数要分清 |
| TTL | 过期 | `PSETEX 400` → 立刻 `GET=v`、`EXISTS=true`；等 700ms → `GET=null`、`EXISTS=false`、`TTL=-2` | 到期后连键一起没了 |
| TTL | 覆盖写 | `SETEX 10 v1` 后 `TTL=10`；再 `SET v2`（不带 EX）→ `TTL=-1` | **普通 `SET` 会把过期时间清掉**；`KEEPTTL` 在这台 5.0.14 上报 `ERR syntax error`（Redis 6.0 才有），5.x 只能写后再 `EXPIRE` |
| TTL | 上锁 | `SET lock token NX EX 10` → `OK`；第二次 `null`；`TTL=10`；`DEL` 后再上锁 `OK` | 「一条命令做两件事」：不存在才写 + 顺带设过期 |
| TTL | 取整 | `PEXPIRE 1900` 后 `TTL` = **2**；`PEXPIRE 300` 后 `TTL` = **0**（键还在） | `TTL` 是四舍五入到秒的整数，不是截断；`TTL=0` 不等于已过期，要精确用 `PTTL` |
| TTL | 键级 | `HSET cart` 两个字段后 `PEXPIRE 300`，等 500ms → `HLEN=0`、`EXISTS=false` | 过期是**键**的属性，Hash 的字段没有单独的 TTL |

## 五、踩坑

1. **`KEEPTTL` 写下去先炸**：Jedis 5.1.0 的 `SetParams.keepttl()` 会照发 `SET k v KEEPTTL`，但 5.0.14 不认这个参数 →
   `JedisDataException: ERR syntax error`。不是客户端错，是**版本差异**（6.0 才加）。5.x 的替代：写完后补一次 `EXPIRE`。
2. **`TTL` 不是「剩余秒数直接取整」**：1900ms 读出来是 2、300ms 读出来是 0 而键还在 —— 对秒数做了四舍五入，
   判断「是否已过期」看 `EXISTS` / `GET` / `TTL == -2`，别拿 `TTL == 0` 当判据。
3. **空 List / 空 Set 会自动删键**：`RedisTypes` C 段把 tasks 弹空后 `TYPE` 是 `none`、收尾 `KEYS w12:*` 里也没有它。
   分布式锁之类「用完即删」的场景不要依赖「空容器还在」。
4. **`ZADD` 返回 0 不是失败**：成员已存在时只是更新分数，返回值是「新增了几个成员」。
5. **`HGETALL` / `SMEMBERS` 的打印顺序不稳定**：不是 Redis 乱，是不能当有序结构依赖；快照里统一 `sort` 后再打印，才能连跑两次 `diff` 处处一致。
6. **题目里说 Redis 5.0.14 是 Windows 移植版**：`INFO server` 的 `os:Windows`，和官方 Linux 5.0.14 同版本号但打包不同；命令行为按这台实例的实测为准。

## 六、待办（后面时间盒）

- [ ] 缓存读写模式（旁路缓存 / 读写穿透 / 写回）与失效策略 —— 对应笔记「缓存」「缓存穿透」「缓存击穿」「缓存雪崩」四格
- [ ] 给 `RedisTtl` 的 `NX EX` 补一段「锁过期但业务没跑完」「误删别人的锁」的最小复现（分布式锁伏笔）
- [ ] 6379 常驻实例只做过只读 `AUTH + INFO`，没写数据；以后如果要共用它，先问清能不能写
- [ ] 6380 是手工起的临时实例（`--save ""` 不落盘），重启电脑后要重新按上面命令拉起；想省事可改成 Windows 服务（未做）
