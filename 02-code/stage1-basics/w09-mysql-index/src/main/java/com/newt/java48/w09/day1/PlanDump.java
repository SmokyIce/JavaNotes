package com.newt.java48.w09.day1;

import com.newt.java48.w09.support.Db;
import com.newt.java48.w09.support.Plan;

import java.sql.Connection;

/**
 * 取证用：把 {@code EXPLAIN ANALYZE} 的原始计划文本原样打出来。
 *
 * <p>前面三个入口打印的是「解析后的读数」，方便对照；这个入口不做任何加工，
 * 目的是让笔记里引用的 `scanCount` / `index sorted` 能在原文里找到出处。
 * 换 H2 小版本、换 MySQL 时，先跑这个对一遍。
 */
public class PlanDump {

    public static void main(String[] args) throws Exception {
        try (Connection c = Db.open("w09dump")) {
            Db.seed(c, 100_000);
            Db.index(c, "CREATE INDEX ix_uid ON t(uid)");
            Db.index(c, "CREATE INDEX ix_code ON t(code)");
            Db.index(c, "CREATE INDEX ix_abc ON t(a,b,cc)");

            dump(c, "1 全表扫", "SELECT * FROM t WHERE stat = 1");
            dump(c, "2 索引等值", "SELECT * FROM t WHERE uid = 42");
            dump(c, "3 索引范围", "SELECT * FROM t WHERE uid BETWEEN 40 AND 45");
            dump(c, "4 排序免排序", "SELECT * FROM t ORDER BY uid LIMIT 10");
            dump(c, "5 排序要排", "SELECT * FROM t ORDER BY stat LIMIT 10");
            dump(c, "6 低选择性", "SELECT * FROM t WHERE stat = 1 AND id > 0");
            dump(c, "7 函数包列", "SELECT * FROM t WHERE UPPER(code) = '42'");
            dump(c, "8 列参与运算", "SELECT * FROM t WHERE uid + 1 = 43");
            dump(c, "9 隐式类型转换", "SELECT * FROM t WHERE code = 42");
            dump(c, "10 隐式转换对照", "SELECT * FROM t WHERE code = '42'");
            dump(c, "11 LIKE 前缀", "SELECT * FROM t WHERE code LIKE '42%'");
            dump(c, "12 LIKE 通配", "SELECT * FROM t WHERE code LIKE '%42'");
            dump(c, "13 最左全列", "SELECT * FROM t WHERE a = 1 AND b = 1 AND cc = 1");
            dump(c, "14 最左跳列", "SELECT * FROM t WHERE a = 1 AND cc = 1");
            dump(c, "15 最左起点缺失", "SELECT * FROM t WHERE b = 1");
        }
    }

    private static void dump(Connection c, String label, String sql) throws Exception {
        Plan p = Db.explain(c, sql);
        System.out.println("---------- " + label);
        System.out.println("SQL: " + sql);
        System.out.println(p.raw);
    }
}
