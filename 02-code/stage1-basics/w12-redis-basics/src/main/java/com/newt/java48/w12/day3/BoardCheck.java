package com.newt.java48.w12.day3;

import com.newt.java48.w12.support.R;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.exceptions.JedisDataException;
import redis.clients.jedis.params.SetParams;
import redis.clients.jedis.resps.Tuple;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * W12 Day 3 · 封板自检：把 Day 1 / Day 2 的结论写成 19 条断言。
 *
 * <p>做法照 W05~W11：先写期望值，再让程序指出哪一条不成立。任一条不成立就 {@code exit=1}；
 * 换 Redis 版本或 Jedis 版本时回归是自动的。
 *
 * <p>四段：
 * <ol>
 *   <li><b>S1 五数据类型（5 条）</b> —— 每个类型钉一个反直觉点（String 数字字符串、Hash 字段表、
 *       List 弹空键就删、Set 差集有方向、ZSet 升序且重复 ZADD 返回 0）；</li>
 *   <li><b>S2 TTL（5 条）</b> —— 三档读数 / 覆盖写清 TTL（5.0.14 没有 KEEPTTL）/ 秒级四舍五入 /
 *       键级过期 / {@code SET NX EX} 上锁；</li>
 *   <li><b>S3 旁路缓存与两种删除顺序（5 条）</b> —— 读 10 次回源 1 次 / 先更库再删缓存 /
 *       先删缓存再更库的脏窗口 / 在途读窗口（单删 DEL=0）/ 延迟双删（第二刀 DEL=1）；</li>
 *   <li><b>S4 穿透·击穿·雪崩（4 条）</b> —— 100→1（缓存空串）/ 8→1（SET NX EX 互斥重建）/
 *       50→10（固定种子 TTL 抖动）。</li>
 * </ol>
 *
 * <p><b>断言里不写会抖的值</b>：不钉毫秒耗时、不钉线程名、不钉 HGETALL/SMEMBERS 的遍历顺序，
 * TTL 只钉「在 1~N 之间」或档位（-1 / -2 / 2 / 0），抖动分布用固定种子 {@code 20261230L}。
 * <b>口径</b>：DB 是内存 Map（只数 dbReads / dbWrites），缓存是真 Redis 5.0.14（6380 实例）。
 */
public class BoardCheck {

    private static final int TTL = 30;

    private static final List<String> RESULTS = new ArrayList<>();
    private static int failed;

    public static void main(String[] args) throws Exception {
        System.out.println("W12 封板自检 · 真 Redis 6380（5.0.14）/ Jedis 5.1.0 / JDK " + System.getProperty("java.version"));
        System.out.println("19 条断言：五数据类型 5 / TTL 5 / 旁路缓存与两种删除顺序 5 / 穿透·击穿·雪崩 4");
        System.out.println("口径：DB 是内存 Map（只数 dbReads / dbWrites），缓存是真 Redis；只钉次数、值、TTL 档位，不钉毫秒");
        System.out.println();

        try (JedisPool pool = R.pool()) {
            s1Types(pool);
            s2Ttl(pool);
            s3Cache(pool);
            s4Break(pool);
        }
        board();

        if (failed > 0) {
            System.out.println();
            System.out.println("封板失败：" + failed + " 条断言不成立 —— 先别把状态改成 🟩。");
            System.exit(1);
        }
    }

    // ================================================================== S1 五数据类型（Day 1）

