package com.newt.java48.w12.day1;

import com.newt.java48.w12.support.R;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.resps.Tuple;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * W12 Day 1 · 五种数据类型最小实测（真 Redis，端口 6380）。
 *
 * A String —— 覆盖写、追加、自增（原子）、SETNX、MSET/MGET
 * B Hash   —— 字段级读写、HINCRBY、HSETNX
 * C List   —— 两头进出、按下标读、LPUSH 多值的倒序
 * D Set    —— 去重、交并差
 * E ZSet   —— 按分数排序、排名、改分、按分数区间查
 *
 * 每条都打印「命令 -> 返回值」，返回值含义见右侧注释（实际输出以快照为准）。
 */
public class RedisTypes {

    public static void main(String[] args) {
        try (JedisPool pool = R.pool(); Jedis j = pool.getResource()) {
            R.clean(j);
            String info = j.info("server");
            System.out.println("== 环境 ==");
            System.out.println("redis_version = " + R.infoLine(info, "redis_version"));
            System.out.println("os            = " + R.infoLine(info, "os"));
            System.out.println("addr          = " + R.HOST + ":" + R.PORT);
            System.out.println();

            sectionA(j);
            sectionB(j);
            sectionC(j);
            sectionD(j);
            sectionE(j);

            System.out.println("== 收尾 ==");
            System.out.println("本次留下的键（按名字排序）: " + R.showSorted(j.keys(R.PREFIX + "*")));
        }
    }

    // ---------------------------------------------------------------- A String
    private static void sectionA(Jedis j) {
        R.section("--- A. String：最简单的键值，值就是一段字节 ---");
        String g = R.k("str:greeting");
        System.out.println("SET greeting hello          -> " + j.set(g, "hello"));
        System.out.println("GET greeting                -> " + j.get(g));
        System.out.println("APPEND greeting \" world\"    -> " + j.append(g, " world") + "  // 返回追加后的长度");
        System.out.println("GET greeting                -> " + j.get(g));
        System.out.println("STRLEN greeting             -> " + j.strlen(g));
        System.out.println("TYPE greeting               -> " + j.type(g));

        String c = R.k("str:counter");
        j.set(c, "10");
        System.out.println("SET counter 10; INCR        -> " + j.incr(c) + "  // 10 -> 11");
        System.out.println("INCRBY counter 5            -> " + j.incrBy(c, 5) + "  // 11 -> 16");
        System.out.println("GET counter                 -> " + j.get(c) + "  // 存进去是数字字符串，不是数字类型");
        System.out.println("INCR 一个非数字值           -> " + R.error(() -> j.incr(g)));

        String lock = R.k("str:lock");
        System.out.println("SETNX lock 1（第一次）      -> " + j.setnx(lock, "1") + "  // 1 = 设置成功");
        System.out.println("SETNX lock 1（第二次）      -> " + j.setnx(lock, "1") + "  // 0 = 已存在，不动它");

        j.mset(R.k("str:a"), "A", R.k("str:b"), "B");
        System.out.println("MSET a A b B; MGET a b none -> " + R.show(j.mget(R.k("str:a"), R.k("str:b"), R.k("str:none"))) + "  // 不存在的键给 null");
        System.out.println();
    }

