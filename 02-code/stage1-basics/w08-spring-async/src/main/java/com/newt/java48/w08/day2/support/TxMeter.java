package com.newt.java48.w08.day2.support;

import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.support.DefaultTransactionStatus;

import javax.sql.DataSource;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 给真的 {@link DataSourceTransactionManager} 装一块电表 —— 这一次的重点是<b>线程名</b>。
 *
 * <p>「事务还在不在」这句话没有意义，得拆成三个能判定的问题：
 *
 * <ol>
 *   <li>进来的时候脚下有没有事务 —— {@code isActualTransactionActive()}，问的是<b>当前线程</b>的 ThreadLocal；</li>
 *   <li>连接绑在谁身上 —— {@code TransactionSynchronizationManager.getResource(ds)}；</li>
 *   <li>begin / commit 发生在<b>哪条线程</b> —— 电表每条记录都带线程名。</li>
 * </ol>
 *
 * <p>第三点是今天的核心：同一个方法上写 {@code @Async} + {@code @Transactional}，
 * 如果 begin 那行的线程名是 {@code async-1}，说明事务开在子线程里、是真的；
 * 如果还是 {@code main}，说明事务开在调用线程、子线程里只是个空壳。
 * 这个读数不靠推理，靠日志里的线程名。
 *
 * <p>计数点只能下移一层：{@code getTransaction}/{@code commit}/{@code rollback} 在
 * {@code AbstractPlatformTransactionManager} 里都是 <b>final</b>（W07 验证过），
 * 只能覆写 {@code do*} 系列。
 */
public class TxMeter extends DataSourceTransactionManager {

    private long t0 = System.nanoTime();
    private final List<String> timeline = new ArrayList<>();

    public int askCount;
    public int beginCount;
    public int commitCount;
    public int rollbackCount;
    public int suspendCount;

    /** 最近一次 begin / commit / rollback 发生在哪条线程 —— 今天全部结论都靠这三个字段。 */
    public String beginThread = "-";
    public String commitThread = "-";
    public String rollbackThread = "-";

    public TxMeter(DataSource dataSource) {
        super(dataSource);
    }

    /** 每段之前归零 —— 计数器不归零，后一段就替前一段付账。 */
    public void resetCounters() {
        askCount = beginCount = commitCount = rollbackCount = suspendCount = 0;
        beginThread = commitThread = rollbackThread = "-";
        timeline.clear();
        t0 = System.nanoTime();
    }

    public List<String> timeline() {
        return timeline;
    }

    public String summary() {
        return String.format(Locale.ROOT,
                "ask=%d begin=%d commit=%d rollback=%d suspend=%d",
                askCount, beginCount, commitCount, rollbackCount, suspendCount);
    }

    /** 只保留「哪条线程干了哪件事」——时间差在跨线程比较时没有意义，线程名才有。 */
    private void mark(String what) {
        timeline.add(String.format(Locale.ROOT, "%+8.2f ms  %-10s [%s]",
                (System.nanoTime() - t0) / 1_000_000.0, what, Thread.currentThread().getName()));
    }

    @Override
    protected Object doGetTransaction() {
        askCount++;
        return super.doGetTransaction();
    }

    @Override
    protected void doBegin(Object transaction, TransactionDefinition definition) throws TransactionException {
        beginCount++;
        beginThread = Thread.currentThread().getName();
        mark("begin#" + beginCount);
        super.doBegin(transaction, definition);
    }

    @Override
    protected void doCommit(DefaultTransactionStatus status) throws TransactionException {
        commitCount++;
        commitThread = Thread.currentThread().getName();
        mark("commit#" + commitCount);
        super.doCommit(status);
    }

    @Override
    protected void doRollback(DefaultTransactionStatus status) throws TransactionException {
        rollbackCount++;
        rollbackThread = Thread.currentThread().getName();
        mark("rollback#" + rollbackCount);
        super.doRollback(status);
    }

    @Override
    protected Object doSuspend(Object transaction) throws TransactionException {
        suspendCount++;
        mark("suspend#" + suspendCount);
        return super.doSuspend(transaction);
    }
}
