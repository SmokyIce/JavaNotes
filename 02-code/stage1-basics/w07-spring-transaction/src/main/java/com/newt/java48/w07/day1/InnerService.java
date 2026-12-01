package com.newt.java48.w07.day1;

import com.newt.java48.w07.day1.support.Db;
import com.newt.java48.w07.day1.support.Trace;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * 内层服务。注意它<b>没有接口</b> —— 所以 Spring 自动走 CGLIB（无接口就只能是子类代理），
 * 这也是真实项目里 Service 类的常态。
 *
 * <p>三个方法唯一的区别就是 {@code propagation} 那一个属性。
 */
public class InnerService {

    private final DataSource ds;

    public InnerService(DataSource ds) {
        this.ds = ds;
    }

    /** 默认传播行为 = {@code REQUIRED}：有事务就加入，没有就自己开一个。 */
    @Transactional
    public void doRequired() {
        Connection c = DataSourceUtils.getConnection(ds);
        Trace.log("  inner 进入 REQUIRED      conn@" + System.identityHashCode(c)
                + "  自己看得到 " + rows(c) + " 行");
    }

    /**
     * {@code REQUIRES_NEW}：<b>挂起</b>外层事务，自己另开一个、自己提交。
     *
     * <p>「另开一个」的物理含义就一条：<b>换了一条连接</b>。
     * 换了连接，就一定看不到外层还没提交的那行 —— 这是下面那个行数想证明的事。
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void doNew() {
        Connection c = DataSourceUtils.getConnection(ds);
        Trace.log("  inner 进入 REQUIRES_NEW  conn@" + System.identityHashCode(c)
                + "  自己看得到 " + rows(c) + " 行   <- 看不到外层的未提交行");
        insert(c, 22, "inner-committed");
        Trace.log("  inner 插入 id=22，方法返回时自己提交");
    }

    /** 内层炸：因为是「加入」而不是「新开」，它只能给外层挂一个 rollback-only 标记。 */
    @Transactional
    public void failInside() {
        Connection c = DataSourceUtils.getConnection(ds);
        Trace.log("  inner 进入 REQUIRED（本次必炸）conn@" + System.identityHashCode(c));
        insert(c, 33, "inner-fail");
        throw new IllegalStateException("内层失败");
    }

    private void insert(Connection c, int id, String tag) {
        try {
            Db.insert(c, id, tag, 100);
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    private static int rows(Connection c) {
        try {
            return Db.countOn(c);
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }
}