    // ---------------------------------------------------------------- B Hash
    private static void sectionB(Jedis j) {
        R.section("--- B. Hash：一个键下面挂一张字段表 ---");
        String h = R.k("hash:user:1");
        Map<String, String> init = new LinkedHashMap<>();
        init.put("name", "alice");
        init.put("age", "30");
        init.put("city", "shanghai");
        System.out.println("HSET user:1 name/age/city   -> " + j.hset(h, init) + "  // 返回新增字段数");
        System.out.println("HSET user:1 email a@b.com   -> " + j.hset(h, "email", "a@b.com"));
        System.out.println("HGET user:1 name            -> " + j.hget(h, "name"));
        System.out.println("HEXISTS user:1 name         -> " + j.hexists(h, "name"));
        System.out.println("HEXISTS user:1 phone        -> " + j.hexists(h, "phone"));
        System.out.println("HSETNX user:1 name bob      -> " + j.hsetnx(h, "name", "bob") + "  // 0 = 字段已存在，不改");
        System.out.println("HSETNX user:1 phone 138     -> " + j.hsetnx(h, "phone", "138") + "  // 1 = 字段不存在，写入");
        System.out.println("HINCRBY user:1 age 1        -> " + j.hincrBy(h, "age", 1) + "  // 30 -> 31");
        System.out.println("HINCRBY user:1 age -11      -> " + j.hincrBy(h, "age", -11) + "  // 31 -> 20");
        System.out.println("HINCRBY user:1 name 1       -> " + R.error(() -> j.hincrBy(h, "name", 1)));
        Map<String, String> all = j.hgetAll(h);
        List<String> lines = new ArrayList<>();
        all.forEach((k, v) -> lines.add(k + "=" + v));
        java.util.Collections.sort(lines);
        System.out.println("HGETALL user:1（排序后打印）-> " + lines + "  // 共 " + all.size() + " 个字段");
        System.out.println("HDEL user:1 email           -> " + j.hdel(h, "email") + "  // 删掉 1 个字段");
        System.out.println("HLEN user:1                 -> " + j.hlen(h) + "  // 剩下的字段数");
        System.out.println("TYPE user:1                 -> " + j.type(h));
        System.out.println();
    }

    // ---------------------------------------------------------------- C List
    private static void sectionC(Jedis j) {
        R.section("--- C. List：有序、可重复、两头进出 ---");
        String l = R.k("list:tasks");
        System.out.println("RPUSH tasks a b c           -> " + j.rpush(l, "a", "b", "c") + "  // 返回长度");
        System.out.println("LRANGE 0 -1                 -> " + R.show(j.lrange(l, 0, -1)));
        System.out.println("LPUSH tasks d               -> " + j.lpush(l, "d") + "  // 从左边进");
        System.out.println("LRANGE 0 -1                 -> " + R.show(j.lrange(l, 0, -1)));
        System.out.println("LPOP tasks                  -> " + j.lpop(l));
        System.out.println("RPOP tasks                  -> " + j.rpop(l));
        System.out.println("LINDEX 0 / LINDEX -1        -> " + j.lindex(l, 0) + " / " + j.lindex(l, -1));
        System.out.println("LRANGE 0 -1                 -> " + R.show(j.lrange(l, 0, -1)) + "  // 剩下两个");
        System.out.println("LPOP / LPOP                 -> " + j.lpop(l) + " / " + j.lpop(l));
        System.out.println("空列表再 LPOP               -> " + j.lpop(l) + "  // null，不是报错");
        System.out.println("LLEN tasks                  -> " + j.llen(l));

        String lp = R.k("list:lp");
        j.lpush(lp, "1", "2", "3");
        System.out.println("LPUSH list:lp 1 2 3 后再 LRANGE 0 -1 -> " + R.show(j.lrange(lp, 0, -1)) + "  // 逐个插左边，顺序反过来");
        System.out.println("TYPE tasks                  -> " + j.type(l) + "  // 列表清空后键自动被删，TYPE 是 none");
        System.out.println();
    }

