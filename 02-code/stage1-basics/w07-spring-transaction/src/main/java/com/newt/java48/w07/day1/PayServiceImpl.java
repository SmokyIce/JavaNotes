package com.newt.java48.w07.day1;

import com.newt.java48.w07.day1.support.Db;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.sql.DataSource;
import java.io.IOException;
import java.sql.SQLException;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 收银实现。每个方法都做同一件事 —— <b>写一行，然后失败</b> ——
 * 差别只在「注解写在哪个方法上」和「异常是什么类型」。
 *
 * <p>为什么统一成「写一行再失败」：事务失效的症状不是「数据没进去」。
 * 没有事务的时候每条 insert 自己提交，「数据进去了、失败也回滚不了」——
 * 留下的那行脏数据才是线上真正看到的东西。
 *
 * <p>{@link #lastEnteredActive} 由每个方法在<b>第一行</b>打点，
 * 回答的是「我进来的时候，脚下到底有没有一个真事务」。
 * 它和「行数」是两件事：S4 里它会是 {@code true}，行数却是脏的 —— 有事务也照样不滚。
 */
public class PayServiceImpl implements PayService {

    private final DataSource ds;
    /** 同样必须是 static —— 空壳代理上连自增计数器都是 null（这是踩出来的，不是想到的）。 */
    private static final AtomicInteger seq = new AtomicInteger(100);

    /**
     * 最近一次进入事务方法时 {@code isActualTransactionActive()} 的读数。
     *
     * <p>为什么是 <b>static</b>：CGLIB 代理是个子类实例，而它是由 Objenesis 造的 ——
     * 构造器没跑、字段也没从真身拷过来（见 {@link #auditReadField}）。final 方法<b>不经过</b>拦截器，
     * 它的字节码直接在代理壳上执行，读的是壳自己的字段。写实例字段等于写进了另一个对象里，
     * 外部读不到。改成 static 才能「谁跑的都看得见」。
     */
    public static Boolean lastEnteredActive;

    public PayServiceImpl(DataSource ds) {
        this.ds = ds;
    }

    @Override
    @Transactional
    public void payThenFail(String tag) {
        enter("payThenFail(" + tag + ")");
        insert(tag);
        throw new IllegalStateException("pay 失败：" + tag);
    }

    /** 不标注解 —— 所以从外面调它，本来就没有事务可言。 */
    @Override
    public void checkout(String tag) {
        enter("checkout(" + tag + ")");
        this.payThenFail(tag);   // invokevirtual，落在真身上，注解不参与
    }

    @Override
    @Transactional
    public void chargeChecked() throws Exception {
        enter("chargeChecked()");
        insert("checked");
        throw new IOException("对账失败（受检）");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void chargeCheckedFixed() throws Exception {
        enter("chargeCheckedFixed()");
        insert("checked-fixed");
        throw new IOException("对账失败（受检）");
    }

    // ---------------------------------------------------------------- 两个「接口外」的方法

    /** <b>不在接口里</b> —— JDK 代理造出来的类上没有这个方法，调用方只能绕真身。 */
    @Transactional
    public void refundThenFail(String tag) {
        enter("refundThenFail(" + tag + ")");
        insert(tag);
        throw new IllegalStateException("refund 失败：" + tag);
    }

    /**
     * <b>final</b> —— CGLIB 生成子类也覆写不了，代理里根本没这一层。
     *
     * <p>这里刻意<b>不走</b> {@code this.ds}：CGLIB 代理是 Objenesis 造的空壳，
     * 壳上的 {@code ds} 是 {@code null}，读它必炸（对照 {@link #auditReadField}）。
     * 用静态的 {@link Db#ds()} 才能让这段代码跑完，从而看到真正想看的那个数字：事务次数 = 0。
     */
    @Transactional
    public final void auditThenFail(String tag) {
        enter("auditThenFail(" + tag + ")");
        insertVia(Db.ds(), tag);
        throw new IllegalStateException("audit 失败：" + tag);
    }

    /**
     * <b>final + 读注入字段</b>：CGLIB 代理下的第二个坑。
     *
     * <p>final 方法不被拦截 → 直接在代理壳上执行 → 壳的 {@code ds} 是 {@code null}
     * → {@code IllegalArgumentException: No DataSource specified}。
     * 也就是说「final 方法」在 CGLIB 代理下不只是「没有事务」，而是<b>可能当场崩</b>。
     */
    @Transactional
    public final void auditReadField(String tag) {
        enter("auditReadField(" + tag + ")");
        insertVia(this.ds, tag);
    }

    // ---------------------------------------------------------------- 内部

    private void enter(String method) {
        lastEnteredActive = TransactionSynchronizationManager.isActualTransactionActive();
        System.out.println("    进入 " + method + " 时 isActualTransactionActive = " + lastEnteredActive);
    }

    /** 写一行到「当前事务绑定的那条连接」；没有事务时它自己就是 autocommit 的一条新连接。 */
    private void insert(String tag) {
        insertVia(this.ds, tag);
    }

    private void insertVia(DataSource source, String tag) {
        try {
            Db.insert(DataSourceUtils.getConnection(source), seq.incrementAndGet(), tag, 100);
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }
}
