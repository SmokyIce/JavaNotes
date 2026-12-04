package com.newt.java48.w07.day4.support;

import org.springframework.jdbc.datasource.DelegatingDataSource;

import javax.sql.DataSource;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 数一数「Spring 有没有真的往连接上下发 {@code setReadOnly}」。
 *
 * <p>为什么需要这块表：{@code @Transactional(readOnly = true)} 之后，我在方法里读
 * {@code conn.isReadOnly()} 得到 {@code false}。这有两种可能 ——
 * <b>Spring 没下发</b>，或者<b>下发了但驱动不认</b>。光看 {@code isReadOnly()} 分不出来。
 *
 * <p>所以这里包一层连接，只数 {@code setReadOnly} 这个方法被调了几次。
 * 计 1 次但 {@code isReadOnly()} 仍是 false，就说明指令发出去了、是数据库那边没接。
 *
 * <p>用 {@link DelegatingDataSource} 而不是自己实现 {@code DataSource}：后者要写六个方法，
 * 而且以后 Spring 加接口又要跟着改。委托的套路只覆写 {@code getConnection} 两处。
 */
public class RoMeter extends DelegatingDataSource {

    public final AtomicInteger setReadOnlyCount = new AtomicInteger();
    public final AtomicInteger setAutoCommitCount = new AtomicInteger();

    /** 调用序列，带实参 —— 只说「调了 2 次」看不出是先设 true 还是先设 false。 */
    private final List<String> calls = new ArrayList<>();

    public RoMeter(DataSource target) {
        super(target);
    }

    @Override
    public Connection getConnection() throws SQLException {
        return wrap(super.getConnection());
    }

    @Override
    public Connection getConnection(String username, String password) throws SQLException {
        return wrap(super.getConnection(username, password));
    }

    public void reset() {
        setReadOnlyCount.set(0);
        setAutoCommitCount.set(0);
        calls.clear();
    }

    /**
     * 包一层动态代理，只做「记账 + 转发」。
     *
     * <p>注意 {@code InvocationTargetException} 要拆包再抛：不然业务代码看到的异常会从
     * {@code SQLException} 变成反射包装，{@code catch (SQLException)} 就接不到了。
     */
    private Connection wrap(Connection real) {
        return (Connection) Proxy.newProxyInstance(
                RoMeter.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, args) -> {
                    if ("setReadOnly".equals(method.getName())) {
                        setReadOnlyCount.incrementAndGet();
                        calls.add("setReadOnly(" + args[0] + ")");
                    } else if ("setAutoCommit".equals(method.getName())) {
                        setAutoCommitCount.incrementAndGet();
                        calls.add("setAutoCommit(" + args[0] + ")");
                    }
                    try {
                        return method.invoke(real, args);
                    } catch (InvocationTargetException e) {
                        throw e.getTargetException();
                    }
                });
    }

    public String summary() {
        return "setReadOnly=" + setReadOnlyCount.get()
                + " setAutoCommit=" + setAutoCommitCount.get()
                + "  序列=" + calls;
    }
}
