package com.newt.java48.w12.day1;

import com.newt.java48.w12.support.R;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.params.SetParams;

/**
 * W12 Day 1 · TTL（过期时间）实测（真 Redis 5.0.14，端口 6380）。
 *
 * A TTL 的三种读数：正数 = 剩余秒；-1 = 键在但没设过期；-2 = 键不存在
 * B 到期之后键真的没了：GET 拿不到、EXISTS 0、TTL -2
 * C 覆盖写会把过期时间清掉：SET 不带 EX 就是「新键」，对照 KEEPTTL
 * D SET NX EX 一条命令上锁：第一次 OK、第二次 null
 * E TTL 按秒四舍五入，不是直接截断
 * F 过期是键级别的：给 Hash 整个设过期，字段一起消失
 */
public class RedisTtl {

    public static void main(String[] args) throws Exception {
        try (JedisPool pool = R.pool(); Jedis j = pool.getResource()) {
            R.clean(j);

            R.section("--- A. TTL 三档读数 ---");
            String a = R.k("ttl:a");
            j.set(a, "v");
            System.out.println("SET ttl:a v; TTL            -> " + j.ttl(a) + "  // -1 = 键在，但没设过期");
            System.out.println("EXPIRE ttl:a 5              -> " + j.expire(a, 5) + "  // 1 = 设成功");
            System.out.println("TTL ttl:a                   -> " + j.ttl(a) + "  // 剩余 5 秒");
            System.out.println("PERSIST ttl:a               -> " + j.persist(a) + "  // 1 = 干掉了过期时间");
            System.out.println("TTL ttl:a                   -> " + j.ttl(a) + "  // 回到 -1");
            System.out.println("再 PERSIST 一次             -> " + j.persist(a) + "  // 0 = 本来就没有过期时间");
            System.out.println("EXPIRE 不存在的键 5         -> " + j.expire(R.k("ttl:none"), 5) + "  // 0 = 键都不在，设不上");
            System.out.println("TTL 不存在的键              -> " + j.ttl(R.k("ttl:none")) + "  // -2 = 键不存在");
            System.out.println();

            R.section("--- B. 到期之后真的取不到 ---");
            String b = R.k("ttl:temp");
            j.psetex(b, 400, "v");   // 400 毫秒后过期
            System.out.println("PSETEX ttl:temp 400 v 后立刻: GET -> " + j.get(b) + ", EXISTS -> " + j.exists(b));
            Thread.sleep(700);
            System.out.println("等 700 ms 后:              GET -> " + j.get(b) + ", EXISTS -> " + j.exists(b) + ", TTL -> " + j.ttl(b));
            System.out.println();

            R.section("--- C. 覆盖写会清掉过期时间 ---");
            String c = R.k("ttl:session");
            j.setex(c, 10, "v1");
            System.out.println("SETEX ttl:session 10 v1     -> OK, TTL -> " + j.ttl(c));
            j.set(c, "v2");
            System.out.println("SET ttl:session v2（不带 EX） 后 TTL -> " + j.ttl(c) + "  // -1：过期时间被覆盖写清掉了");
            j.setex(c, 10, "v3");
            System.out.println("SET v4 KEEPTTL              -> " + R.error(() -> j.set(c, "v4", SetParams.setParams().keepttl()))
                    + "  // KEEPTTL 是 Redis 6.0 才有的参数");
            j.set(c, "v4");
            j.expire(c, 10);
            System.out.println("那 5.x 怎么办：SET v4 后重新 EXPIRE 10 -> TTL " + j.ttl(c) + "  // 先写再补设置过期");
            System.out.println();

            R.section("--- D. SET NX EX：一条命令上锁 ---");
            String d = R.k("ttl:lock");
            System.out.println("SET lock token NX EX 10     -> " + j.set(d, "token", SetParams.setParams().nx().ex(10)) + "  // 没人占，上锁成功");
            System.out.println("再来一次同样的 SET NX EX    -> " + j.set(d, "token2", SetParams.setParams().nx().ex(10)) + "  // null：已经有人了");
            System.out.println("TTL lock                    -> " + j.ttl(d));
            System.out.println("DEL lock（模拟释放锁）      -> " + j.del(d));
            System.out.println("释放后再 SET NX EX          -> " + j.set(d, "token3", SetParams.setParams().nx().ex(10)));
            System.out.println();

            R.section("--- E. TTL 按秒四舍五入 ---");
            String e = R.k("ttl:round");
            j.set(e, "v");
            j.pexpire(e, 1900);
            System.out.println("PEXPIRE 1900（剩 1.9 秒）后 TTL -> " + j.ttl(e) + "  // 2：四舍五入到秒，不是截断成 1");
            System.out.println("PTTL 读出来是毫秒           -> " + (j.pttl(e) > 0 ? "正数（约 1900，逐毫秒变小）" : j.pttl(e)));
            System.out.println();

            R.section("--- F. 过期是键级别的：Hash 整体消失 ---");
            String f = R.k("ttl:cart");
            j.hset(f, "apple", "3");
            j.hset(f, "pear", "2");
            j.pexpire(f, 300);
            System.out.println("HSET cart apple 3 pear 2; PEXPIRE 300 后立刻: HLEN -> " + j.hlen(f) + ", TTL -> " + j.ttl(f) + "  // 还剩 0.3 秒，四舍五入成 0，键还在");
            Thread.sleep(500);
            System.out.println("等 500 ms 后:              HLEN -> " + j.hlen(f) + ", EXISTS -> " + j.exists(f) + ", TTL -> " + j.ttl(f) + "（字段跟着键一起没了）");
        }
    }
}
