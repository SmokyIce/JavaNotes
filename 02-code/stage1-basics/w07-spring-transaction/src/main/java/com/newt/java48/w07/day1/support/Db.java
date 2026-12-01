package com.newt.java48.w07.day1.support;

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
 * <p>三个刻意的设计：
 *
 * <ol>
 *   <li><b>{@code DB_CLOSE_DELAY=-1}</b> —— 不加这一条，最后一条连接一关库就没了；
 *       加了它，内存库在整个 JVM 生命周期里都在，而 {@link DriverManagerDataSource}
 *       每次 {@code getConnection()} 都新开一条连接，正好用来演示「别人的事务我看不到」。</li>
 *   <li><b>{@link #count()} 用新连接读</b> —— 这是「旁观者」。它绕开了当前线程绑定的那条连接，
 *       所以读到的永远是<b>已经提交</b>的世界。要是用 {@code DataSourceUtils.getConnection()}，
 *       读到的就是自己事务里的脏数据，整个实验白做。</li>
 *   <li><b>{@link #reset()}</b> —— 每个 case 之前把表推翻重建，行数从 2 开始。
 *       并发 / 事务实验最常见的翻车就是「上一段留下的数据替这一段付账」。</li>
 * </ol>
 */
public final class Db {

    /** H2 内存库；{@code DB_CLOSE_DELAY=-1} = 连接全关也不销毁。 */
    public static final String URL = "jdbc:h2:mem:txdb;DB_CLOSE_DELAY=-1";

    private static final DataSource DS = new DriverManagerDataSource(URL, "sa", "");

    private Db() {
    }

    public static DataSource ds() {
        return DS;
    }

    /** 推翻重建：{@code account} 两行，alice / bob 各 1000。 */
    public static void reset() {
        try (Connection c = DS.getConnection(); Statement s = c.createStatement()) {
            s.execute("DROP TABLE IF EXISTS account");
            s.execute("CREATE TABLE account (id INT PRIMARY KEY, owner VARCHAR(32) NOT NULL, balance INT NOT NULL)");
            s.execute("INSERT INTO account VALUES (1, 'alice', 1000), (2, 'bob', 1000)");
        } catch (SQLException e) {
            throw new IllegalStateException("建表失败", e);
        }
    }

    /** 往指定连接上写一行 —— 提交与否交给外面那个事务。 */
    public static void insert(Connection c, int id, String owner, int balance) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO account VALUES (?, ?, ?)")) {
            ps.setInt(1, id);
            ps.setString(2, owner);
            ps.setInt(3, balance);
            ps.executeUpdate();
        }
    }

    /** 旁观者：新开一条连接数总行数（只看得到已提交的）。 */
    public static int count() {
        try (Connection c = DS.getConnection();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM account")) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    /** 旁观者：已提交的 id 列表。 */
    public static List<Integer> ids() {
        List<Integer> out = new ArrayList<>();
        try (Connection c = DS.getConnection();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT id FROM account ORDER BY id")) {
            while (rs.next()) {
                out.add(rs.getInt(1));
            }
            return out;
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    /** 同一个连接上数行数 —— 用它才看得到「自己事务里还没提交的东西」。 */
    public static int countOn(Connection c) throws SQLException {
        try (Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM account")) {
            rs.next();
            return rs.getInt(1);
        }
    }
}
