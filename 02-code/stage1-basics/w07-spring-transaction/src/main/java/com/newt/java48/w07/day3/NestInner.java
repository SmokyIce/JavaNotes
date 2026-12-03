package com.newt.java48.w07.day3;

import com.newt.java48.w07.day1.support.Db;
import com.newt.java48.w07.day1.support.Trace;
import com.newt.java48.w07.day3.support.SavepointMeter;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * 内层服务。方法体全都一样：读一次行数 → 插一行 → 视情况抛异常。
 *
 * <p>变的只有 {@code propagation} 一个属性 —— 这样「数据为什么留下 / 为什么没了」
 * 就只能由传播行为来解释，不会掺进别的原因。
 */
public class NestInner {

    private final DataSource ds;

    public NestInner(DataSource ds) {
        this.ds = ds;
    }

    /**
     * {@code NESTED}：在外层事务里打一个保存点。
     *
     * <p>它<b>不开新事务</b>、也不换连接，所以看得见外层那行还没提交的数据；
     * 但它自己滚的时候，只会滚回保存点，不会牵连外层。
     */
    @Transactional(propagation = Propagation.NESTED)
    public void nestedFail() {
        Connection c = DataSourceUtils.getConnection(ds);
        Trace.log("inner NESTED 进入    " + SavepointMeter.id(c)
                + "  自己看得到 " + rows(c) + " 行   <- 看得见外层未提交行");
        insert(c, 22, "inner-nested");
        Trace.log("inner 插入 id=22，然后抛异常（期望只丢这一行）");
        throw new IllegalStateException("内层 NESTED 失败");
    }

    /** 和上面同款，但不抛异常 —— 用来做「外层滚，内层白干」那一组。 */
    @Transactional(propagation = Propagation.NESTED)
    public void nestedOk() {
        Connection c = DataSourceUtils.getConnection(ds);
        Trace.log("inner NESTED 进入    " + SavepointMeter.id(c)
                + "  自己看得到 " + rows(c) + " 行");
        insert(c, 22, "inner-nested");
        Trace.log("inner 插入 id=22，方法即将返回 —— 返回时释放保存点，真正的提交在外层");
    }

    /** 同场景换 {@code REQUIRES_NEW}：换连接、独立事务，失败只影响自己。 */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void newFail() {
        Connection c = DataSourceUtils.getConnection(ds);
        Trace.log("inner REQUIRES_NEW   " + SavepointMeter.id(c)
                + "  自己看得到 " + rows(c) + " 行   <- 换了连接，看不到外层的");
        insert(c, 22, "inner-new");
        Trace.log("inner 插入 id=22，然后抛异常");
        throw new IllegalStateException("内层 REQUIRES_NEW 失败");
    }

    /** 同场景换 {@code REQUIRED}：加入外层，失败只能给外层挂 rollback-only。 */
    @Transactional(propagation = Propagation.REQUIRED)
    public void requiredFail() {
        Connection c = DataSourceUtils.getConnection(ds);
        Trace.log("inner REQUIRED 进入  " + SavepointMeter.id(c)
                + "  自己看得到 " + rows(c) + " 行");
        insert(c, 22, "inner-required");
        Trace.log("inner 插入 id=22，然后抛异常");
        throw new IllegalStateException("内层 REQUIRED 失败");
    }

    /** {@code MANDATORY}：要求「必须已经在一个事务里」，没有就直接拒绝，方法体一行都不执行。 */
    @Transactional(propagation = Propagation.MANDATORY)
    public void mandatory() {
        Connection c = DataSourceUtils.getConnection(ds);
        Trace.log("inner MANDATORY 方法体真的执行了  " + SavepointMeter.id(c));
        insert(c, 44, "inner-mandatory");
    }

    /** {@code NEVER}：要求「必须不在事务里」，有事务就拒绝，同样是进方法体之前就抛。 */
    @Transactional(propagation = Propagation.NEVER)
    public void never() {
        Connection c = DataSourceUtils.getConnection(ds);
        Trace.log("inner NEVER 方法体真的执行了  " + SavepointMeter.id(c));
        insert(c, 45, "inner-never");
    }

    /**
     * {@code NOT_SUPPORTED}：挂起外层事务，自己「不带事务」地跑。
     *
     * <p>注意它<b>不报错</b>（这一点和 MANDATORY / NEVER 不一样），
     * 但不带事务意味着这条连接是 autocommit=true —— 插进去当场就提交，外层再滚也带不走。
     */
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void notSupported() {
        Connection c = DataSourceUtils.getConnection(ds);
        Trace.log("inner NOT_SUPPORTED  " + SavepointMeter.id(c)
                + "  autocommit=" + autoCommit(c) + "   <- 没事务了");
        insert(c, 46, "inner-not-supported");
        Trace.log("inner 插入 id=46，此刻旁观者已经能看到（autocommit 直接提交）");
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

    private static boolean autoCommit(Connection c) {
        try {
            return c.getAutoCommit();
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }
}