    static void s1Types(JedisPool pool) {
        head("S1 五数据类型 · String / Hash / List / Set / ZSet 各钉一个反直觉点");
        try (Jedis j = pool.getResource()) {
            R.clean(j);

            // S1-1 String
            String g = R.k("bc:str:greeting");
            String appendLen = j.set(g, "hello") + " / " + j.append(g, " world");
            long len = j.strlen(g);
            String type = j.type(g);
            String incrErr = errOf(() -> j.incr(g));
            String c = R.k("bc:str:counter");
            j.set(c, "10");
            long inc1 = j.incr(c);
            long inc2 = j.incrBy(c, 5);
            String lock = R.k("bc:str:lock");
            long nx1 = j.setnx(lock, "1");
            long nx2 = j.setnx(lock, "1");
            check("S1-1 String 存的是数字字符串：APPEND 后长度 11、STRLEN 11、TYPE=string；对 hello world 做 INCR 报 not an integer；counter 10→11→16；SETNX 两次 1/0",
                    "OK / 11".equals(appendLen) && len == 11 && "string".equals(type) && incrErr.contains("not an integer")
                            && inc1 == 11 && inc2 == 16 && nx1 == 1 && nx2 == 0,
                    "append=" + appendLen + " strlen=" + len + " type=" + type + " incrErr=" + incrErr
                            + " incr=" + inc1 + "/" + inc2 + " setnx=" + nx1 + "/" + nx2);

            // S1-2 Hash
            String h = R.k("bc:hash:user:1");
            Map<String, String> init = new LinkedHashMap<>();
            init.put("name", "alice");
            init.put("age", "30");
            init.put("city", "shanghai");
            long added = j.hset(h, init);
            j.hset(h, "email", "a@b.com");
            long age = j.hincrBy(h, "age", 1);
            String hErr = errOf(() -> j.hincrBy(h, "name", 1));
            long hdel = j.hdel(h, "email");
            long hlen = j.hlen(h);
            check("S1-2 Hash 是字段表：HSET 3 个字段返回 3；HINCRBY age 30→31，对 name 做 HINCRBY 报 not an integer；HDEL email → 1，剩 3 个字段",
                    added == 3 && age == 31 && hErr.contains("not an integer") && hdel == 1 && hlen == 3,
                    "added=" + added + " age=" + age + " hErr=" + hErr + " hdel=" + hdel + " hlen=" + hlen);

            // S1-3 List
            String l = R.k("bc:list:tasks");
            long rl = j.rpush(l, "a", "b", "c");
            long afterPush = j.lpush(l, "d");
            String order = R.show(j.lrange(l, 0, -1));
            String lp = R.k("bc:list:lp");
            j.lpush(lp, "1", "2", "3");
            List<String> lpOrder = j.lrange(lp, 0, -1);
            // 弹空 tasks：空列表键自动被删
            while (j.lpop(l) != null) {
                // 一直弹到空
            }
            String typeEmpty = j.type(l);
            check("S1-3 List 两头进出：RPUSH a b c → LPUSH d 后长度 4、顺序 [d, a, b, c]；LPUSH 1 2 3 得 [3, 2, 1]；弹空后 TYPE=none（键自动删）",
                    rl == 3 && afterPush == 4 && "[d, a, b, c]".equals(order)
                            && lpOrder.equals(Arrays.asList("3", "2", "1")) && "none".equals(typeEmpty),
                    "rpush=" + rl + " lpush=" + afterPush + " order=" + order + " lp=" + lpOrder + " typeEmpty=" + typeEmpty);

            // S1-4 Set
            String s1 = R.k("bc:set:u1");
            String s2 = R.k("bc:set:u2");
            long sadd = j.sadd(s1, "a", "b", "c", "a");
            boolean isB = j.sismember(s1, "b");
            boolean isZ = j.sismember(s1, "z");
            j.sadd(s2, "b", "c", "d");
            String inter = R.showSorted(j.sinter(s1, s2));
            String diff12 = R.showSorted(j.sdiff(s1, s2));
            String diff21 = R.showSorted(j.sdiff(s2, s1));
            check("S1-4 Set 去重 + 差集有方向：SADD a b c a 返回 3、b 在 z 不在；SINTER [b, c]；SDIFF u1 u2 = [a]，反过来 = [d]",
                    sadd == 3 && isB && !isZ && "[b, c]".equals(inter) && "[a]".equals(diff12) && "[d]".equals(diff21),
                    "sadd=" + sadd + " inter=" + inter + " diff12=" + diff12 + " diff21=" + diff21);

            // S1-5 ZSet
            String z = R.k("bc:zset:rank");
            Map<String, Double> scores = new LinkedHashMap<>();
            scores.put("alice", 100.0);
            scores.put("bob", 85.0);
            scores.put("carol", 92.0);
            long zadded = j.zadd(z, scores);
            String asc = fmtScores(j.zrangeWithScores(z, 0, -1));
            long rankAlice = j.zrank(z, "alice");
            String first = R.show(j.zrange(z, 0, 0));
            long zUpd = j.zadd(z, 88.0, "alice");
            double aliceScore = j.zscore(z, "alice");
            double bobScore = j.zincrby(z, 10.0, "bob");
            check("S1-5 ZSet 按分数升序：ZRANGE 0 -1 得 bob=85,carol=92,alice=100；ZRANK alice=2；ZRANGE 0 0 是最低分 [bob]；重复 ZADD 返回 0（只改分 100→88）；ZINCRBY bob 10 → 95",
                    zadded == 3 && "bob=85,carol=92,alice=100".equals(asc) && rankAlice == 2 && "[bob]".equals(first)
                            && zUpd == 0 && aliceScore == 88.0 && bobScore == 95.0,
                    "zadd=" + zadded + " asc=" + asc + " rank=" + rankAlice + " first=" + first
                            + " zaddUpd=" + zUpd + " alice=" + aliceScore + " bob=" + bobScore);
        }
    }

