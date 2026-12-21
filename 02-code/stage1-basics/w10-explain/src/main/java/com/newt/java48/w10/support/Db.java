package com.newt.java48.w10.support;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import java.util.List;

/**
 * 一张表、一批数据、一个读数。
 *
 * <p>三个入口各开各的内存库（名字不同），互不污染 —— 上周栽过「静态计数器不归零」，
 * 这次干脆从库这一层就隔开。
 */
public final class Db {

    private Db() {
    }

    /** 建库：{@code mem:w10cost} 这种名字，进程内独立一份。 */
    public static Connection open(String name) throws SQLException {
        return DriverManager.getConnection("jdbc:h2:mem:" + name + ";DB_CLOSE_DELAY=-1", "sa", "");
    }

    /**
     * 建表 + 灌 {@code rows} 行。列含义决定了后面每个数字能不能对上：
     * <pre>
     *   uid   = i % 1000  -&gt; 每个值 100 行（100000 行时）
     *   stat  = i % 3     -&gt; 每个值约 33334 行，低选择性
     *   code  = "i"       -&gt; 字符串，用来试 LIKE 和隐式转换
     *   a     = i % 100        -&gt; 每个值 1000 行
     *   b     = (i/100) % 10   -&gt; 与 a 无关（这点很重要：早先写成 i%10，被 a 完全决定，
     *                              结果 a=1 的行 b 恒等于 1，多写一个条件扫描数不变，白测一轮）
     *   cc    = (i/1000) % 100 -&gt; 与 a、b 都无关
     * </pre>
     * 复合索引 (a,b,cc) 上，a / a+b / a+b+cc 三档的扫描数正好各差一个数量级。
     */
    public static void seed(Connection c, int rows) throws SQLException {
        try (Statement s = c.createStatement()) {
            s.execute("CREATE TABLE t("
                    + "id INT PRIMARY KEY,"
                    + "uid INT,"
                    + "stat INT,"
                    + "code VARCHAR(20),"
                    + "a INT,"
                    + "b INT,"
                    + "cc INT)");
        }
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO t VALUES(?,?,?,?,?,?,?)")) {
            for (int i = 1; i <= rows; i++) {
                ps.setInt(1, i);
                ps.setInt(2, i % 1000);
                ps.setInt(3, i % 3);
                ps.setString(4, String.valueOf(i));
                ps.setInt(5, i % 100);
                ps.setInt(6, (i / 100) % 10);
                ps.setInt(7, (i / 1000) % 100);
                ps.addBatch();
            }
            ps.executeBatch();
        }
        try (Statement s = c.createStatement()) {
            s.execute("ANALYZE");
        }
    }

    public static void index(Connection c, String ddl) throws SQLException {
        try (Statement s = c.createStatement()) {
            s.execute(ddl);
            s.execute("ANALYZE");
        }
    }

    /** 跑一条 {@code EXPLAIN ANALYZE} 并把计划解析成读数。 */
    public static Plan explain(Connection c, String sql) throws SQLException {
        StringBuilder raw = new StringBuilder();
        try (Statement s = c.createStatement();
             ResultSet r = s.executeQuery("EXPLAIN ANALYZE " + sql)) {
            while (r.next()) {
                raw.append(r.getString(1)).append('\n');
            }
        }
        String text = raw.toString();
        String node = "-";
        long scan = -1;
        int i = text.indexOf("/* ");
        while (i >= 0) {
            int j = text.indexOf("*/", i);
            String inner = text.substring(i + 3, j).replace("\n", " ").trim();
            inner = inner.replaceAll("\\s{2,}", " ");
            if (inner.startsWith("scanCount:")) {
                scan = Long.parseLong(inner.substring("scanCount:".length()).trim());
            } else if (node.equals("-")) {
                node = inner;
            }
            i = text.indexOf("/* ", j);
        }
        if (node.startsWith("PUBLIC.")) {
            node = node.substring("PUBLIC.".length());
        }
        return new Plan(node, scan,
                text.contains("index sorted"),
                text.contains("direct lookup"),
                text);
    }

    /** 跑一次查询并数一下真正返回了几行 —— 用来对照「扫了多少」和「命中多少」。 */
    public static int rows(Connection c, String sql) throws SQLException {
        int n = 0;
        try (Statement s = c.createStatement(); ResultSet r = s.executeQuery(sql)) {
            while (r.next()) n++;
        }
        return n;
    }

    // ---------------- 输出排版 ----------------

    /** 按显示宽度补空格（中文占两格）。标签尽量用 ASCII，省得整列被推歪。 */
    public static String pad(String s, int width) {
        int w = 0;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            w += (ch >= 0x2E80) ? 2 : 1;
        }
        StringBuilder sb = new StringBuilder(s);
        for (int i = w; i < width; i++) sb.append(' ');
        return sb.toString();
    }

    public static void title(String t) {
        System.out.println();
        System.out.println("== " + t);
    }

    public static void note(String t) {
        System.out.println("   " + t);
    }

    /** 一张五列表：场景 / 访问路径 / 扫描行数 / 命中行数 / 备注。 */
    public static void table(List<String[]> rows) {
        table(new String[]{"case", "access path", "scanned", "matched", "extra"}, rows);
    }

    /** 任意列数的表：head 是表头，rows 每行一个数组。 */
    public static void table(String[] head, List<String[]> rows) {
        int[] w = new int[head.length];
        for (int i = 0; i < head.length; i++) {
            w[i] = displayWidth(head[i]);
        }
        for (String[] r : rows) {
            for (int i = 0; i < r.length && i < w.length; i++) {
                w[i] = Math.max(w[i], displayWidth(r[i]));
            }
        }

        System.out.println(row(head, w));
        StringBuilder sep = new StringBuilder("   ");
        for (int i = 0; i < head.length; i++) sep.append("-".repeat(w[i] + 2));
        System.out.println(sep.toString());
        for (String[] r : rows) System.out.println(row(r, w));
    }

    private static String row(String[] cells, int[] w) {
        StringBuilder sb = new StringBuilder("   ");
        for (int i = 0; i < w.length; i++) {
            sb.append(pad(i < cells.length ? cells[i] : "", w[i])).append("  ");
        }
        return sb.toString().stripTrailing();
    }

    private static int displayWidth(String s) {
        int w = 0;
        for (int i = 0; i < s.length(); i++) {
            w += (s.charAt(i) >= 0x2E80) ? 2 : 1;
        }
        return w;
    }
}
