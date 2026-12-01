package com.newt.java48.w07.day1;

import com.newt.java48.w07.day1.support.Db;
import com.newt.java48.w07.day1.support.Trace;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 外层服务：一律 {@code @Transactional}（默认 REQUIRED），一律在最后失败。
 *
 * <p>「最后失败」是刻意的 —— 外层的失败是观察内层是否被牵连的<b>唯一变量</b>。
 * 三个方法只差一件事：内层用哪种传播、以及外层有没有把异常吞掉。
 */
public class OuterService {

    private static final AtomicInteger seq = new AtomicInteger(300);

    private final DataSource ds;
    private final InnerService inner;

    public OuterService(DataSource ds, InnerService inner) {
        this.ds = ds;
        this.inner = inner;
    }

    /** P1：内层 REQUIRED（加入）—— 外层回滚，内层那行也没了。 */
    @Transactional
    public void outRequired() {
        Connection c = DataSourceUtils.getConnection(ds);
        Trace.log("outer 进入 REQUIRED      conn@" + System.identityHashCode(c));
        insert(c, 11, "outer-p1");
        Trace.log("outer 插入 id=11（未提交），然后调 inner.doRequired()");
        inner.doRequired();
        Trace.log("outer 从 inner 返回，事务仍然活跃 = "
                + org.springframework.transaction.support.TransactionSynchronizationManager
                .isActualTransactionActive());
        throw new IllegalStateException("外层失败 -> 整体回滚");
    }

    /** P2：内层 REQUIRES_NEW（新开）—— 内层自己提交了，外层回滚也带不走它。 */
    @Transactional
    public void outNew() {
        Connection c = DataSourceUtils.getConnection(ds);
        Trace.log("outer 进入 REQUIRED  conn@" + System.identityHashCode(c));
        insert(c, 21, "outer-p2");
        Trace.log("outer 插入 id=21（未提交），然后调 inner.doNew()");
        inner.doNew();
        Trace.log("outer 回到外层（被 resume 回来），仍然活跃 = "
                + org.springframework.transaction.support.TransactionSynchronizationManager
                .isActualTransactionActive());
        throw new IllegalStateException("外层失败 -> 只回滚外层");
    }

    /**
     * P3：内层 REQUIRED 炸了，外层把它 catch 住继续干 —— 结果整个事务还是回不去。
     *
     * <p>这是线上最常见、最难理解的一种「我明明 catch 了」。
     */
    @Transactional
    public void outCatchInner() {
        Connection c = DataSourceUtils.getConnection(ds);
        Trace.log("outer 进入 REQUIRED  conn@" + System.identityHashCode(c));
        insert(c, 31, "outer-p3-before");
        Trace.log("outer 插入 id=31");
        try {
            inner.failInside();
        } catch (IllegalStateException e) {
            Trace.log("outer catch 住内层异常：" + e.getMessage() + " —— 以为可以继续");
        }
        insert(c, 32, "outer-p3-after");
        Trace.log("outer 又插入 id=32，正常返回（不抛任何异常）");
    }

    private void insert(Connection c, int id, String tag) {
        try {
            Db.insert(c, id, tag, 100);
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }
}