    // ================================================================== S2 TTL（Day 1）

    static void s2Ttl(JedisPool pool) throws Exception {
        head("S2 TTL · 三档读数 / 覆盖写清 TTL / 秒级四舍五入 / 键级过期 / NX EX 上锁");
        try (Jedis j = pool.getResource()) {
            R.clean(j);

            // S2-1 三档读数
            String a = R.k("bc:ttl:a");
            j.set(a, "v");
            long t0 = j.ttl(a);
            long exp = j.expire(a, 5);
            long t1 = j.ttl(a);
            long pers = j.persist(a);
            long t2 = j.ttl(a);
            long pers2 = j.persist(a);
            long expNone = j.expire(R.k("bc:ttl:none"), 5);
            long tNone = j.ttl(R.k("bc:ttl:none"));
            check("S2-1 TTL 三档：没设过期 -1；EXPIRE 5 返回 1、TTL 落在 1~5；PERSIST 一次 → 1、TTL 回 -1，再 PERSIST → 0；不存在的键 EXPIRE 0、TTL -2",
                    t0 == -1 && exp == 1 && t1 >= 1 && t1 <= 5 && pers == 1 && t2 == -1 && pers2 == 0
                            && expNone == 0 && tNone == -2,
                    "ttl=" + t0 + " expire=" + exp + "->" + t1 + " persist=" + pers + "/" + pers2 + "->" + t2
                            + " none=" + expNone + "/" + tNone);

            // S2-2 覆盖写清 TTL（KEEPTTL 是 6.0 才有）
            String s = R.k("bc:ttl:session");
            j.setex(s, 10, "v1");
            long st1 = j.ttl(s);
            j.set(s, "v2");
            long st2 = j.ttl(s);
            String keep = errOf(() -> j.set(s, "v4", SetParams.setParams().keepttl()));
            long st3 = j.ttl(s);
            check("S2-2 覆盖写清 TTL：SETEX 10 后 TTL 1~10；普通 SET v2 → TTL=-1（过期时间被清掉）；KEEPTTL 在这台 5.0.14 上报 syntax error、TTL 仍 -1",
                    st1 >= 1 && st1 <= 10 && st2 == -1 && keep.contains("syntax error") && st3 == -1,
                    "setex=" + st1 + " set=" + st2 + " keepttl=" + keep + " ttlAfter=" + st3);

            // S2-3 秒级四舍五入
            String e = R.k("bc:ttl:round");
            j.set(e, "v");
            j.pexpire(e, 1900);
            long r1 = j.ttl(e);
            j.pexpire(e, 300);
            long r2 = j.ttl(e);
            boolean still = j.exists(e);
            check("S2-3 TTL 四舍五入到秒：PEXPIRE 1900 → TTL=2（不是截断成 1）；PEXPIRE 300 → TTL=0 但键还在（TTL==0 不是过期判据）",
                    r1 == 2 && r2 == 0 && still,
                    "1900ms->" + r1 + " 300ms->" + r2 + " exists=" + still);

            // S2-4 键级过期
            String f = R.k("bc:ttl:cart");
            j.hset(f, "apple", "3");
            j.hset(f, "pear", "2");
            j.pexpire(f, 300);
            Thread.sleep(450);
            long flen = j.hlen(f);
            boolean fexists = j.exists(f);
            long fttl = j.ttl(f);
            check("S2-4 过期是键级的：HSET 2 个字段后 PEXPIRE 300，等 450ms → HLEN=0、EXISTS=false、TTL=-2（字段跟着键一起没了）",
                    flen == 0 && !fexists && fttl == -2,
                    "hlen=" + flen + " exists=" + fexists + " ttl=" + fttl);

            // S2-5 NX EX 上锁
            String lk = R.k("bc:ttl:lock");
            String first = j.set(lk, "token", SetParams.setParams().nx().ex(10));
            String second = j.set(lk, "token2", SetParams.setParams().nx().ex(10));
            String holder = j.get(lk);
            long lt = j.ttl(lk);
            long del = j.del(lk);
            String third = j.set(lk, "token3", SetParams.setParams().nx().ex(10));
            check("S2-5 SET NX EX 上锁：第一次 OK、第二次 null（值仍是 token 没被覆盖）、TTL 1~10；DEL → 1 后再上锁又 OK",
                    "OK".equals(first) && second == null && "token".equals(holder)
                            && lt >= 1 && lt <= 10 && del == 1 && "OK".equals(third),
                    "first=" + first + " second=" + second + " holder=" + holder + " ttl=" + lt
                            + " del=" + del + " third=" + third);
        }
    }

