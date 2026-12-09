package com.newt.java48.w08.day2;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import com.newt.java48.w08.day1.support.Beat;
import com.newt.java48.w08.day2.app.OrderService;
import com.newt.java48.w08.day2.support.AppCfg;
import com.newt.java48.w08.day2.support.Db;
import com.newt.java48.w08.day2.support.Reading;
import com.newt.java48.w08.day2.support.TxMeter;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

/**
 * W08 Day 2 · 线程换了，原来那些东西还在不在。
 *
 * <p>Day 1 只证明了「活确实换了个线程」。今天量代价：事务是绑在<b>线程</b>上的，
 * 换线程就是换了一份，而这份「空白」有好几种补法，代价各不相同。
 *
 * <p>三个问题，各要一个能判定的读数：
 *
 * <ol>
 *   <li>子线程进来时脚下有没有事务 —— {@code isActualTransactionActive()} + 绑定的连接；</li>
 *   <li>三种接法下事务由谁开、由谁提交 —— 电表里 begin/commit 那两行的线程名；</li>
 *   <li>外层回滚能不能带走异步行 —— 库里剩下的 id 列表。</li>
 * </ol>
 *
 * <p>顺序不能反：先看线程名，再看事务读数。反了会把「压根没换线程」当成「事务没生效」。
 */
public class AsyncTx {

    /** 一张表一行：同一种接法，四个读数必须一起看。 */
    record Row(String shape, Reading reading, String beginOn, String commitOn, String rollbackOn, String book) {
    }

    private static final List<Row> ROWS = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        System.out.println("══ W08 Day 2 · 线程换了，事务还在不在 ══");
        System.out.println("池：core=2，线程名前缀 async-；库：H2 内存 asyncdb（两侧共用同一个 DataSource 实例）");
        System.out.println();

        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(AppCfg.class)) {
            OrderService svc = ctx.getBean(OrderService.class);
            TxMeter meter = ctx.getBean(TxMeter.class);
            System.out.println("OrderService 是否代理：" + org.springframework.aop.support.AopUtils.isAopProxy(svc));

            shapeA(svc, meter);
            shapeB(svc, meter);
            shapeC(svc, meter);

            report();
        }
    }

    /** 接法 A：事务中间发异步，外层随后失败。 */
    static void shapeA(OrderService svc, TxMeter meter) throws Exception {
        Beat.rule("A · 事务中间发异步（外层随后失败）");
        Db.reset();
        meter.resetCounters();
        AtomicReference<Reading> sink = new AtomicReference<>();

        try {
            svc.placeThenAsync("A", 101, 201, sink);
        }
        catch (IllegalStateException e) {
            System.out.println("    [结果 ] 外层抛出：" + e.getMessage());
        }

        printMeter(meter);
        List<Integer> ids = checkBook("A", 101, 201);
        System.out.println("    [小结 ] 子线程 active=false、绑定=null；它读到的 id 里没有 101 ——");
        System.out.println("            因为 101 在 conn#1 上还没提交，conn#2 根本看不见。");
        ROWS.add(new Row("A 事务中间发", sink.get(), meter.beginThread, meter.commitThread, meter.rollbackThread,
                ids.toString()));
    }

    /** 接法 B：提交之后（afterCommit）再发。 */
    static void shapeB(OrderService svc, TxMeter meter) throws Exception {
        Beat.rule("B · 提交之后再发（afterCommit 回调里）");
        Db.reset();
        meter.resetCounters();
        AtomicReference<Reading> sink = new AtomicReference<>();

        svc.placeThenAfterCommit("B", 102, 202, sink);

        printMeter(meter);
        List<Integer> ids = Db.ids();
        System.out.println("    [账本 ] 已提交的 id=" + ids
                + "；102 " + (ids.contains(102) ? "在 ✅" : "不在 —— 不对")
                + "，202 " + (ids.contains(202) ? "在 ✅ 提交后才写的，没人能回滚它" : "不在 —— 不对"));
        System.out.println("    [小结 ] afterCommit 里 active 仍是 true —— 资源清理排在回调之后，");
        System.out.println("            这个布尔值单独看会误判，得配合「已经能读到 102」一起看。");
        ROWS.add(new Row("B 提交后再发", sink.get(), meter.beginThread, meter.commitThread, meter.rollbackThread,
                ids.toString()));
    }

    /** 接法 C：调用方没有事务，异步方法自己带 @Transactional。 */
    static void shapeC(OrderService svc, TxMeter meter) throws Exception {
        Beat.rule("C · 异步方法自己开事务（@Async + @Transactional 同一方法）");
        Db.reset();
        meter.resetCounters();
        AtomicReference<Reading> sink = new AtomicReference<>();

        svc.callOwnTx("C", 301, sink);

        printMeter(meter);
        List<Integer> ids = Db.ids();
        System.out.println("    [账本 ] 已提交的 id=" + ids
                + "；301 " + (ids.contains(301) ? "在 ✅ 确实提交了" : "不在 —— 不对"));
        ROWS.add(new Row("C 异步自带事务", sink.get(), meter.beginThread, meter.commitThread, meter.rollbackThread,
                ids.toString()));
    }

    /** 只打印和「哪条线程干了什么」有关的行 —— 跨线程比时间差没有意义。 */
    static void printMeter(TxMeter meter) {
        System.out.println("    [电表 ] " + meter.summary());
        for (String line : meter.timeline()) {
            System.out.println("            " + line);
        }
    }

    static List<Integer> checkBook(String shape, int outerId, int asyncId) {
        List<Integer> ids = Db.ids();
        System.out.println("    [账本 ] 已提交的 id=" + ids);
        System.out.println("            " + outerId + "（外层写的）"
                + (ids.contains(outerId) ? "还在 —— 不对，它该被回滚" : "已不在 ✅ 被外层回滚带走"));
        System.out.println("            " + asyncId + "（异步写的）"
                + (ids.contains(asyncId) ? "还在 ✅ 外层回滚带不走它" : "不在 —— 不对，它提交过了"));
        return ids;
    }

    static void report() {
        Beat.rule("三种接法放在一张表里");
        System.out.println(Beat.pad("接法", 18) + Beat.pad("异步里 active", 15) + Beat.pad("begin 线程", 13)
                + Beat.pad("commit 线程", 13) + Beat.pad("rollback 线程", 15) + "账本");
        for (Row r : ROWS) {
            System.out.println(Beat.pad(r.shape(), 18) + Beat.pad(String.valueOf(r.reading().active()), 15)
                    + Beat.pad(r.beginOn(), 13) + Beat.pad(r.commitOn(), 13)
                    + Beat.pad(r.rollbackOn(), 15) + r.book());
        }
        System.out.println();
        System.out.println("三行读下来只有两句话：");
        System.out.println("  ① A/B 两行异步里 active=false、begin/commit 全在 main —— 事务根本没跟过去，");
        System.out.println("     异步写的那行是「自己开连接 + 自动提交」，外层回滚自然带不走。");
        System.out.println("  ② C 行 begin 和 commit 都落在 async-1 上 —— 同一个方法上两个注解时，");
        System.out.println("     异步在外层、事务在内层，事务是真的，只是换了个线程开。");
    }
}
