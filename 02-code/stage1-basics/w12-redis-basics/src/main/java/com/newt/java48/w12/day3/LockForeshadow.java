package com.newt.java48.w12.day3;

import com.newt.java48.w12.support.R;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.params.SetParams;

/**
 * W12 Day 3 · 分布式锁伏笔：用 {@code SET lock token NX EX} 上锁之后，还会出哪两件事。
 *
 * <p>A 锁过期了，业务还没跑完：TTL 比业务短 → 第 2 个人也能上锁，两人同时在临界区；
 *    对照组「锁 3 秒、业务 400ms」时 B 抢不到（null）—— 说明不设 TTL 会死锁、设了 TTL 又怕没干完。
 * <p>B 删了别人的锁：A 的锁过期 → B 拿到锁 → A 干完活直接 {@code DEL}，删掉的其实是 B 的锁 → 第 3 个人也进来了；
 *    正确做法是释放前比对 token（Lua 脚本把 GET + DEL 合成一步，Redis 单线程执行不会被打断）。
 *
 * <p>口径：真 Redis 5.0.14（6380 实例）。用 sleep 模拟「业务耗时」与「锁已经过期」，这是流程复现不是性能测试；
 * 续期（watchdog）、可重入、Redlock 留给 W17 分布式锁。
 */
public class LockForeshadow {

    /** 释放锁：值等于我的 token 才删，否则返回 0（不删）。 */
    private static final String RELEASE_LUA =
            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end";

    public static void main(String[] args) throws Exception {
        try (JedisPool pool = R.pool()) {
            try (Jedis j = pool.getResource()) {
                R.clean(j);
            }
            sectionA(pool);
            sectionB(pool);
        }
    }

    // ---------------------------------------------------------------- A 锁过期，业务没跑完
    private static void sectionA(JedisPool pool) throws Exception {
        R.section("--- A. 锁过期了，业务还没跑完 ---");
        try (Jedis j = pool.getResource()) {
            String lock = R.k("lock:order:1");
            String ok = j.set(lock, "token-A", SetParams.setParams().nx().ex(1));
            System.out.println("A: SET lock:order:1 token-A NX EX 1        -> " + ok + "  // A 拿到锁，过期时间 1 秒");
            Thread.sleep(1300);
            System.out.println("   ... 等了 1300 ms：A 的业务要跑 1.3 秒还没结束，1 秒的锁已经过期（GET -> " + j.get(lock) + "）");
            String okB = j.set(lock, "token-B", SetParams.setParams().nx().ex(5));
            System.out.println("B: SET lock:order:1 token-B NX EX 5        -> " + okB + "  // B 也上锁成功");
            System.out.println("   现场: GET -> " + j.get(lock) + "，TTL -> " + j.ttl(lock) + "  // 此刻 A、B 同时在临界区");

            String lock2 = R.k("lock:order:2");
            j.set(lock2, "token-A", SetParams.setParams().nx().ex(3));
            Thread.sleep(400);
            String blocked = j.set(lock2, "token-B", SetParams.setParams().nx().ex(3));
            System.out.println("对照（锁 3 秒、业务 400 ms）: A 还没释放时 B 来抢 -> " + blocked + "  // null：真的是互斥的");
            System.out.println("   两难：不设 TTL → 持锁的人挂了锁永远不放；设了 TTL → 业务比 TTL 长，就会被第二个人抢进来");
            System.out.println("   补法（W17）：续期 watchdog —— 持锁期间定时把过期时间往后推；或者给业务留足 TTL");
            System.out.println();
        }
    }

    // ---------------------------------------------------------------- B 删了别人的锁
    private static void sectionB(JedisPool pool) throws Exception {
        R.section("--- B. 删了别人的锁 ---");
        try (Jedis j = pool.getResource()) {
            String lock = R.k("lock:stock:1");
            System.out.println("A: SET lock:stock:1 token-A NX EX 1        -> "
                    + j.set(lock, "token-A", SetParams.setParams().nx().ex(1)));
            Thread.sleep(1150);
            System.out.println("   ... 等了 1150 ms：A 的锁过期了");
            String okB = j.set(lock, "token-B", SetParams.setParams().nx().ex(5));
            System.out.println("B: SET lock:stock:1 token-B NX EX 5        -> " + okB + "  // B 拿到锁，正在干活");
            long del = j.del(lock);
            System.out.println("A: 业务终于跑完，DEL lock:stock:1          -> " + del + "  // A 直接 DEL，删掉的是 B 的锁");
            String okC = j.set(lock, "token-C", SetParams.setParams().nx().ex(5));
            System.out.println("C: SET lock:stock:1 token-C NX EX 5        -> " + okC + "  // B 还在干活，第三个人已经进来了");

            System.out.println("正确释放（Lua 比对 token 再删，GET + DEL 一次做完）:");
            j.del(lock);
            String okB2 = j.set(lock, "token-B", SetParams.setParams().nx().ex(5));
            System.out.println("   重新布景: B 上锁 -> " + okB2);
            Object r1 = j.eval(RELEASE_LUA, 1, lock, "token-A");
            System.out.println("   A 拿过期的 token-A 来删 -> " + r1 + "，GET -> " + j.get(lock) + "  // 0：token 对不上，不删");
            Object r2 = j.eval(RELEASE_LUA, 1, lock, "token-B");
            System.out.println("   B 拿自己的 token-B 来删 -> " + r2 + "，GET -> " + j.get(lock) + "  // 1：删掉了自己的锁");
            System.out.println("   C 再来抢 -> " + j.set(lock, "token-C", SetParams.setParams().nx().ex(5)) + "  // 锁真释放了才抢得到");
            System.out.println("   为什么要 Lua：「读 token」和「删」必须是原子的一步；分成两条命令，中间锁仍可能过期并被别人抢走");
        }
    }
}