    // ================================================================== S3 旁路缓存（Day 2）

    static void s3Cache(JedisPool pool) throws Exception {
        head("S3 旁路缓存 · 读 10 次回源 1 次 / 先更库再删缓存 / 两种删除顺序都留窗口");

        // S3-1 读 / S3-2 写
        try (Jedis j = pool.getResource()) {
            R.clean(j);
            FakeDb db = new FakeDb();
            db.rows.put("1", "100");
            String key = R.k("bc:cache:p1");
            j.del(key);
            String last = null;
            for (int i = 0; i < 10; i++) {
                last = readThrough(j, db, key, "1", TTL);
            }
            String cached = j.get(key);
            long cttl = j.ttl(key);
            check("S3-1 旁路缓存读：先查缓存、未命中回源并 SETEX 30 回填 —— 10 次读 dbReads=1，拿到 100，缓存 100、TTL 在 1~30",
                    db.reads.get() == 1 && "100".equals(last) && "100".equals(cached) && cttl >= 1 && cttl <= 30,
                    "dbReads=" + db.reads.get() + " val=" + last + " cache=" + cached + " ttl=" + cttl);

            readThrough(j, db, key, "1", TTL);            // 预热：命中缓存，dbReads 仍 1
            db.put("1", "120");
            long d = j.del(key);
            String afterDel = j.get(key);
            String got = readThrough(j, db, key, "1", TTL);
            check("S3-2 写的推荐顺序：先更库（dbWrites=1）再 DEL（1）→ 缓存此刻 null → 下一次读未命中回源拿到 120 回填（dbReads=2），缓存=DB=120",
                    db.writes.get() == 1 && d == 1 && afterDel == null && "120".equals(got)
                            && "120".equals(j.get(key)) && "120".equals(db.rows.get("1")) && db.reads.get() == 2,
                    "writes=" + db.writes.get() + " del=" + d + " afterDel=" + afterDel + " read=" + got
                            + " cache=" + j.get(key) + " db=" + db.rows.get("1") + " dbReads=" + db.reads.get());
        }

        cacheDelFirst(pool);
        cacheInFlight(pool);
    }

