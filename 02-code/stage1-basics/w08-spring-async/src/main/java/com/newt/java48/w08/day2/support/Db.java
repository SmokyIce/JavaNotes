package com.newt.java48.w08.day2.support;

import org.springframework.jdbc.datasource.DriverManagerDataSource;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * H2 内存库 + 一个「旁观者视角」的读法。
 *
 * <p>和 W07 那份 {@code Db} 的区别只有一个：库名换成 {@code asyncdb}，
 * 表换成 {@code orders(id, tag)} —— 本段不关心金额，只关心「哪一行在、哪一行不在」。
 *
 * <p>为什么读永远单开一条连接：{@link #ids()} 用 {@link DriverManagerDataSource} 新开连接，
 * 绕开当前线程绑定的那条，读到的永远<b>已经提交</b>的世界。
 * 这正是「子线程看不看得见外层未提交数据」这个问题的唯一正确问法 ——
 * 用 {@code DataSourceUtils.getConnection()} 会拿到自己那条，实验必然通过（W07 踩过）。
 */
public final class Db {

    /** {@code DB_CLOSE_DELAY=-1}：连接全关也不销毁，跨线程才能看到同一张表。 */
    public static final String URL = "jdbc:h2:mem:asyncdb;DB_CLOSE_DELAY=-1";

    private static final DataSource DS = new DriverManagerDataSource(URL, "sa", "");

    private Db() {
    }

    public static DataSource ds() {
        return DS;
    }

    /** 推翻重建：两行底数（1、2），每段实验之前都调一次 —— 上一段的数据不许替这一段付账。 */
    public static void reset() {
        try (Connection c = DS.getConnection(); Statement s = c.createStatement()) {
            s.execute("DROP TABLE IF EXISTS orders");
            s.execute("CREATE TABLE orders (id INT PRIMARY KEY, tag VARCHAR(48) NOT NULL)");
            s.execute("INSERT INTO orders VALUES (1, 'base-1'), (2, 'base-2')");
        }
        catch (SQLException e) {
            throw new IllegalStateException("建表失败", e);
        }
    }

    /** 往「指定连接」上写：提交与否交给调用方脚下的那个事务。 */
    public static void insertOn(Connection c, int id, String tag) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO orders VALUES (?, ?)")) {
            ps.setInt(1, id);
            ps.setString(2, tag);
            ps.executeUpdate();
        }
    }

    /** 自己开连接写：没有事务时每条 insert 立刻提交 —— 子线程里写库就是这条路。 */
    public static void insertNew(int id, String tag) {
        try (Connection c = DS.getConnection()) {
            insertOn(c, id, tag);
        }
        catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    /** 旁观者：已提交的 id 列表。 */
    public static List<Integer> ids() {
        List<Integer> out = new ArrayList<>();
        try (Connection c = DS.getConnection();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT id FROM orders ORDER BY id")) {
            while (rs.next()) {
                out.add(rs.getInt(1));
            }
            return out;
        }
        catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    /** 同一条连接上数行数 —— 用它才看得到「自己事务里还没提交的东西」。 */
    public static int countOn(Connection c) throws SQLException {
        try (Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM orders")) {
            rs.next();
            return rs.getInt(1);
        }
    }

    public static int count() {
        return ids().size();
    }
}
