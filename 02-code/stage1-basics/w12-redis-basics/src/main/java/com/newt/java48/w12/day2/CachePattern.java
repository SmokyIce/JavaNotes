package com.newt.java48.w12.day2;

import com.newt.java48.w12.support.R;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * W12 Day 2 · 缓存读写模式（旁路缓存 Cache-Aside）实测（真 Redis 6380 + 内存 Map 当 DB）。
 *
 * 口径：
 *   - DB 用内存 Map 模拟，带计数器 dbReads / dbWrites（记录查了几次库、写了几次库）；
 *   - 缓存用真 Redis 6380，键统一加 w12: 前缀；
 *   - 只读「次数」和「值」，不拿毫秒当证据。
 *
 * A 读：先查缓存，命中直接返回；未命中回源 DB 并回填缓存（Cache-Aside 读）
 * B 写：先更新 DB，再删缓存 —— 下一次读回源拿到新值
 * C 反例「先删缓存，再更新 DB」：读线程回填的旧值留在缓存里，TTL 内一直读到旧值
 * D 「先更新 DB，再删缓存」也不是 100% 安全：在途读把旧值回填 → 单删仍脏，补第二刀才干净
 */
public class CachePattern {

    private static final int TTL = 30;

    public static void main(String[] args) throws Exception {
        try (JedisPool pool = R.pool()) {
            try (Jedis j = pool.getResource()) {
                R.clean(j);
            }
            sectionA(pool);
            sectionB(pool);
            sectionC(pool);
            sectionD(pool);
        }
    }

    // ---------------------------------------------------------------- A 读
    private static void sectionA(JedisPool pool) {
        R.section("--- A. 读：先查缓存，未命中再回源并回填（旁路缓存 Cache-Aside） ---");
        try (Jedis j = pool.getResource()) {
            FakeDb db = new FakeDb();
            db.rows.put("1", "100");
            String key = R.k("cache:product:1");
            j.del(key);

            String r1 = readThrough(j, db, key, "1", TTL);
            System.out.println("第 1 次读 id=1       -> " + r1 + "  // 缓存 null 未命中 → 回源 DB（dbReads=" + db.reads.get() + "）→ SETEX 30 回填");
            String r2 = readThrough(j, db, key, "1", TTL);
            System.out.println("第 2 次读 id=1       -> " + r2 + "  // 命中缓存，不回源（dbReads=" + db.reads.get() + "）");
            for (int i = 0; i < 8; i++) {
                readThrough(j, db, key, "1", TTL);
            }
            System.out.println("再读 8 次            -> 共 10 次读，dbReads=" + db.reads.get() + "  // 只有第 1 次回源");
            System.out.println("缓存现场: GET -> " + j.get(key) + "，TTL -> " + j.ttl(key) + " 秒");
            System.out.println();
        }
    }

    // ---------------------------------------------------------------- B 写
    private static void sectionB(JedisPool pool) {
        R.section("--- B. 写：先更新 DB，再删缓存 ---");
        try (Jedis j = pool.getResource()) {
            FakeDb db = new FakeDb();
            db.rows.put("1", "100");
            String key = R.k("cache:product:1");
            j.del(key);

            readThrough(j, db, key, "1", TTL);
            System.out.println("预热: 读一次 id=1 → 缓存 GET -> " + j.get(key) + "，dbReads=" + db.reads.get() + "，dbWrites=" + db.writes.get());
            db.put("1", "120");
            long d = j.del(key);
            System.out.println("UPDATE product:1 = 120 -> OK（dbWrites=" + db.writes.get() + "），DEL cache -> " + d);
            System.out.println("此刻: GET cache -> " + j.get(key) + "（缓存被删掉了，不是改成新值）");
            String after = readThrough(j, db, key, "1", TTL);
            System.out.println("下一次读 id=1      -> " + after + "  // 未命中 → 回源 DB 拿到新值 120 并回填（dbReads=" + db.reads.get() + "）");
            System.out.println("最终: GET cache -> " + j.get(key) + "，DB -> " + db.rows.get("1") + "  // 一致");
            System.out.println();
        }
    }

