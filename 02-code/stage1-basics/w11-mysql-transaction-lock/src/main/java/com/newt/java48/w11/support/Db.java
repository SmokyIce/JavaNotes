package com.newt.java48.w11.support;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import java.util.List;

/**
 * W11 的事务实验底座。
 *
 * <p>和 W09/W10「一张表 + 一批数据 + 一个读数」不同，这一周每条实验要开<b>两条连接</b>
 * 模拟两个会话：所以每个实验一个独立的内存库（名字不同），互不污染；
 * 需要「旁观者」读数时另开一条 autocommit 的连接，绝不复用事务里那条（W07 栽过）。
 */
public final class Db {

    private Db() {
    }

    /** 开一个独立内存库（H2 重启进程即失，库名区分每一段）。 */
    public static Connection open(String name) throws SQLException {
        return DriverManager.getConnection("jdbc:h2:mem:" + name + ";DB_CLOSE_DELAY=-1", "sa", "");
    }

    /** 开连接并设隔离级别（参数用 {@link java.sql.Connection} 的常量）。 */
    public static Connection open(String name, int level) throws SQLException {
        Connection c = open(name);
        c.setTransactionIsolation(level);
        return c;
    }

    /** 还原「账户表」：id / owner / balance 两行，各 1000。 */
    public static void seedAccount(Connection c) throws SQLException {
        seedAccount(c, "account", 1000, 1000);
    }

    public static void seedAccount(Connection c, String table, int a, int b) throws SQLException {
        try (Statement s = c.createStatement()) {
            s.execute("DROP TABLE IF EXISTS " + table);
            s.execute("CREATE TABLE " + table + "("
                    + "id INT PRIMARY KEY,"
                    + "owner VARCHAR(20),"
                    + "balance INT NOT NULL,"
                    + "CHECK (balance >= 0))");
            s.execute("INSERT INTO " + table + " VALUES (1, 'alice', " + a + ")");
            s.execute("INSERT INTO " + table + " VALUES (2, 'bob', " + b + ")");
        }
    }

    public static void exec(Connection c, String sql) throws SQLException {
        try (Statement s = c.createStatement()) {
            s.execute(sql);
        }
    }

    public static void exec(Connection c, String... sqls) throws SQLException {
        for (String sql : sqls) {
            exec(c, sql);
        }
    }

    /** 单值查询：拿第一行第一列的 int。 */
    public static int int1(Connection c, String sql) throws SQLException {
        try (Statement s = c.createStatement(); ResultSet r = s.executeQuery(sql)) {
            if (!r.next()) {
                throw new IllegalStateException("没有结果行：" + sql);
            }
            return r.getInt(1);
        }
    }

    /** 查询返回几行。 */
    public static int count(Connection c, String sql) throws SQLException {
        int n = 0;
        try (Statement s = c.createStatement(); ResultSet r = s.executeQuery(sql)) {
            while (r.next()) {
                n++;
            }
        }
        return n;
    }

    /** 一条带参数的查询：{@code SELECT balance FROM account WHERE id = ?}。 */
    public static int int1(Connection c, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet r = ps.executeQuery()) {
                if (!r.next()) {
                    throw new IllegalStateException("没有结果行：" + sql);
                }
                return r.getInt(1);
            }
        }
    }

    /** 把异常压成一行：错误码 + 首行文案（H2 的 message 常带 Details）。 */
    public static String err(SQLException e) {
        String m = e.getMessage() == null ? "" : e.getMessage();
        int cut = m.indexOf(" Details:");
        if (cut > 0) {
            m = m.substring(0, cut);
        }
        m = m.replace('\n', ' ').replace('\r', ' ').trim();
        int cut2 = m.indexOf("; SQL statement:");
        if (cut2 > 0) {
            m = m.substring(0, cut2);
        }
        return "[SQLException " + e.getErrorCode() + " / SQLState " + e.getSQLState() + "] " + m;
    }

    // ---------------- 输出排版（与 W09/W10 一致） ----------------

    /** 按显示宽度补空格（中文占两格）。标签尽量用 ASCII，省得整列被推歪。 */
    public static String pad(String s, int width) {
        int w = 0;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            w += (ch >= 0x2E80) ? 2 : 1;
        }
        StringBuilder sb = new StringBuilder(s);
        for (int i = w; i < width; i++) {
            sb.append(' ');
        }
        return sb.toString();
    }

    public static void title(String t) {
        System.out.println();
        System.out.println("== " + t);
    }

    public static void note(String t) {
        System.out.println("   " + t);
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
        for (int i = 0; i < head.length; i++) {
            sep.append("-".repeat(w[i] + 2));
        }
        System.out.println(sep);
        for (String[] r : rows) {
            System.out.println(row(r, w));
        }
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
