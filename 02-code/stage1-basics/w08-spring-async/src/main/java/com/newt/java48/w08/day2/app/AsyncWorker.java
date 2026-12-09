package com.newt.java48.w08.day2.app;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Future;

import com.newt.java48.w08.day1.support.Beat;
import com.newt.java48.w08.day2.support.ConnTag;
import com.newt.java48.w08.day2.support.Db;
import com.newt.java48.w08.day2.support.Reading;
import org.springframework.jdbc.datasource.ConnectionHolder;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.AsyncResult;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.sql.DataSource;

/**
 * 干活的线程（被测对象）。三件事各对应一种「接法」：
 *
 * <ol>
 *   <li>{@link #write} —— <b>没有任何事务注解</b>。别人在事务里把它扔过来，它就是裸跑；</li>
 *   <li>{@link #ownTx} —— 同一个方法上 {@code @Async} + {@code @Transactional}，看事务开在哪条线程；</li>
 *   <li>{@link #failVoid} / {@link #failFuture} / {@link #failTx} —— 异常往哪儿去（见 {@code AsyncErrors}）。</li>
 * </ol>
 *
 * <p>每个方法进来先抄四个读数（见 {@link Reading}）：线程名 / {@code isActualTransactionActive} /
 * 事务名 / 绑定的连接。只抄一个会误判 —— 比如 `active=true` 但连接不是同一条，那是「另一个事务」。
 *
 * <p>读数通过 {@code Future} 的返回值带回调用方，<b>不用 static 字段</b>：
 * 静态字段在并发下会被后一个任务覆盖，而且它是「谁跑都看得见」的，读数到底属于哪次调用就说不清了。
 */
@Component
public class AsyncWorker {

    private final DataSource ds;

    public AsyncWorker(DataSource ds) {
        this.ds = ds;
    }

    /**
     * 接法 A / B 的被调方：<b>没有事务注解</b>。
     *
     * <p>它在子线程里自己开一条连接写库 —— 自动提交，落地即生效。
     * 所以「外层回滚能不能把它带走」这个问题，答案是「带不走」，因为压根不在一个事务里。
     */
    @Async
    public Future<Reading> write(String tag, int id) {
        String bound = boundConn();
        List<Integer> before = Db.ids();

        String writeConn;
        try (Connection c = ds.getConnection()) {
            writeConn = ConnTag.of(c);
            Db.insertOn(c, id, tag);
        }
        catch (SQLException e) {
            throw new IllegalStateException(e);
        }

        Reading r = snapshot(bound, writeConn);
        System.out.println("    [异步 ] " + r.brief());
        System.out.printf("    [异步 ] 自己开 %s 写入 %d；写之前看到的 id=%s，写之后=%s%n",
                writeConn, id, before, Db.ids());
        return AsyncResult.forValue(r);
    }

    /**
     * 接法 C：<b>同一个方法</b>上既 {@code @Async} 又 {@code @Transactional}。
     *
     * <p>这里要回答的是「顺序问题」：到底是先把活扔到子线程、再在子线程里开事务，
     * 还是先在调用线程开事务、再把一个已经绑好连接的方法搬到子线程？
     * 前者事务是真的（{@code active=true}），后者子线程脚下什么都没有（{@code active=false}）。
     *
     * <p>判据不看文档，看电表 {@code begin} 那一行的线程名。
     */
    @Async
    @Transactional
    public Future<Reading> ownTx(String tag, int id) {
        Connection c = DataSourceUtils.getConnection(ds);
        int before;
        try {
            before = Db.countOn(c);
            Db.insertOn(c, id, tag);
        }
        catch (SQLException e) {
            throw new IllegalStateException(e);
        }

        Reading r = snapshot(ConnTag.of(c), ConnTag.of(c));
        System.out.println("    [异步 ] " + r.brief());
        System.out.printf("    [异步 ] 同一条连接上写入 %d：写之前 %d 行（看得到自己没提交的）%n", id, before);
        return AsyncResult.forValue(r);
    }

    /** 返回 void：异常没有任何通道回到调用方，只能由 {@code SimpleAsyncUncaughtExceptionHandler} 记一笔。 */
    @Async
    public void failVoid(int id, String tag, CountDownLatch done) {
        try {
            Db.insertNew(id, tag);
            System.out.printf("    [异步 ] 线程=%-8s void 方法体写入了 %d，随即抛异常%n", Beat.who(), id);
            throw new IllegalStateException("void 异步里炸了：" + tag);
        }
        finally {
            // 只为让调用方能继续 —— 它不是「异步完成」的证据，只是一个发令枪。
            done.countDown();
        }
    }

    /** 返回 Future：异常被塞进 Future，谁 {@code get()} 谁才收得到。 */
    @Async
    public Future<String> failFuture(String tag) {
        System.out.printf("    [异步 ] 线程=%-8s Future 方法体开始，随即抛异常%n", Beat.who());
        throw new IllegalStateException("Future 异步里炸了：" + tag);
    }

    /** 自己开事务 + 抛异常：异常没人接，但回滚照样发生在子线程里（见 {@code AsyncErrors} 的 E3）。 */
    @Async
    @Transactional
    public Future<String> failTx(int id, String tag) {
        Connection c = DataSourceUtils.getConnection(ds);
        try {
            Db.insertOn(c, id, tag);
        }
        catch (SQLException e) {
            throw new IllegalStateException(e);
        }
        System.out.printf("    [异步 ] 线程=%-8s 事务里写入 %d，随即抛异常%n", Beat.who(), id);
        throw new IllegalStateException("事务异步里炸了：" + tag);
    }

    private Reading snapshot(String bound, String writeConn) {
        return new Reading(Beat.who(),
                TransactionSynchronizationManager.isActualTransactionActive(),
                TransactionSynchronizationManager.getCurrentTransactionName(),
                bound, writeConn);
    }

    /** 把「当前线程绑了哪条连接」翻译成人能读的东西。 */
    private String boundConn() {
        Object bound = TransactionSynchronizationManager.getResource(ds);
        if (bound == null) {
            return "null";
        }
        return ConnTag.of(((ConnectionHolder) bound).getConnection());
    }
}