    // ---------------------------------------------------------------- C 先删缓存再更新库
    private static void sectionC(JedisPool pool) throws Exception {
        R.section("--- C. 反例「先删缓存，再更新 DB」：脏数据窗口 ---");
        FakeDb db = new FakeDb();
        db.rows.put("2", "100");
        String key = R.k("cache:product:2");
        try (Jedis j = pool.getResource()) {
            j.setex(key, TTL, "100");
            System.out.println("预热: DB product:2=100，SETEX cache:product:2 30 100");
        }

        CountDownLatch cacheDeleted = new CountDownLatch(1);
        CountDownLatch readerLoadedOld = new CountDownLatch(1);
        CountDownLatch dbUpdated = new CountDownLatch(1);
        AtomicReference<String> readerCacheHit = new AtomicReference<>();
        AtomicReference<String> readerDbValue = new AtomicReference<>();
        AtomicReference<String> backfill = new AtomicReference<>();

        Thread reader = new Thread(() -> {
            try (Jedis r = pool.getResource()) {
                cacheDeleted.await();
                readerCacheHit.set(r.get(key));          // null：缓存刚被删掉，未命中
                String old = db.get("2");                // 读到旧值 100（此时还没改库）
                readerDbValue.set(old);
                readerLoadedOld.countDown();
                dbUpdated.await();                       // 等写线程把库改完
                backfill.set(r.setex(key, TTL, old));    // 把旧值 100 回填进缓存
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }, "reader-c");
        reader.start();

        try (Jedis j = pool.getResource()) {
            long d = j.del(key);                         // 写线程 ①：先删缓存
            cacheDeleted.countDown();
            readerLoadedOld.await(2, TimeUnit.SECONDS);
            db.put("2", "120");                          // 写线程 ②：再更新 DB
            dbUpdated.countDown();
            reader.join(2000);

            // 两个线程按闸门钉死的顺序交错，打印统一放 join 之后
            System.out.println("交错顺序（用两个闸门钉死，不是靠运气）：");
            System.out.println("  写线程: DEL cache:product:2        -> " + d + "  // ① 先删缓存");
            System.out.println("  读线程: GET cache:product:2        -> " + readerCacheHit.get() + "  // ② 未命中，去查 DB");
            System.out.println("  读线程: SELECT product:2           -> " + readerDbValue.get() + "  // ③ 读到旧值 100（还没改库）");
            System.out.println("  写线程: UPDATE product:2 = 120     -> OK  // ④ 再更新 DB");
            System.out.println("  读线程: SETEX cache:product:2 30 " + readerDbValue.get() + " -> " + backfill.get() + "  // ⑤ 把旧值 100 回填");
            System.out.println("--- 交错结束 ---");
            System.out.println("之后读:  GET cache:product:2 -> " + j.get(key) + "，DB product:2 -> " + db.rows.get("2") + "  // 缓存 100 ≠ DB 120");
            System.out.println("再读一次: GET cache:product:2 -> " + j.get(key) + "  // 命中旧值不回源；TTL=" + j.ttl(key) + " 秒内一直错");
            System.out.println("dbReads=" + db.reads.get() + "，dbWrites=" + db.writes.get());
            System.out.println();
        }
    }

    // ---------------------------------------------------------------- D 先更库再删缓存的窗口
    private static void sectionD(JedisPool pool) throws Exception {
        R.section("--- D. 「先更新 DB，再删缓存」也有窗口：单删脏、补第二刀才干净 ---");
        FakeDb db = new FakeDb();
        db.rows.put("3", "100");
        String key = R.k("cache:product:3");
        try (Jedis j = pool.getResource()) {
            j.del(key);
            System.out.println("初始: DB product:3=100，缓存里没有这个 key（模拟缓存刚好过期 / 被淘汰）");
        }

        CountDownLatch readOld = new CountDownLatch(1);
        CountDownLatch writerDone = new CountDownLatch(1);
        CountDownLatch backfilled = new CountDownLatch(1);
        AtomicReference<String> oldVal = new AtomicReference<>();
        AtomicReference<String> hitBefore = new AtomicReference<>();

        Thread reader = new Thread(() -> {
            try (Jedis r = pool.getResource()) {
                hitBefore.set(r.get(key));               // null：未命中
                String old = db.get("3");                // 旧值 100
                oldVal.set(old);
                readOld.countDown();                     // 告诉写线程：我已经读过库了
                writerDone.await();                      // 等写线程更库 + 删缓存
                r.setex(key, TTL, old);                  // 在途读：把旧值回填
                backfilled.countDown();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }, "reader-d");
        reader.start();

        try (Jedis j = pool.getResource()) {
            readOld.await(2, TimeUnit.SECONDS);
            db.put("3", "120");                          // 写线程 ①：先更新 DB
            long d1 = j.del(key);                        // 写线程 ②：再删缓存（缓存还是空的，删了个寂寞）
            System.out.println("D1 只删一次:");
            System.out.println("  读线程: GET cache:product:3 -> " + hitBefore.get() + "（未命中）→ 回源 DB 读到旧值 " + oldVal.get() + "（停住，等写完再回填）");
            System.out.println("  写线程: UPDATE product:3 = 120 -> OK；DEL cache:product:3 -> " + d1);
            writerDone.countDown();
            backfilled.await(2, TimeUnit.SECONDS);
            System.out.println("  读线程: SETEX cache:product:3 30 " + oldVal.get() + " -> OK  // 在途读把旧值回填了");
            System.out.println("  → GET cache -> " + j.get(key) + "，DB -> " + db.rows.get("3") + "  // 先更库再删缓存也会脏：删缓存夹在「读库」和「回填」中间");

            long d2 = j.del(key);                        // 第二刀（延迟双删）
            String after = readThrough(j, db, key, "3", TTL);
            System.out.println("D2 补第二刀（延迟双删）:");
            System.out.println("  写线程: 再 DEL cache:product:3 -> " + d2 + "  // 真实项目是 sleep 几百毫秒再删，这里用闸门把时序钉死、省掉等待");
            System.out.println("  下一次读: 缓存 null → 回源 DB " + after + " → 回填；GET cache -> " + j.get(key) + "，与 DB 一致");
            reader.join(2000);
            System.out.println("dbReads=" + db.reads.get() + "，dbWrites=" + db.writes.get());
        }
    }

    // ---------------------------------------------------------------- 工具
    /**
     * 旁路缓存的读：先 GET 缓存；命中直接返回；未命中查 DB，非空才回填。
     * 返回 null 表示 DB 里也没有。
     */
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

    /** 模拟数据库：一张内存表 + 两个计数器。每个实验段各 new 一个，互不污染。 */
    static final class FakeDb {
        final Map<String, String> rows = new ConcurrentHashMap<>();
        final AtomicInteger reads = new AtomicInteger();
        final AtomicInteger writes = new AtomicInteger();

        String get(String id) {
            reads.incrementAndGet();
            return rows.get(id);
        }

        void put(String id, String value) {
            writes.incrementAndGet();
            rows.put(id, value);
        }
    }
}