    // ---------------------------------------------------------------- D Set
    private static void sectionD(Jedis j) {
        R.section("--- D. Set：无序、去重，能直接算交并差 ---");
        String s1 = R.k("set:user:1:tags");
        String s2 = R.k("set:user:2:tags");
        System.out.println("SADD u1 a b c a             -> " + j.sadd(s1, "a", "b", "c", "a") + "  // 重复的 a 不算，返回实际新增 3");
        System.out.println("SMEMBERS u1（排序后）       -> " + R.showSorted(j.smembers(s1)));
        System.out.println("SISMEMBER u1 b              -> " + j.sismember(s1, "b"));
        System.out.println("SISMEMBER u1 z              -> " + j.sismember(s1, "z"));
        System.out.println("SCARD u1                    -> " + j.scard(s1) + "  // 基数");
        System.out.println("SADD u2 b c d               -> " + j.sadd(s2, "b", "c", "d"));
        System.out.println("SINTER u1 u2（交集）        -> " + R.showSorted(j.sinter(s1, s2)));
        System.out.println("SUNION u1 u2（并集）        -> " + R.showSorted(j.sunion(s1, s2)));
        System.out.println("SDIFF  u1 u2（差集）        -> " + R.showSorted(j.sdiff(s1, s2)) + "  // 只在 u1 里有的");
        System.out.println("SDIFF  u2 u1（反过来）      -> " + R.showSorted(j.sdiff(s2, s1)));
        System.out.println("SREM u1 a                   -> " + j.srem(s1, "a") + "  // 删 1 个成员");
        System.out.println("SMEMBERS u1（排序后）       -> " + R.showSorted(j.smembers(s1)));
        System.out.println("TYPE u1                     -> " + j.type(s1));
        System.out.println();
    }

    // ---------------------------------------------------------------- E ZSet
    private static void sectionE(Jedis j) {
        R.section("--- E. ZSet：每个成员带一个分数，按分数升序排 ---");
        String z = R.k("zset:rank");
        System.out.println("ZADD rank 100 alice 85 bob 92 carol -> "
                + j.zadd(z, Map.of("alice", 100.0, "bob", 85.0, "carol", 92.0)) + "  // 返回新增成员数");
        System.out.println("ZRANGE 0 -1 WITHSCORES      -> " + fmt(j.zrangeWithScores(z, 0, -1)));
        System.out.println("ZREVRANGE 0 -1 WITHSCORES   -> " + fmt(j.zrevrangeWithScores(z, 0, -1)));
        System.out.println("ZSCORE alice                -> " + j.zscore(z, "alice"));
        System.out.println("ZRANK alice                 -> " + j.zrank(z, "alice") + "  // 名次从 0 起，最低分排第 0");
        System.out.println("ZADD rank 88 alice          -> " + j.zadd(z, 88.0, "alice") + "  // 0 = 成员已在，只把分数 100 改成 88");
        System.out.println("ZSCORE alice                -> " + j.zscore(z, "alice"));
        System.out.println("ZRANGE 0 0                  -> " + R.show(j.zrange(z, 0, 0)) + "  // 取第 0 名（分数最低的）");
        System.out.println("ZINCRBY rank 10 bob         -> " + j.zincrby(z, 10.0, "bob") + "  // 85 -> 95，排名跟着变");
        System.out.println("ZRANGE 0 -1 WITHSCORES      -> " + fmt(j.zrangeWithScores(z, 0, -1)));
        System.out.println("ZRANGEBYSCORE 90 100        -> " + R.show(j.zrangeByScore(z, 90.0, 100.0)) + "  // 闭区间 [90, 100]");
        System.out.println("ZCOUNT 85 95                -> " + j.zcount(z, 85.0, 95.0));
        System.out.println("ZADD rank 85 dave           -> " + j.zadd(z, 85.0, "dave"));
        System.out.println("ZRANGE 0 -1 WITHSCORES      -> " + fmt(j.zrangeWithScores(z, 0, -1)));
        System.out.println("ZREM rank alice             -> " + j.zrem(z, "alice"));
        System.out.println("ZCARD rank                  -> " + j.zcard(z));
        System.out.println("TYPE rank                   -> " + j.type(z));
    }

    private static String fmt(List<Tuple> list) {
        List<String> parts = new ArrayList<>();
        for (Tuple t : list) {
            double s = t.getScore();
            String sc = (s == Math.rint(s)) ? String.valueOf((long) s) : String.valueOf(s);
            parts.add(t.getElement() + "=" + sc);
        }
        return parts.toString();
    }
}