    /** S3-3 反例：先删缓存再更库。两个闸门把五步交错钉死。 */
    private static void cacheDelFirst(JedisPool pool) throws Exception {
        FakeDb db = new FakeDb();
        db.rows.put("2", "100");
        String key = R.k("bc:cache:p2");
        try (Jedis j = pool.getResource()) {
            j.setex(key, TTL, "100");
        }
        CountDownLatch cacheDeleted = new CountDownLatch(1);
        CountDownLatch readerLoadedOld = new CountDownLatch(1);
        CountDownLatch dbUpdated = new CountDownLatch(1);
        AtomicReference<String> hit = new AtomicReference<>();
        AtomicReference<String> oldVal = new AtomicReference<>();
        AtomicReference<String> backfill = new AtomicReference<>();

        Thread reader = new Thread(() -> {
            try (Jedis r = pool.getResource()) {
                cacheDeleted.await();                 // ① 写线程删完缓存
                hit.set(r.get(key));                  // ② 读线程未命中
                String old = db.get("2");             // ③ 读到旧值 100（还没改库）
                oldVal.set(old);
                readerLoadedOld.countDown();
                dbUpdated.await();                    // ④ 等写线程把库改完
                backfill.set(r.setex(key, TTL, old)); // ⑤ 把旧值 100 回填
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }, "bc-reader-del-first");
        reader.start();

        try (Jedis j = pool.getResource()) {
            long del = j.del(key);
            cacheDeleted.countDown();
            readerLoadedOld.await(2, TimeUnit.SECONDS);
            db.put("2", "120");
            dbUpdated.countDown();
            reader.join(2000);
            String cached = j.get(key);
            check("S3-3 反例「先删缓存再更库」：DEL=1 → 读线程未命中读到旧值 100 → 更新 120 → 读线程回填 100 → 缓存 100 ≠ DB 120（dbReads=1）",
                    del == 1 && hit.get() == null && "100".equals(oldVal.get()) && "OK".equals(backfill.get())
                            && "100".equals(cached) && "120".equals(db.rows.get("2")) && db.reads.get() == 1,
                    "del=" + del + " readerHit=" + hit.get() + " old=" + oldVal.get() + " backfill=" + backfill.get()
                            + " cache=" + cached + " db=" + db.rows.get("2") + " dbReads=" + db.reads.get());
        }
    }

    /** S3-4 / S3-5：先更库再删缓存的在途读窗口（单删 DEL=0），补第二刀才干净。 */
    private static void cacheInFlight(JedisPool pool) throws Exception {
        FakeDb db = new FakeDb();
        db.rows.put("3", "100");
        String key = R.k("bc:cache:p3");
        try (Jedis j = pool.getResource()) {
            j.del(key);
        }
        CountDownLatch readOld = new CountDownLatch(1);
        CountDownLatch writerDone = new CountDownLatch(1);
        CountDownLatch backfilled = new CountDownLatch(1);
        AtomicReference<String> hit = new AtomicReference<>();
        AtomicReference<String> oldVal = new AtomicReference<>();

        Thread reader = new Thread(() -> {
            try (Jedis r = pool.getResource()) {
                hit.set(r.get(key));                  // 未命中
                String old = db.get("3");             // 旧值 100
                oldVal.set(old);
                readOld.countDown();                  // 告诉写线程：我已经读过库了
                writerDone.await();                   // 等写线程更库 + 删缓存
                r.setex(key, TTL, old);               // 在途读回填旧值
                backfilled.countDown();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }, "bc-reader-in-flight");
        reader.start();

        try (Jedis j = pool.getResource()) {
            readOld.await(2, TimeUnit.SECONDS);
            db.put("3", "120");
            long d1 = j.del(key);                     // 第一刀：缓存本来是空的 → 砍空
            writerDone.countDown();
            backfilled.await(2, TimeUnit.SECONDS);
            String afterD1 = j.get(key);
            check("S3-4 先更库再删缓存也有在途读窗口：读线程先读到旧值 100 停住 → 更新 120 → 第一刀 DEL=0（缓存本来是空的）→ 读线程回填 100 → 缓存 100 vs DB 120",
                    hit.get() == null && "100".equals(oldVal.get()) && d1 == 0
                            && "100".equals(afterD1) && "120".equals(db.rows.get("3")),
                    "readerHit=" + hit.get() + " old=" + oldVal.get() + " del1=" + d1
                            + " cache=" + afterD1 + " db=" + db.rows.get("3"));

            long d2 = j.del(key);                     // 第二刀：延迟双删
            String got = readThrough(j, db, key, "3", TTL);
            check("S3-5 延迟双删补第二刀才干净：再 DEL=1 → 下一次读未命中回源拿到 120 回填（dbReads=2），缓存=DB=120",
                    d2 == 1 && "120".equals(got) && "120".equals(j.get(key)) && db.reads.get() == 2,
                    "del2=" + d2 + " read=" + got + " cache=" + j.get(key) + " dbReads=" + db.reads.get());
            reader.join(2000);
        }
    }

    // ================================================================== S4 穿透·击穿·雪崩（Day 2）

    static void s4Break(JedisPool pool) throws Exception {
        head("S4 缓存三兄弟 · 穿透 100→1 / 击穿 8→1 / 雪崩 50→10");

        // S4-1 / S4-2 穿透
        try (Jedis j = pool.getResource()) {
            R.clean(j);
            FakeDb db = new FakeDb();
            for (int i = 1; i <= 5; i++) {
                db.rows.put(String.valueOf(i), "p" + i);
            }
            String miss = R.k("bc:cache:p999");
            j.del(miss);
            for (int i = 0; i < 100; i++) {
                readThrough(j, db, miss, "999", TTL);       // 查不到也不缓存
            }
            long noGuard = db.reads.get();

            j.del(miss);
            db.reads.set(0);
            int hits = 0;
            for (int i = 0; i < 100; i++) {
                String v = j.get(miss);
                if (v != null) {
                    hits++;
                    continue;
                }
                v = db.get("999");
                j.setex(miss, TTL, v == null ? "" : v);      // 查不到就缓存空串
            }
            String blank = j.get(miss);
            boolean exists = j.exists(miss);
            check("S4-1 穿透（不防护）：id=999 不在 DB 也不缓存 —— 100 次请求每次都回源，dbReads=100",
                    noGuard == 100, "dbReads=" + noGuard);
            check("S4-2 穿透（缓存空值）：查不到也 SETEX 30 \"\"（空串）→ 100 次里命中 99 次、dbReads=1，GET 拿到空串且键存在（和 null 分得清）",
                    db.reads.get() == 1 && hits == 99 && "".equals(blank) && exists,
                    "dbReads=" + db.reads.get() + " hits=" + hits + " get=\"" + blank + "\" exists=" + exists);
        }

        // S4-3 击穿：8 个线程，主线程不占连接（池子借满会互相等）
        final int n = 8;
        String hotKey = R.k("bc:cache:hot:1");
        String lockKey = hotKey + ":lock";
        FakeDb hotDb = new FakeDb();
        hotDb.rows.put("1", "hot-v1");
        try (Jedis j = pool.getResource()) {
            j.setex(hotKey, TTL, "hot-v1");
            j.del(hotKey);                                     // 模拟热点 key 刚好过期
            j.del(lockKey);
        }
        ExecutorService es = Executors.newFixedThreadPool(n);
        try {
            // 不设防
            hotDb.reads.set(0);
            CountDownLatch allMissed = new CountDownLatch(n);
            CountDownLatch goLoad = new CountDownLatch(1);
            CountDownLatch done1 = new CountDownLatch(n);
            String[] got1 = new String[n];
            for (int i = 0; i < n; i++) {
                final int idx = i;
                es.submit(() -> {
                    try (Jedis c = pool.getResource()) {
                        String v = c.get(hotKey);
                        if (v == null) {
                            allMissed.countDown();
                            goLoad.await(5, TimeUnit.SECONDS);     // 等 8 个都确认未命中，再一起回源
                            v = hotDb.getSlow("1", 100);           // 回源 100ms，把重建窗口拉长
                            c.setex(hotKey, TTL, v);
                        }
                        got1[idx] = v;
                    } catch (Exception e) {
                        got1[idx] = "ERR " + e;
                    } finally {
                        done1.countDown();
                    }
                });
            }
            allMissed.await(5, TimeUnit.SECONDS);
            goLoad.countDown();
            done1.await(10, TimeUnit.SECONDS);
            long b1Reads = hotDb.reads.get();
            boolean b1Same = allEquals(got1, "hot-v1");

            // 互斥重建
            try (Jedis j = pool.getResource()) {
                j.del(hotKey);
                j.del(lockKey);
            }
            hotDb.reads.set(0);
            AtomicInteger fromDb = new AtomicInteger();
            CountDownLatch start = new CountDownLatch(1);
            CountDownLatch done2 = new CountDownLatch(n);
            String[] got2 = new String[n];
            for (int i = 0; i < n; i++) {
                final int idx = i;
                es.submit(() -> {
                    try {
                        start.await();
                        String[] res = readWithMutex(pool, hotDb, hotKey, lockKey, "1", "bc-" + idx);
                        got2[idx] = res[0];
                        if ("1".equals(res[1])) {
                            fromDb.incrementAndGet();
                        }
                    } catch (Exception e) {
                        got2[idx] = "ERR " + e;
                    } finally {
                        done2.countDown();
                    }
                });
            }
            start.countDown();
            done2.await(10, TimeUnit.SECONDS);
            long b2Reads = hotDb.reads.get();
            int b2FromDb = fromDb.get();
            boolean b2Same = allEquals(got2, "hot-v1");
            check("S4-3 击穿：热点 key 失效瞬间 8 线程同时未命中 —— 不设防 dbReads=8；互斥重建（SET NX EX + 锁内双重检查 + 轮询）dbReads=1、回源线程 1 个、两组 8 个线程值都一致",
                    b1Reads == 8 && b1Same && b2Reads == 1 && b2FromDb == 1 && b2Same,
                    "不设防=" + b1Reads + "/" + b1Same + " 互斥=" + b2Reads + "/" + b2FromDb + "/" + b2Same);
        } finally {
            es.shutdownNow();
        }

        // S4-4 雪崩
        try (Jedis j = pool.getResource()) {
            R.clean(j);
            final int k = 50;
            FakeDb db = new FakeDb();
            for (int i = 0; i < k; i++) {
                db.rows.put("i" + i, "v" + i);
            }
            String[] keys = new String[k];
            for (int i = 0; i < k; i++) {
                keys[i] = R.k("bc:cache:item:" + i);
            }

            int[] ttl1 = new int[k];
            for (int i = 0; i < k; i++) {
                j.setex(keys[i], 30, "v" + i);
                ttl1[i] = (int) j.ttl(keys[i]);               // 设完立刻读，避开秒级四舍五入拖后腿
            }
            Map<Integer, Integer> dist1 = new TreeMap<>();
            for (int t : ttl1) {
                dist1.merge(t, 1, Integer::sum);
            }
            j.del(keys);                                      // 一次删 50 个：模拟同一秒全部到期
            for (int i = 0; i < k; i++) {
                readThrough(j, db, keys[i], "i" + i, TTL);
            }
            int avalanche = db.reads.get();

            Random rnd = new Random(20261230L);               // 固定种子，快照才能重跑
            int[] ttl2 = new int[k];
            for (int i = 0; i < k; i++) {
                j.setex(keys[i], 30 + rnd.nextInt(10), "v" + i);
                ttl2[i] = (int) j.ttl(keys[i]);
            }
            Map<Integer, Integer> dist2 = new TreeMap<>();
            for (int t : ttl2) {
                dist2.merge(t, 1, Integer::sum);
            }
            int maxBucket = 0;
            int maxTtl = -1;
            for (Map.Entry<Integer, Integer> e : dist2.entrySet()) {
                if (e.getValue() > maxBucket) {
                    maxBucket = e.getValue();
                    maxTtl = e.getKey();
                }
            }
            for (int i = 0; i < k; i++) {
                if (ttl2[i] == maxTtl) {
                    j.del(keys[i]);                           // 只删最挤那一档，模拟那一秒到期
                }
            }
            db.reads.set(0);
            for (int i = 0; i < k; i++) {
                readThrough(j, db, keys[i], "i" + i, TTL);
            }
            int jitter = db.reads.get();
            check("S4-4 雪崩：50 个 key 全 SETEX 30 → TTL 分布 {30=50}、到期瞬间回源 50 次；TTL 加固定种子抖动 → 摊到 10 档、最挤 34 秒 10 个、该秒回源 10 次",
                    dist1.size() == 1 && dist1.getOrDefault(30, 0) == 50 && avalanche == 50
                            && dist2.size() == 10 && maxTtl == 34 && maxBucket == 10 && jitter == 10,
                    "固定=" + dist1 + "/" + avalanche + " 抖动=" + dist2 + " max=" + maxTtl + "s×" + maxBucket
                            + " 回源=" + jitter);
        }
    }

    // ================================================================== 工具

    /** 旁路缓存的读：先 GET 缓存；命中直接返回；未命中查 DB，非空才回填。 */
    private static String readThrough(Jedis j, FakeDb db, String key, String id, int ttlSec) {
        String v = j.get(key);
        if (v != null) {
            return v;
        }
        String fromDb = db.get(id);
        if (fromDb != null) {
            j.setex(key, ttlSec, fromDb);
        }
        return fromDb;
    }

    /** 互斥重建：未命中时 SET NX EX 抢锁，抢到的回源并回填，没抢到的每 20ms 轮询缓存。返回 [值, 是否回源("1"/"0")]。 */
    private static String[] readWithMutex(JedisPool pool, FakeDb db, String key, String lockKey, String id, String token)
            throws Exception {
        try (Jedis c = pool.getResource()) {
            for (int attempt = 0; attempt < 200; attempt++) {
                String v = c.get(key);
                if (v != null) {
                    return new String[]{v, "0"};
                }
                String ok = c.set(lockKey, token, SetParams.setParams().nx().ex(5));
                if ("OK".equals(ok)) {
                    try {
                        v = c.get(key);                       // 双重检查
                        if (v == null) {
                            v = db.getSlow(id, 100);
                            c.setex(key, TTL, v);
                            return new String[]{v, "1"};
                        }
                        return new String[]{v, "0"};
                    } finally {
                        c.del(lockKey);
                    }
                }
                Thread.sleep(20);
            }
            throw new IllegalStateException("等锁超时");
        }
    }

    private static String fmtScores(List<Tuple> list) {
        StringBuilder sb = new StringBuilder();
        for (Tuple t : list) {
            if (sb.length() > 0) {
                sb.append(",");
            }
            double s = t.getScore();
            sb.append(t.getElement()).append("=").append(s == Math.rint(s) ? String.valueOf((long) s) : String.valueOf(s));
        }
        return sb.toString();
    }

    private static String errOf(Runnable r) {
        try {
            r.run();
            return "(没有报错)";
        } catch (JedisDataException e) {
            return e.getMessage();
        }
    }

    private static boolean allEquals(String[] arr, String expect) {
        for (String s : arr) {
            if (!expect.equals(s)) {
                return false;
            }
        }
        return true;
    }

    static void head(String s) {
        System.out.println("=== " + s + " ===");
    }

    static void check(String name, boolean ok, String detail) {
        RESULTS.add((ok ? "[PASS] " : "[FAIL] ") + name
                + (detail == null || detail.isEmpty() ? "" : "   (" + detail + ")"));
        if (!ok) {
            failed++;
        }
        System.out.println("    " + (ok ? "✓ " : "✗ ") + name
                + (detail == null || detail.isEmpty() ? "" : "   " + detail));
    }

    static void board() {
        System.out.println();
        System.out.println("──────── 封板清单 ────────");
        for (String line : RESULTS) {
            System.out.println("  " + line.replace("[PASS] ", "通过  ").replace("[FAIL] ", "不成立  "));
        }
        System.out.println();
        System.out.println("  " + (RESULTS.size() - failed) + " / " + RESULTS.size() + " 条通过");
        System.out.println();
        System.out.println("  四段读下来其实只有三句话：");
        System.out.println("  1) 数据类型层：String 存的是数字字符串；Hash / Set 没有顺序；List 弹空了键就自动删；ZSet 按分数升序、重复 ZADD 返回 0 只是改分。");
        System.out.println("     TTL 三档 -1 / -2 / 正数；普通 SET 覆盖写会清掉过期时间（5.0.14 没有 KEEPTTL）；TTL 四舍五入到秒，TTL==0 不等于过期；过期按整个键算。");
        System.out.println("  2) 缓存层：旁路缓存读 10 次回源 1 次；「先删缓存再更库」和「先更库再删缓存」都留窗口，延迟双删补第二刀才干净。");
        System.out.println("  3) 三兄弟：穿透 100→1（缓存空串）、击穿 8→1（SET NX EX 互斥重建）、雪崩 50→10（TTL 加抖动）。");
        System.out.println("  最后一条口径别忘：DB 是内存 Map、缓存是真 Redis 5.0.14（6380 实例）；布隆过滤器本机没装 RedisBloom 只记机制；");
        System.out.println("  锁过期 / 误删别人锁见 day3/LockForeshadow（W17 分布式锁的入口）。");
    }

    /** 模拟数据库：一张内存表 + 回源计数器。每段各 new 一个，互不污染。 */
    static final class FakeDb {
        final Map<String, String> rows = new ConcurrentHashMap<>();
        final AtomicInteger reads = new AtomicInteger();
        final AtomicInteger writes = new AtomicInteger();

        String get(String id) {
            reads.incrementAndGet();
            return rows.get(id);
        }

        /** 回源慢一点的版本：把「重建缓存」的窗口拉到 100ms，好让 8 个线程都落在窗口里。 */
        String getSlow(String id, long ms) {
            reads.incrementAndGet();
            try {
                Thread.sleep(ms);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return rows.get(id);
        }

        void put(String id, String value) {
            writes.incrementAndGet();
            rows.put(id, value);
        }
    }
}
