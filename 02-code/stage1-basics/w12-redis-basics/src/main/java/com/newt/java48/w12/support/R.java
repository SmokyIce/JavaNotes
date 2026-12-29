package com.newt.java48.w12.support;

import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * W12 实验公用类：连哪台 Redis、清掉本次的键、统一排版。
 *
 * 本机环境（2026-12-29）：
 *   - 6379 是常驻实例，带密码（配置在 redis.windows-service.conf 里），实验不碰它；
 *   - 实验用自己另起的 6380：无密码、不落盘（--save "" --appendonly no），
 *     启动命令见工程 README。
 *   - 可用 -Dredis.host / -Dredis.port 覆盖。
 */
public final class R {
    public static final String HOST = System.getProperty("redis.host", "127.0.0.1");
    public static final int PORT = Integer.parseInt(System.getProperty("redis.port", "6380"));
    /** 本次实验所有键都带这个前缀，每段开始时按前缀清空，保证重跑读数一致。 */
    public static final String PREFIX = "w12:";

    private R() {
    }

    public static JedisPool pool() {
        return new JedisPool(HOST, PORT);
    }

    public static String k(String name) {
        return PREFIX + name;
    }

    /** 只删 w12: 开头的键，不动库里的其它数据。 */
    public static void clean(Jedis j) {
        Set<String> keys = j.keys(PREFIX + "*");
        if (!keys.isEmpty()) {
            j.del(keys.toArray(new String[0]));
        }
    }

    /** 按迭代顺序打印集合，例如 [a, b, c]。 */
    public static String show(Collection<?> c) {
        StringBuilder sb = new StringBuilder("[");
        int i = 0;
        for (Object o : c) {
            if (i++ > 0) {
                sb.append(", ");
            }
            sb.append(o);
        }
        return sb.append("]").toString();
    }

    /** Set / Hash 字段没有顺序，打印前先按字典序排，快照才稳定。 */
    public static String showSorted(Collection<String> c) {
        List<String> list = new ArrayList<>(c);
        Collections.sort(list);
        return show(list);
    }

    public static void section(String title) {
        System.out.println(title);
    }

    /** 执行一段会抛 Redis 错误的调用，只拿异常类名 + 原始报错，不中断后面的实验。 */
    public static String error(Runnable r) {
        try {
            r.run();
            return "(没有报错)";
        } catch (RuntimeException e) {
            return e.getClass().getSimpleName() + ": " + e.getMessage();
        }
    }

    /** 从 INFO 的文本里取一行，如 redis_version:5.0.14 -> 5.0.14。 */
    public static String infoLine(String info, String key) {
        for (String line : info.split("\r?\n")) {
            if (line.startsWith(key + ":")) {
                return line.substring(key.length() + 1).trim();
            }
        }
        return "?";
    }
}
