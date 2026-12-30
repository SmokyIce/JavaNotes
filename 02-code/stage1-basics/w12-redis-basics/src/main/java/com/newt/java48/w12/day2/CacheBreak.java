package com.newt.java48.w12.day2;

import com.newt.java48.w12.support.R;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.params.SetParams;

import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * W12 Day 2 · 缓存三兄弟最小复现（真 Redis 6380 + 内存 Map 当 DB）。
 *
 * 口径：DB 用内存 Map 模拟，只数「回源 DB 了几次」；缓存用真 Redis。
 * 三段的读数都是次数（确定值），不拿毫秒当证据。
 *
 * A 穿透：DB 里根本没有的 id，不防护时每次请求都回源；缓存空值后 100 次只回源 1 次
 * B 击穿：热点 key 失效瞬间 8 个线程同时未命中 —— 不设防 8 次回源；互斥重建只回源 1 次
 * C 雪崩：50 个 key 同一秒过期 → 同一秒 50 个一起回源；TTL 加随机抖动 → 最多的一档只有 max 个
 */
public class CacheBreak {

    private static final int TTL = 30;

    public static void main(String[] args) throws Exception {
        try (JedisPool pool = R.pool()) {
            try (Jedis j = pool.getResource()) {
                R.clean(j);
            }
            sectionA(pool);
            sectionB(pool);
            sectionC(pool);
        }
    }

    // ---------------------------------------------------------------- A 穿透
    private static void sectionA(JedisPool pool) {
        R.section("--- A. 缓存穿透：查一个 DB 里根本没有的 id ---");
        try (Jedis j = pool.getResource()) {
            FakeDb db = new FakeDb();
            for (int i = 1; i <= 5; i++) {
                db.rows.put(String.valueOf(i), "p" + i);
            }
            String missKey = R.k("cache:p:999");
            System.out.println("DB 里只有 id=1..5；现在连续请求 id=999（DB 里没有这个商品）");

            // A1 不防护：查不到就不缓存，下一次照样未命中
            j.del(missKey);
            db.reads.set(0);
            for (int i = 0; i < 100; i++) {
                readNoGuard(j, db, missKey, "999");
            }
            System.out.println("A1 不防护: 缓存一直 null → 每次都回源，dbReads = " + db.reads.get() + "  // 100 次请求全打到 DB");

            // A2 缓存空值：查不到也写一条空串进缓存，TTL 设短一点
            j.del(missKey);
            db.reads.set(0);
            int hit = 0;
            for (int i = 0; i < 100; i++) {
                String v = j.get(missKey);
                if (v != null) {
                    hit++;
                    continue;                                    // 拿到 ""（空串）也算命中，直接当「不存在」返回
                }
                v = db.get("999");
                j.setex(missKey, TTL, v == null ? "" : v);       // 查不到就缓存空串，防下次再打 DB
            }
            System.out.println("A2 缓存空值: 第一次查不到 → SETEX cache:p:999 30 \"\"（空串，不是 null）");
            System.out.println("   之后 99 次 GET 拿到 \"\" 直接返回「不存在」→ 缓存命中 " + hit + " 次，回源 dbReads = " + db.reads.get());
            System.out.println("   现场: GET -> \"" + j.get(missKey) + "\"，EXISTS -> " + j.exists(missKey) + "，TTL -> " + j.ttl(missKey)
                    + "  // 空串是合法值，和「键不存在(null)」分得清");
            System.out.println("   代价: 每个不存在的 id 都占一个键 → TTL 设短；DB 真新增这条数据时要删掉空值缓存");
            System.out.println("   说明: 另一招布隆过滤器本机测不了 —— Redis 5.0.14 没装 RedisBloom 模块（MODULE LIST 为空，BF.ADD 报 ERR unknown command）");
            System.out.println();
        }
    }

