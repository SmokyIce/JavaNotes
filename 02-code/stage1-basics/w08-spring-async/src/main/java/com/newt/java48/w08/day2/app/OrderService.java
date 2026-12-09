package com.newt.java48.w08.day2.app;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import com.newt.java48.w08.day1.support.Beat;
import com.newt.java48.w08.day2.support.ConnTag;
import com.newt.java48.w08.day2.support.Db;
import com.newt.java48.w08.day2.support.Reading;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.sql.DataSource;

/**
 * 发起方（有事务的那一侧）。三个方法对应三种「把活交出去」的时机：
 *
 * <table border="1">
 *   <caption>三种接法</caption>
 *   <tr><th>方法</th><th>什么时候发</th><th>发出时外层事务的状态</th></tr>
 *   <tr><td>{@link #placeThenAsync}</td><td>事务中间</td><td>未提交，随时可能回滚</td></tr>
 *   <tr><td>{@link #placeThenAfterCommit}</td><td>{@code afterCommit} 回调里</td><td>已经提交，只可能成功</td></tr>
 *   <tr><td>{@link #callOwnTx}</td><td>调用方本来没有事务</td><td>事务只能由被调方自己开</td></tr>
 * </table>
 *
 * <p>为什么要分成三个方法而不是一个带开关的：一个方法只改一个变量，
 * 读数才能归因到那一个变量上（W07 的教训 —— 底座带一点杂质，差异就归不到想验的原因上）。
 *
 * <p>为什么读数用 {@link AtomicReference} 带出来而不是实例字段：
 * 这个类会被 CGLIB 代理，代理壳是 Objenesis 造的，通过代理引用读实例字段读到的是壳自己的 null
 * （W07 的 {@code auditReadField} 已经栽过一次）。参数传进去，谁写的、谁读的都说得清。
 */
@Component
public class OrderService {

    private final DataSource ds;
    private final AsyncWorker worker;

    public OrderService(DataSource ds, AsyncWorker worker) {
        this.ds = ds;
        this.worker = worker;
    }

    /**
     * 接法 A：事务中间发异步，等它跑完，然后外层失败。
     *
     * <p>「等它跑完」是刻意的：不等的话，外层 rollback 和子线程 insert 谁先谁后说不清，
     * 结论就成了「碰运气」。等完了再抛，顺序是确定的：子线程先提交，外层后回滚。
     */
    @Transactional
    public void placeThenAsync(String tag, int outerId, int asyncId, AtomicReference<Reading> sink) throws Exception {
        Connection c = DataSourceUtils.getConnection(ds);
        System.out.printf("    [外层 ] 线程=%-8s active=%-5s 事务名=%-46s 连接=%s%n",
                Beat.who(), TransactionSynchronizationManager.isActualTransactionActive(),
                TransactionSynchronizationManager.getCurrentTransactionName(), ConnTag.of(c));
        insert(c, outerId, tag + "-outer");
        System.out.printf("    [外层 ] 写入 %d（未提交）；本连接能看到 %d 行%n", outerId, Db.countOn(c));

        Future<Reading> f = worker.write(tag, asyncId);
        Reading r = f.get(5, TimeUnit.SECONDS);
        sink.set(r);
        System.out.printf("    [外层 ] 异步回来（线程=%s），active 仍是 %s%n",
                r.thread(), TransactionSynchronizationManager.isActualTransactionActive());
        throw new IllegalStateException("外层失败 → 整单回滚");
    }

    /**
     * 接法 B：提交之后再发。
     *
     * <p>{@code afterCommit} 是「已经落库、不可能再回滚」的那个点 —— 也是发消息、发异步任务的正经位置。
     * 在这个回调里读库，能看到自己刚写的那行，因为事务已经提交了。
     */
    @Transactional
    public void placeThenAfterCommit(String tag, int outerId, int asyncId, AtomicReference<Reading> sink) throws Exception {
        Connection c = DataSourceUtils.getConnection(ds);
        System.out.printf("    [外层 ] 线程=%-8s active=%-5s 连接=%s%n",
                Beat.who(), TransactionSynchronizationManager.isActualTransactionActive(), ConnTag.of(c));
        insert(c, outerId, tag + "-outer");
        System.out.println("    [外层 ] 写入 " + outerId + "，注册 afterCommit 回调（此刻还没提交）");

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                System.out.printf("    [提交后] 线程=%-8s active=%-5s 已提交的 id=%s%n",
                        Beat.who(), TransactionSynchronizationManager.isActualTransactionActive(), Db.ids());
                try {
                    Reading r = worker.write(tag + "-after", asyncId).get(5, TimeUnit.SECONDS);
                    sink.set(r);
                    System.out.printf("    [提交后] 异步回来（线程=%s）%n", r.thread());
                }
                catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            }
        });
    }

    /** 接法 C 的调用点：调用线程本身没有事务，事务只能由被调方自己开。 */
    public void callOwnTx(String tag, int id, AtomicReference<Reading> sink) throws Exception {
        System.out.printf("    [调用 ] 线程=%-8s active=%-5s（调用方本来就没事务）%n",
                Beat.who(), TransactionSynchronizationManager.isActualTransactionActive());
        Reading r = worker.ownTx(tag, id).get(5, TimeUnit.SECONDS);
        sink.set(r);
        System.out.printf("    [调用 ] 异步回来（线程=%s），现在 id=%s%n", r.thread(), Db.ids());
    }

    private void insert(Connection c, int id, String tag) {
        try {
            Db.insertOn(c, id, tag);
        }
        catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }
}
