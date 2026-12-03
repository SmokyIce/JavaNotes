package com.newt.java48.w07.day3.support;

import com.newt.java48.w07.day1.support.Trace;

import javax.sql.DataSource;
import java.io.PrintWriter;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Savepoint;
import java.sql.SQLFeatureNotSupportedException;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.logging.Logger;

/**
 * 在 JDBC 这一层装第二块电表。
 *
 * <p>为什么 {@code CountingTxManager} 不够用：{@code NESTED} 的全部动作都在<b>连接上</b>，
 * 事务管理器一个方法都不多调 ——
 *
 * <pre>
 *   外层 begin 1 次，内层什么都不开（不打 begin）
 *   内层「回滚」也不是 doRollback，而是 Connection.rollback(savepoint)
 *   内层「提交」也不是 doCommit，而是 Connection.releaseSavepoint()
 * </pre>
 *
 * <p>所以如果只看管理器，{@code NESTED} 和「什么都没发生」长得一模一样。
 * 想看见 savepoint，只能往下钻一层：把 {@link DataSource} 包起来，
 * 给每条连接套一个动态代理，数 {@code setSavepoint} / {@code releaseSavepoint} /
 * {@code rollback(Savepoint)} 各被调了几次。
 *
 * <p>顺带解决了另一个问题：<b>连接身份</b>。{@code identityHashCode} 每次运行都变，
 * 抄进笔记就不能当证据；这里给每条物理连接发一个递增编号（{@code conn#1}、{@code conn#2}），
 * 一次运行的对照关系稳定，读者也能一眼看出「换没换连接」。
 */
public final class SavepointMeter implements DataSource {

    /** 代理对象 -> 编号。每次 {@link #reset()} 清空，保证每个 case 都从 conn#1 开始数。 */
    private static final IdentityHashMap<Connection, Integer> IDS = new IdentityHashMap<>();
    private static int seq;

    private final DataSource target;

    public int setSavepointCount;
    public int releaseCount;
    public int rollbackToSavepointCount;
    public int commitCount;
    public int rollbackCount;

    public SavepointMeter(DataSource target) {
        this.target = target;
    }

    /** 连接的可读身份。注意这里传进来的必须是本类发出去的代理，不是物理连接。 */
    public static String id(Connection c) {
        Integer n = IDS.get(c);
        return n == null ? "conn#?" : "conn#" + n;
    }

    /** 每个 case 之前归零 —— 计数器不归零，后一段就替前一段付账。 */
    public void reset() {
        IDS.clear();
        seq = 0;
        setSavepointCount = releaseCount = rollbackToSavepointCount = commitCount = rollbackCount = 0;
    }

    public String summary() {
        return String.format(Locale.ROOT,
                "setSavepoint=%d release=%d rollback(sp)=%d commit=%d rollback()=%d",
                setSavepointCount, releaseCount, rollbackToSavepointCount, commitCount, rollbackCount);
    }

    /** 写进 {@link Trace} 那条统一时间线 —— 两套时钟混着看会出现「回滚之后才 catch」的假象。 */
    private void mark(String what) {
        Trace.log("[jdbc] " + what);
    }

    // ------------------------------------------------------------------ 代理

    @Override
    public Connection getConnection() throws SQLException {
        return wrap(target.getConnection());
    }

    @Override
    public Connection getConnection(String username, String password) throws SQLException {
        return wrap(target.getConnection(username, password));
    }

    private Connection wrap(Connection raw) {
        final int id = ++seq;
        String name = "conn#" + id;
        Connection proxy = (Connection) Proxy.newProxyInstance(
                SavepointMeter.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (p, method, args) -> {
                    switch (method.getName()) {
                        case "setSavepoint" -> {
                            setSavepointCount++;
                            // Spring 打的是「命名保存点」：ConnectionHolder:185 用 SAVEPOINT_<n>
                            String sp = (args != null && args.length == 1 && args[0] instanceof String)
                                    ? "(" + args[0] + ")" : "(unnamed)";
                            mark("setSavepoint      " + name + "  " + sp);
                        }
                        case "releaseSavepoint" -> {
                            releaseCount++;
                            mark("releaseSavepoint  " + name);
                        }
                        case "commit" -> {
                            commitCount++;
                            mark("commit            " + name);
                        }
                        case "rollback" -> {
                            if (args != null && args.length == 1 && args[0] instanceof Savepoint) {
                                rollbackToSavepointCount++;
                                mark("rollback(sp)      " + name);
                            } else {
                                rollbackCount++;
                                mark("rollback()        " + name);
                            }
                        }
                        case "equals" -> {
                            return p == args[0];
                        }
                        case "hashCode" -> {
                            return System.identityHashCode(p);
                        }
                        case "toString" -> {
                            return name + " -> " + raw;
                        }
                        default -> {
                            // 其余方法原样转发
                        }
                    }
                    try {
                        return method.invoke(raw, args);
                    } catch (InvocationTargetException e) {
                        throw e.getCause();
                    }
                });
        IDS.put(proxy, id);
        return proxy;
    }

    // ------------------------------------------------------------------ DataSource 的其余方法，全转发

    @Override
    public PrintWriter getLogWriter() throws SQLException {
        return target.getLogWriter();
    }

    @Override
    public void setLogWriter(PrintWriter out) throws SQLException {
        target.setLogWriter(out);
    }

    @Override
    public void setLoginTimeout(int seconds) throws SQLException {
        target.setLoginTimeout(seconds);
    }

    @Override
    public int getLoginTimeout() throws SQLException {
        return target.getLoginTimeout();
    }

    @Override
    public Logger getParentLogger() throws SQLFeatureNotSupportedException {
        return target.getParentLogger();
    }

    @Override
    public <T> T unwrap(Class<T> iface) throws SQLException {
        return target.unwrap(iface);
    }

    @Override
    public boolean isWrapperFor(Class<?> iface) throws SQLException {
        return target.isWrapperFor(iface);
    }
}