    // ---------------------------------------------------------------- B 击穿
    private static void sectionB(JedisPool pool) throws Exception {
        R.section("--- B. 缓存击穿：热点 key 过期瞬间 8 个线程同时回源 ---");
        final int n = 8;
        String hotKey = R.k("cache:hot:1");
        String lockKey = hotKey + ":lock";
        FakeDb db = new FakeDb();
        db.rows.put("1", "hot-v1");

        try (Jedis j = pool.getResource()) {
            j.setex(hotKey, TTL, "hot-v1");
            long d = j.del(hotKey);
            System.out.println("预热: SETEX cache:hot:1 30 hot-v1，再 DEL（" + d + "）模拟「热点 key 刚好过期」");
        }

        ExecutorService es = Executors.newFixedThreadPool(n);
        try {
            // ---- B1 不设防：8 个线程都未命中，各自回源
            db.reads.set(0);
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
                            goLoad.await(5, TimeUnit.SECONDS);       // 等 8 个都确认未命中，再一起回源
                            v = db.getSlow("1", 100);                // 回源 100ms，把「重建窗口」拉长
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
            System.out.println("B1 不设防: 8 个线程同时 GET -> 全是 null，全部回源");
            System.out.println("   dbReads = " + db.reads.get() + "  // 1 个热点 key 失效 = 8 次回源");
            System.out.println("   8 个线程拿到的值一致: " + allSame(got1, "hot-v1"));

            // ---- B2 互斥重建：抢到锁的那 1 个回源，其余线程等缓存
            try (Jedis j = pool.getResource()) {
                j.del(hotKey);
                j.del(lockKey);
            }
            db.reads.set(0);
            AtomicInteger fromDb = new AtomicInteger();
            CountDownLatch start = new CountDownLatch(1);
            CountDownLatch done2 = new CountDownLatch(n);
            String[] got2 = new String[n];
            for (int i = 0; i < n; i++) {
                final int idx = i;
                es.submit(() -> {
                    try {
                        start.await();
                        Hit h = readWithMutex(pool, db, hotKey, lockKey, "1", "token-" + idx);
                        got2[idx] = h.value;
                        if (h.fromDb) {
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
            System.out.println("B2 互斥重建: SET cache:hot:1:lock token NX EX 5 抢锁 → 锁内再查一次缓存 → 没抢到的轮询缓存");
            System.out.println("   dbReads = " + db.reads.get() + "  // 只有抢到锁的 1 个线程回源（回源线程数=" + fromDb.get()
                    + "），其余 " + (n - fromDb.get()) + " 个从缓存读到");
            System.out.println("   8 个线程拿到的值一致: " + allSame(got2, "hot-v1"));
            System.out.println();
        } finally {
            es.shutdownNow();
        }
    }

    // ---------------------------------------------------------------- C 雪崩
    private static void sectionC(JedisPool pool) {
        R.section("--- C. 缓存雪崩：50 个 key 同一秒过期 vs TTL 加随机抖动 ---");
        final int k = 50;
        try (Jedis j = pool.getResource()) {
            FakeDb db = new FakeDb();
            for (int i = 0; i < k; i++) {
                db.rows.put("i" + i, "v" + i);
            }
            String[] keys = new String[k];
            for (int i = 0; i < k; i++) {
                keys[i] = R.k("cache:item:" + i);
            }

            // C1 全部 TTL=30：50 个 key 挤在同一秒到期。每个 key 设完立刻读 TTL，避开秒级四舍五入的干扰
            int[] ttl1 = new int[k];
            for (int i = 0; i < k; i++) {
                j.setex(keys[i], 30, "v" + i);
                ttl1[i] = (int) j.ttl(keys[i]);
            }
            Map<Integer, Integer> dist1 = new TreeMap<>();
            for (int t : ttl1) {
                dist1.merge(t, 1, Integer::sum);
            }
            System.out.println("C1 50 个 key 全用 SETEX 30（同一秒过期）:");
            System.out.println("   TTL 分布（秒 -> 个数）: " + dist1 + "  // 50 个全挤在一档，到点一起失效");
            j.del(keys);
            db.reads.set(0);
            for (int i = 0; i < k; i++) {
                readNoGuard(j, db, keys[i], "i" + i);
            }
            System.out.println("   到期瞬间 50 个请求 → 全未命中 → 回源 dbReads = " + db.reads.get() + "  // 50 次一起打到 DB");

            // C2 TTL 加抖动：30 + [0,10) 的随机数；固定种子保证快照每次一样
            Random rnd = new Random(20261230L);
            int[] ttl2 = new int[k];
            for (int i = 0; i < k; i++) {
                int ttl = 30 + rnd.nextInt(10);
                j.setex(keys[i], ttl, "v" + i);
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
            System.out.println("C2 TTL 加随机抖动（30 + new Random(20261230L).nextInt(10)）:");
            System.out.println("   TTL 分布（秒 -> 个数）: " + dist2 + "  // 摊到 " + dist2.size() + " 个秒里");
            System.out.println("   最多的一档: " + maxTtl + " 秒 → " + maxBucket + " 个  // 同一秒最多 " + maxBucket + " 个一起回源，而不是 " + k + " 个");
            // 模拟「最挤的那一秒」：只删这一档，其余没到期的都还能命中缓存
            for (int i = 0; i < k; i++) {
                if (ttl2[i] == maxTtl) {
                    j.del(keys[i]);
                }
            }
            db.reads.set(0);
            for (int i = 0; i < k; i++) {
                readNoGuard(j, db, keys[i], "i" + i);
            }
            System.out.println("   最挤那一秒 50 个请求 → 只有 " + maxBucket + " 个未命中 → 回源 dbReads = " + db.reads.get());
            System.out.println();
        }
    }

    // ---------------------------------------------------------------- 工具
    /** 不设防的读：缓存没有就直接查库，查不到也不缓存（穿透发生的地方）。 */
    private static String readNoGuard(Jedis j, FakeDb db, String key, String id) {
        String v = j.get(key);
        if (v != null) {
            return v;
        }
        String fromDb = db.get(id);
        if (fromDb != null) {
            j.setex(key, TTL, fromDb);
        }
        return fromDb;
    }

    /**
     * 互斥重建：未命中时用 SET NX EX 抢一把锁，抢到的线程回源并回填，没抢到的轮询缓存。
     * 锁内再查一次缓存（双重检查），防止「上一个持锁人刚重建好、锁刚释放」时的重复回源。
     */
    private static Hit readWithMutex(JedisPool pool, FakeDb db, String key, String lockKey, String id, String token) throws Exception {
        try (Jedis c = pool.getResource()) {
            for (int attempt = 0; attempt < 200; attempt++) {
                String v = c.get(key);
                if (v != null) {
                    return new Hit(v, false);                         // 命中缓存
                }
                String ok = c.set(lockKey, token, SetParams.setParams().nx().ex(5));
                if ("OK".equals(ok)) {                                // 抢到锁：只让我一个人回源
                    try {
                        v = c.get(key);                               // 双重检查
                        if (v == null) {
                            v = db.getSlow(id, 100);
                            c.setex(key, TTL, v);
                            return new Hit(v, true);
                        }
                        return new Hit(v, false);
                    } finally {
                        c.del(lockKey);                               // 实验里直接 DEL；生产要「比对 token 再删」防误删
                    }
                }
                Thread.sleep(20);                                     // 没抢到锁：等 20ms 再来读缓存
            }
            throw new IllegalStateException("等锁超时");
        }
    }

    private static boolean allSame(String[] arr, String expect) {
        for (String s : arr) {
            if (!expect.equals(s)) {
                return false;
            }
        }
        return true;
    }

    private static final class Hit {
        final String value;
        final boolean fromDb;

        Hit(String value, boolean fromDb) {
            this.value = value;
            this.fromDb = fromDb;
        }
    }

    /** 模拟数据库：一张内存表 + 一个回源计数器。每个实验段各 new 一个。 */
    static final class FakeDb {
        final Map<String, String> rows = new ConcurrentHashMap<>();
        final AtomicInteger reads = new AtomicInteger();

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
    }
}
