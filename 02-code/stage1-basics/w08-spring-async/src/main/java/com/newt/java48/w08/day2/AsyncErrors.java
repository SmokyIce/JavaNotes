package com.newt.java48.w08.day2;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import com.newt.java48.w08.day1.support.Beat;
import com.newt.java48.w08.day2.app.AsyncWorker;
import com.newt.java48.w08.day2.support.AppCfg;
import com.newt.java48.w08.day2.support.Db;
import com.newt.java48.w08.day2.support.TxMeter;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

/**
 * W08 Day 2 第二段 · {@code void} 的异常去哪了。
 *
 * <p>异步方法抛异常，有三个完全不同的去向，取决于<b>返回类型</b>和<b>有没有 get</b>：
 *
 * <ol>
 *   <li>返回 {@code void} → 异常进 {@code SimpleAsyncUncaughtExceptionHandler}，只留一条 ERROR 日志。
 *       调用方一行都收不到，业务上表现为「点了一次按钮，什么都没发生，数据也没了」；</li>
 *   <li>返回 {@code Future} → 异常被 FutureTask 接着，谁 {@code get()} 谁收到 {@code ExecutionException}；
 *       <b>不 get 就永远不会有人知道</b> —— 这条最容易在线上漏掉；</li>
 *   <li>返回 {@code Future} 且方法自己带 {@code @Transactional} → 回滚发生在子线程里，
 *       异常顺着 {@code get()} 回来。回滚和「异常看得见」是两件事，可以同时成立，也可以只成立一个。</li>
 * </ol>
 */
public class AsyncErrors {

    public static void main(String[] args) throws Exception {
        System.out.println("══ W08 Day 2 · void 的异常去哪了 ══");
        System.out.println();

        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(AppCfg.class)) {
            AsyncWorker worker = ctx.getBean(AsyncWorker.class);
            TxMeter meter = ctx.getBean(TxMeter.class);

            voidFail(worker);
            futureFail(worker);
            txFail(worker, meter);

            Beat.rule("三个去向摆在一起");
            System.out.println("返回 void   → 异常进日志（SimpleAsyncUncaughtExceptionHandler），调用方无感");
            System.out.println("返回 Future → 异常进 Future，谁 get 谁收到；不 get 就没人知道");
            System.out.println("自带事务    → 回滚发生在子线程（begin/rollback 都在 async-N 上），与异常是否被看见无关");
            System.out.println();
            System.out.println("所以「异步方法里要不要 try-catch」不是一个风格问题：");
            System.out.println("返回 void 的异步方法不自己兜住异常，就等于把错误交给一条日志。");
        }
    }

    /** E1：返回 void，异常只进日志。 */
    static void voidFail(AsyncWorker worker) throws Exception {
        Beat.rule("E1 · 返回 void：调用方收不到任何东西");
        Db.reset();
        CountDownLatch done = new CountDownLatch(1);
        worker.failVoid(401, "void-fail", done);
        if (!done.await(5, TimeUnit.SECONDS)) {
            System.out.println("    [超时 ] 5 秒没跑完，异步根本没派出去");
            return;
        }
        // 等 ERROR 日志落地：异常处理发生在发令枪之后，只差几微秒，但日志线程要排队。
        Beat.sleep(400);

        List<Integer> ids = Db.ids();
        System.out.println("    [账本 ] 已提交的 id=" + ids + "；401 "
                + (ids.contains(401) ? "还在 —— 没有事务，写一行就是一行" : "不在 —— 不对"));
        System.out.println("    [结论 ] 调用方一行异常都没收到；上面那条 ERROR 日志是唯一的痕迹。");
        System.out.println("    [看栈 ] 栈里 lambda$invoke$0(...:115) 是 invocation.proceed() 那行调用点；");
        System.out.println("            异常在 :123-125 的 catch (Throwable) 里被交给 handler —— 从那一刻起就没人接了。");
    }

    /** E2：返回 Future，异常被 Future 拿着。 */
    static void futureFail(AsyncWorker worker) {
        Beat.rule("E2 · 返回 Future：异常被 Future 拿着，谁 get 谁收到");
        try {
            worker.failFuture("future-fail").get(5, TimeUnit.SECONDS);
            System.out.println("    [意外 ] get() 竟然正常返回了");
        }
        catch (ExecutionException e) {
            Throwable cause = e.getCause();
            System.out.println("    [收到 ] " + e.getClass().getSimpleName()
                    + "，cause=" + cause.getClass().getSimpleName() + "：" + cause.getMessage());
            System.out.println("            注意外层是 ExecutionException —— 直接 catch IllegalStateException 抓不到");
        }
        catch (Exception e) {
            System.out.println("    [其它 ] " + e);
        }
    }

    /** E3：异步方法自己开事务 + 抛异常。 */
    static void txFail(AsyncWorker worker, TxMeter meter) {
        Beat.rule("E3 · 自带事务 + 抛异常：回滚在子线程发生");
        Db.reset();
        meter.resetCounters();
        try {
            worker.failTx(402, "tx-fail").get(5, TimeUnit.SECONDS);
        }
        catch (ExecutionException e) {
            System.out.println("    [收到 ] cause=" + e.getCause().getClass().getSimpleName()
                    + "：" + e.getCause().getMessage());
        }
        catch (Exception e) {
            System.out.println("    [其它 ] " + e);
        }

        System.out.println("    [电表 ] " + meter.summary());
        for (String line : meter.timeline()) {
            System.out.println("            " + line);
        }
        List<Integer> ids = Db.ids();
        System.out.println("    [账本 ] 已提交的 id=" + ids + "；402 "
                + (ids.contains(402) ? "还在 —— 不对，事务该回滚" : "不在 ✅ 回滚发生在 async 线程里"));
    }
}
