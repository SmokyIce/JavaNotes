package com.newt.java48.w07.day2.support;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Day 2 的脚手架：按指定隔离级别开一条「自己的连接」，外加几个读数和对齐的小工具。
 *
 * <p>为什么每条连接都要自己 {@code getConnection()}：隔离级别是<b>连接级</b>属性，
 * 不是事务属性。同一个 JVM 里两条连接就是两个独立的会话，
 * 各自看自己的快照 —— 这是「造出脏读 / 不可重复读 / 幻读」唯一的办法。
 *
 * <p>为什么 {@code open()} 里就 {@code setAutoCommit(false)}：实验要的是「事务没结束」这个状态。
 * autocommit 一开，每条语句自己就是一个事务，读两次之间事务早就结束了，什么现象都造不出来。
 */
public final class Iso {

    /** 1 · 读未提交：能看见别人没提交的东西。 */
    public static final int RU = Connection.TRANSACTION_READ_UNCOMMITTED;
    /** 2 · 读已提交：H2 的默认级别，也是大多数库的默认级别。 */
    public static final int RC = Connection.TRANSACTION_READ_COMMITTED;
    /** 4 · 可重复读：H2 用快照实现，事务里读多少次都是同一份。 */
    public static final int RR = Connection.TRANSACTION_REPEATABLE_READ;
    /** 8 · 串行化。 */
    public static final int SER = Connection.TRANSACTION_SERIALIZABLE;

    public static final int[] ALL = {RU, RC, RR, SER};

    private Iso() {
    }

    /** 新开一条连接，关掉自动提交，并把隔离级别设到这个级别。 */
    public static Connection open(int level) throws SQLException {
        Connection c = DriverManager.getConnection(com.newt.java48.w07.day1.support.Db.URL, "sa", "");
        c.setTransactionIsolation(level);
        c.setAutoCommit(false);
        return c;
    }

    public static String shortName(int level) {
        return switch (level) {
            case RU -> "RU";
            case RC -> "RC";
            case RR -> "RR";
            case 8 -> "SER";
            default -> "?" + level;
        };
    }

    public static String fullName(int level) {
        return switch (level) {
            case RU -> "READ_UNCOMMITTED";
            case RC -> "READ_COMMITTED";
            case RR -> "REPEATABLE_READ";
            case 8 -> "SERIALIZABLE";
            default -> "UNKNOWN(" + level + ")";
        };
    }

    // ---------------------------------------------------------------- 读

    public static int balance(Connection c, int id) throws SQLException {
        try (Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT balance FROM account WHERE id = " + id)) {
            return rs.next() ? rs.getInt(1) : -1;
        }
    }

    public static int sumBalance(Connection c) throws SQLException {
        try (Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT SUM(balance) FROM account")) {
            rs.next();
            return rs.getInt(1);
        }
    }

    /** 带条件的行数 —— 幻读必须用「范围」才测得出来，{@code COUNT(*)} 容易被当成特例。 */
    public static int countPoor(Connection c) throws SQLException {
        try (Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM account WHERE balance >= 100")) {
            rs.next();
            return rs.getInt(1);
        }
    }

    // ---------------------------------------------------------------- 写

    public static void exec(Connection c, String sql) throws SQLException {
        try (Statement s = c.createStatement()) {
            s.executeUpdate(sql);
        }
    }

    public static void reset() {
        com.newt.java48.w07.day1.support.Db.reset();
    }

    /** 把两行都改成同一个值 —— 写偏斜那段要「两行各 100」的初始状态。 */
    public static void resetTo(int... balances) {
        reset();
        try (Connection c = DriverManager.getConnection(com.newt.java48.w07.day1.support.Db.URL, "sa", "");
             Statement s = c.createStatement()) {
            for (int i = 0; i < balances.length; i++) {
                s.executeUpdate("UPDATE account SET balance = " + balances[i] + " WHERE id = " + (i + 1));
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    // ---------------------------------------------------------------- 排版

    /**
     * 按「显示宽度」补空格：中文占两格，{@code String.format("%-10s")} 只按字符数补，
     * 一列里有中文整张表就歪了。这一版 Day 1 踩过，今天不再踩。
     */
    public static String pad(String s, int width) {
        int w = displayWidth(s);
        if (w >= width) {
            return s;
        }
        return s + " ".repeat(width - w);
    }

    public static int displayWidth(String s) {
        int w = 0;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            w += (ch >= 0x2E80 && ch <= 0x9FFF) || (ch >= 0xFF00 && ch <= 0xFF60) ? 2 : 1;
        }
        return w;
    }
}
