package com.newt.java48.w07.day1.support;

import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.support.DefaultTransactionStatus;

import javax.sql.DataSource;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 给真的 {@link DataSourceTransactionManager} 装一个「电表」。
 *
 * <p>为什么要自己数而不是听 Spring 说：事务这种事，输出里写「已回滚」永远是自述。
 * 只有拿到<b>物理动作的次数</b>才算证据。
 *
 * <p><b>第一课：能覆写的地方比想象中少。</b>{@code getTransaction} / {@code commit} / {@code rollback}
 * 三个对外方法在 {@code AbstractPlatformTransactionManager} 里都是 <b>final</b> ——
 * 直接覆写会得到三条「无法覆盖…被覆盖的方法为 final」。所以计数点只能下移一层：
 *
 * <pre>
 *   ask       doGetTransaction   「当前有没有事务」被问了几次 = 拦截器进/询次数
 *   begin     doBegin            真的开了几个物理事务（REQUIRED 嵌套时不动）
 *   commit    doCommit           物理提交
 *   rollback  doRollback         物理回滚
 *   suspend   doSuspend          挂起（REQUIRES_NEW 独有）
 *   resume    doResume           恢复
 * </pre>
 *
 * <p>{@code REQUIRED} 嵌套时 {@code ask} 会 +1 但 {@code begin} 不动 —— 内层直接加入了外层那条连接。
 * 这个「问了一次、一个事务都没开」的差价，就是传播行为的全部内容。
 */
public class CountingTxManager extends DataSourceTransactionManager {

    private long t0 = System.nanoTime();
    private final List<String> timeline = new ArrayList<>();

    public int askCount;
    public int beginCount;
    public int commitCount;
    public int rollbackCount;
    public int suspendCount;
    public int resumeCount;

    public CountingTxManager(DataSource dataSource) {
        super(dataSource);
    }

    /** 每个 case 之前归零 —— 计数器不归零，后一段就替前一段付账。 */
    public void resetCounters() {
        askCount = beginCount = commitCount = rollbackCount = suspendCount = resumeCount = 0;
        timeline.clear();
        t0 = System.nanoTime();
    }

    public List<String> timeline() {
        return timeline;
    }

    public String summary() {
        return String.format(Locale.ROOT,
                "ask=%d begin=%d commit=%d rollback=%d suspend=%d resume=%d",
                askCount, beginCount, commitCount, rollbackCount, suspendCount, resumeCount);
    }

    private void mark(String what) {
        timeline.add(String.format(Locale.ROOT, "%+8.2f ms  %-10s [%s]",
                (System.nanoTime() - t0) / 1_000_000.0, what, Thread.currentThread().getName()));
    }

    // ---------------------------------------------------------------- 计数点（全是 protected，覆写合法）

    @Override
    protected Object doGetTransaction() {
        askCount++;
        return super.doGetTransaction();
    }

    @Override
    protected void doBegin(Object transaction, TransactionDefinition definition) throws TransactionException {
        beginCount++;
        mark("begin#" + beginCount);
        super.doBegin(transaction, definition);
    }

    @Override
    protected void doCommit(DefaultTransactionStatus status) throws TransactionException {
        commitCount++;
        mark("commit#" + commitCount);
        super.doCommit(status);
    }

    @Override
    protected void doRollback(DefaultTransactionStatus status) throws TransactionException {
        rollbackCount++;
        mark("rollback#" + rollbackCount);
        super.doRollback(status);
    }

    @Override
    protected Object doSuspend(Object transaction) throws TransactionException {
        suspendCount++;
        mark("suspend#" + suspendCount);
        return super.doSuspend(transaction);
    }

    @Override
    protected void doResume(Object transaction, Object suspendedResources) throws TransactionException {
        resumeCount++;
        mark("resume#" + resumeCount);
        super.doResume(transaction, suspendedResources);
    }
}
