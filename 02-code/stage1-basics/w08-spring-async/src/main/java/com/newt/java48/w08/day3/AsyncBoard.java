package com.newt.java48.w08.day3;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import com.newt.java48.w08.day1.app.Job;
import com.newt.java48.w08.day1.support.Beat;
import com.newt.java48.w08.day2.app.AsyncWorker;
import com.newt.java48.w08.day2.app.OrderService;
import com.newt.java48.w08.day2.support.AppCfg;
import com.newt.java48.w08.day2.support.Db;
import com.newt.java48.w08.day2.support.Reading;
import com.newt.java48.w08.day2.support.TxMeter;
import com.newt.java48.w08.day3.app.CtxJob;
import com.newt.java48.w08.day3.support.CtxCfg;
import com.newt.java48.w08.day3.support.DecoCfg;
import com.newt.java48.w08.day3.support.Read;
import com.newt.java48.w08.day3.support.ReqAttrs;
import org.springframework.aop.support.AopUtils;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.core.SpringVersion;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.web.context.request.RequestContextHolder;

/**
 * W08 Day 3 · 封板自检：把 Day 1 / Day 2 的口述结论，外加今天的上下文测量，写成 20 条断言。
 *
 * <p>做法和 W05 / W06 / W07 一样：先写期望值，再让程序指出哪条不成立。
 * 任一条不成立就 {@code exit=1}；以后改代码、换 Spring 小版本，回归是自动的。
 *
 * <p>五段对应七格知识点：
 *
 * <ol>
 *   <li><b>S1 四种形态（4 条）</b> —— 没开后处理器 / 外部调用 / 自调用 / final，判据只有线程名；</li>
 *   <li><b>S2 默认执行器（4 条）</b> —— 谁在干活、有几个线程，看名字和线程数就够；</li>
 *   <li><b>S3 事务边界（6 条）</b> —— 子线程有没有事务、看得见谁、外层回滚带不走谁；</li>
 *   <li><b>S4 异常去向（3 条）</b> —— void 进日志、Future 进 get()、自带事务在子线程滚；</li>
 *   <li><b>S5 上下文（3 条）</b> —— 普通 ThreadLocal / 请求上下文 / TaskDecorator。</li>
 * </ol>
 *
 * <p><b>写断言的三条纪律</b>（前几周栽过的地方）：不断言会抖的值
 * （{@code SimpleAsyncTaskExecutor-2} 的序号、{@code conn#N}、毫秒数、CGLIB 哈希类名）；
 * 每个「0 次 / null」都配一个「1 次 / 有值」的对照；每段之前把库和电表归零。
 */
public class AsyncBoard {

    private static final List<String> RESULTS = new ArrayList<>();
    private static int failed;

    public static void main(String[] args) throws Exception {
        System.out.println("W08 封板自检 · Spring " + SpringVersion.getVersion()
                + " / JDK " + System.getProperty("java.version"));
        System.out.println("20 条断言：形态 4 / 默认执行器 4 / 事务边界 6 / 异常去向 3 / 上下文 3");
        System.out.println("断言里不写会抖的值：线程序号、conn#N、毫秒数、CGLIB 哈希");
        System.out.println();

        s1Shapes();
        s2Executor();
        s3TxBoundary();
        s4ErrorRouting();
        s5Context();
        board();

        if (failed > 0) {
            System.out.println();
            System.out.println("封板失败：" + failed + " 条断言不成立 —— 先别把状态改成 🟩。");
            System.exit(1);
        }
    }

    // ================================================================== S1 四种形态（Day 1）

    @Configuration
    @EnableAsync
    static class AsyncCfg {
    }

    /** 不写 @EnableAsync：容器里压根没有那个后处理器。 */
    @Configuration
    static class PlainCfg {
    }

    static void s1Shapes() throws Exception {
        head("S1 四种形态 · 判据只有「方法体在哪个线程」");

        // A 没开后处理器
        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext()) {
            ctx.register(PlainCfg.class, Job.class);
            ctx.refresh();
            Job job = ctx.getBean(Job.class);
            job.setCost(30);
            boolean proxy = AopUtils.isAopProxy(job);
            String body = bodyOf(job.fast("A").get(5, TimeUnit.SECONDS));
            check("S1-1 没开 @EnableAsync：无代理，方法体在 main",
                    !proxy && "main".equals(body), "proxy=" + proxy + " body=" + body);
        }

        // B 外部调用
        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext()) {
            ctx.register(AsyncCfg.class, Job.class);
            ctx.refresh();
            Job job = ctx.getBean(Job.class);
            job.setCost(30);
            boolean proxy = AopUtils.isAopProxy(job);
            String body = bodyOf(job.fast("B").get(5, TimeUnit.SECONDS));
            check("S1-2 外部调用：有代理，方法体不在 main（默认执行器）",
                    proxy && body.startsWith("SimpleAsyncTaskExecutor-"), "proxy=" + proxy + " body=" + body);
        }

        // C 自调用
        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext()) {
            ctx.register(AsyncCfg.class, Job.class);
            ctx.refresh();
            Job job = ctx.getBean(Job.class);
            job.setCost(30);
            boolean proxy = AopUtils.isAopProxy(job);
            String body = bodyOf(job.viaSelf("C").get(5, TimeUnit.SECONDS));
            check("S1-3 自调用 this.fast()：引用是代理，但方法体仍在 main",
                    proxy && "main".equals(body), "proxy=" + proxy + " body=" + body);
        }

        // D final 方法
        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext()) {
            ctx.register(AsyncCfg.class, Job.class);
            ctx.refresh();
            Job job = ctx.getBean(Job.class);
            job.setCost(300);   // 故意设大：如果它真睡了 300ms，就不是「同步跑完」
            boolean proxy = AopUtils.isAopProxy(job);
            Future<String> f = job.sealed("D");
            boolean doneAtCall = f.isDone();
            String body = bodyOf(f.get(5, TimeUnit.SECONDS));
            check("S1-4 final 方法：代理在，但调用当场就完成、方法体在 main（空壳 sleep(0)）",
                    proxy && doneAtCall && "main".equals(body),
                    "proxy=" + proxy + " doneAtCall=" + doneAtCall + " body=" + body);
        }
    }

    // ================================================================== S2 默认执行器（Day 1）

    private static final int TASKS = 8;

    @Configuration
    @EnableAsync
    static class NoExecutorCfg {
    }

    @Configuration
    @EnableAsync
    static class OnePoolCfg {
        @Bean(name = "bizPool")
        public ThreadPoolTaskExecutor bizPool() {
            return pool("biz-", 2);
        }
    }

    /** 两个 TaskExecutor，没有 @Primary，也没一个叫 taskExecutor。 */
    @Configuration
    @EnableAsync
    static class TwoPoolCfg {
        @Bean(name = "poolA")
        public ThreadPoolTaskExecutor poolA() {
            return pool("aaa-", 2);
        }

        @Bean(name = "poolB")
        public ThreadPoolTaskExecutor poolB() {
            return pool("bbb-", 2);
        }
    }

    @Configuration
    @EnableAsync
    static class PrimaryPoolCfg {
        @Bean(name = "poolA")
        @Primary
        public ThreadPoolTaskExecutor poolA() {
            return pool("pri-", 2);
        }

        @Bean(name = "poolB")
        public ThreadPoolTaskExecutor poolB() {
            return pool("snd-", 2);
        }
    }

    static ThreadPoolTaskExecutor pool(String prefix, int size) {
        ThreadPoolTaskExecutor ex = new ThreadPoolTaskExecutor();
        ex.setCorePoolSize(size);
        ex.setMaxPoolSize(size);
        ex.setQueueCapacity(100);
        ex.setThreadNamePrefix(prefix);
        return ex;
    }

    record Load(Set<String> threads, long alive) {
    }

    static void s2Executor() throws Exception {
        head("S2 默认执行器 · 看线程名和线程数，不看速度");

        Load a = runLoad(NoExecutorCfg.class, "SimpleAsyncTaskExecutor-");
        check("S2-1 没有 TaskExecutor：8 个任务开 8 条线程，名字是 SimpleAsyncTaskExecutor-",
                a.threads().size() == TASKS && allStartWith(a.threads(), "SimpleAsyncTaskExecutor-"),
                "threads=" + a.threads().size() + " 名字前缀=" + firstOf(a.threads()));

        Load b = runLoad(OnePoolCfg.class, "biz-");
        check("S2-2 唯一 TaskExecutor（2 线程）：只有 2 条线程名，结束后还活着 2 条",
                b.threads().size() == 2 && allStartWith(b.threads(), "biz-") && b.alive() == 2,
                "threads=" + b.threads() + " alive=" + b.alive());

        Load c = runLoad(TwoPoolCfg.class, "SimpleAsyncTaskExecutor-");
        check("S2-3 两个 TaskExecutor、没 @Primary、没叫 taskExecutor：静默回落，配的池一个没用上",
                c.threads().size() == TASKS && allStartWith(c.threads(), "SimpleAsyncTaskExecutor-"),
                "threads=" + c.threads().size() + " 名字前缀=" + firstOf(c.threads()));

        Load d = runLoad(PrimaryPoolCfg.class, "pri-");
        check("S2-4 两个 TaskExecutor + @Primary：用 pri- 那个，2 条线程复用",
                d.threads().size() == 2 && allStartWith(d.threads(), "pri-") && d.alive() == 2,
                "threads=" + d.threads() + " alive=" + d.alive());
    }

    static Load runLoad(Class<?> cfg, String prefix) throws Exception {
        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext()) {
            ctx.register(cfg, Job.class);
            ctx.refresh();
            Job job = ctx.getBean(Job.class);
            job.setCost(60);

            List<Future<String>> futures = new ArrayList<>();
            for (int i = 0; i < TASKS; i++) {
                futures.add(job.fast("T" + i));
            }
            Set<String> threads = new LinkedHashSet<>();
            for (Future<String> f : futures) {
                threads.add(bodyOf(f.get(5, TimeUnit.SECONDS)));
            }
            return new Load(threads, Beat.liveThreads(prefix));
        }
    }

    // ================================================================== S3 事务边界（Day 2）

    static void s3TxBoundary() throws Exception {
        head("S3 事务边界 · 子线程脚下有什么、看得见谁、带不走谁");

        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(AppCfg.class)) {
            OrderService svc = ctx.getBean(OrderService.class);
            TxMeter meter = ctx.getBean(TxMeter.class);

            // A 事务中间发
            Db.reset();
            meter.resetCounters();
            AtomicReference<Reading> ra = new AtomicReference<>();
            try {
                svc.placeThenAsync("BA", 101, 201, ra);
            }
            catch (IllegalStateException expected) {
                // 外层故意失败，这里就要这个异常
            }
            Reading a = ra.get();
            List<Integer> bookA = Db.ids();
            check("S3-1 A 事务中间发：异步里 active=false", a != null && !a.active(),
                    "active=" + (a == null ? "没读到" : a.active()));
            check("S3-2 A 事务中间发：异步线程没有绑定连接", a != null && "null".equals(a.bound()),
                    "bound=" + (a == null ? "没读到" : a.bound()));
            check("S3-3 A 事务中间发：外层回滚带走 101，带不走异步写的 201",
                    !bookA.contains(101) && bookA.contains(201), "账本=" + bookA);

            // B 提交之后再发
            Db.reset();
            meter.resetCounters();
            AtomicReference<Reading> rb = new AtomicReference<>();
            svc.placeThenAfterCommit("BB", 102, 202, rb);
            List<Integer> bookB = Db.ids();
            check("S3-4 B afterCommit 里再发：102 已提交可见，202 也落库（没人能回滚它）",
                    bookB.contains(102) && bookB.contains(202), "账本=" + bookB);

            // C 异步自带事务
            Db.reset();
            meter.resetCounters();
            AtomicReference<Reading> rc = new AtomicReference<>();
            svc.callOwnTx("BC", 301, rc);
            Reading c = rc.get();
            List<Integer> bookC = Db.ids();
            check("S3-5 C 同方法两注解：begin 与 commit 的线程名都等于方法体所在线程（async- 前缀）",
                    c != null && c.thread().startsWith("async-") && c.thread().equals(meter.beginThread)
                            && c.thread().equals(meter.commitThread),
                    "body=" + (c == null ? "没读到" : c.thread()) + " begin=" + meter.beginThread
                            + " commit=" + meter.commitThread);
            check("S3-6 C 同方法两注解：异步里 active=true，301 确实提交了",
                    c != null && c.active() && bookC.contains(301),
                    "active=" + (c == null ? "没读到" : c.active()) + " 账本=" + bookC);
        }
    }

    // ================================================================== S4 异常去向（Day 2）

    static void s4ErrorRouting() throws Exception {
        head("S4 异常去向 · 三个返回类型，三个去处");

        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(AppCfg.class)) {
            AsyncWorker worker = ctx.getBean(AsyncWorker.class);
            TxMeter meter = ctx.getBean(TxMeter.class);

            // E1 void：调用方收不到，只进日志
            Db.reset();
            CountDownLatch done = new CountDownLatch(1);
            worker.failVoid(401, "board-void", done);
            boolean fired = done.await(5, TimeUnit.SECONDS);
            // 让子线程把那条 ERROR 打完再继续，否则日志会和下一行输出粘在一起（Day 2 踩过）
            Beat.sleep(300);
            List<Integer> bookVoid = Db.ids();
            check("S4-1 返回 void：调用方没有任何异常，401 已落库", fired && bookVoid.contains(401),
                    "latch=" + fired + " 账本=" + bookVoid);
            System.out.println("         （上面那行 SEVERE 是异常唯一的去处，属于预期，不是失败）");

            // E2 Future：异常随 get() 抛出
            Throwable cause2 = null;
            try {
                worker.failFuture("board-future").get(5, TimeUnit.SECONDS);
            }
            catch (ExecutionException e) {
                cause2 = e.getCause();
            }
            check("S4-2 返回 Future：get() 抛 ExecutionException，cause 才是原始异常",
                    cause2 instanceof IllegalStateException, "cause=" + describe(cause2));

            // E3 Future + 自带事务：回滚在子线程发生
            Db.reset();
            meter.resetCounters();
            Throwable cause3 = null;
            try {
                worker.failTx(402, "board-tx").get(5, TimeUnit.SECONDS);
            }
            catch (ExecutionException e) {
                cause3 = e.getCause();
            }
            List<Integer> bookTx = Db.ids();
            check("S4-3 返回 Future 且自带事务：402 不在库里，rollback 发生在 async- 线程上",
                    cause3 instanceof IllegalStateException && !bookTx.contains(402)
                            && meter.rollbackThread.startsWith("async-"),
                    "账本=" + bookTx + " rollback=" + meter.rollbackThread);
        }
    }

    // ================================================================== S5 上下文（Day 3）

    static void s5Context() throws Exception {
        head("S5 上下文 · 普通变量、请求上下文、TaskDecorator");

        // 普通 ThreadLocal：对照组是「同一条线程读得到」
        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(CtxCfg.class)) {
            CtxJob job = ctx.getBean(CtxJob.class);
            CtxJob.PLAIN.set("订单#42");
            try {
                Read here = job.readPlainHere();
                Read there = job.readPlain().get(5, TimeUnit.SECONDS);
                check("S5-1 普通 ThreadLocal：main 上读得到，异步线程读到 null",
                        "订单#42".equals(here.value()) && "null".equals(there.value()),
                        "main=" + here.value() + " async=" + there.value());
            }
            finally {
                CtxJob.PLAIN.remove();
            }
        }

        // 请求上下文：默认不可继承
        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(CtxCfg.class)) {
            CtxJob job = ctx.getBean(CtxJob.class);
            RequestContextHolder.setRequestAttributes(ReqAttrs.of("req-board"));
            try {
                String onMain = String.valueOf(RequestContextHolder.getRequestAttributes()
                        .getAttribute("traceId", 0));
                Read there = job.readRequest().get(5, TimeUnit.SECONDS);
                check("S5-2 RequestContextHolder：main 上有 traceId，异步线程读到 null",
                        "req-board".equals(onMain) && "null".equals(there.value()),
                        "main=" + onMain + " async=" + there.value());
            }
            finally {
                RequestContextHolder.resetRequestAttributes();
            }
        }

        // TaskDecorator：提交时抓、执行时放、跑完清
        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(DecoCfg.class)) {
            CtxJob job = ctx.getBean(CtxJob.class);
            RequestContextHolder.setRequestAttributes(ReqAttrs.of("req-carry"));
            try {
                Read first = job.readRequest().get(5, TimeUnit.SECONDS);
                Read second = job.readRequest().get(5, TimeUnit.SECONDS);
                check("S5-3 TaskDecorator：异步线程读得到 traceId，第二次也不串味",
                        "req-carry".equals(first.value()) && "req-carry".equals(second.value()),
                        "第一次=" + first.value() + " 第二次=" + second.value());
            }
            finally {
                RequestContextHolder.resetRequestAttributes();
            }
        }
    }

    // ================================================================== 工具

    static String bodyOf(String value) {
        int at = value.lastIndexOf('@');
        return at < 0 ? value : value.substring(at + 1);
    }

    static boolean allStartWith(Set<String> values, String prefix) {
        for (String v : values) {
            if (!v.startsWith(prefix)) {
                return false;
            }
        }
        return !values.isEmpty();
    }

    static String firstOf(Set<String> values) {
        return values.isEmpty() ? "-" : values.iterator().next();
    }

    static String describe(Throwable t) {
        if (t == null) {
            return "无异常（get 竟然正常返回了）";
        }
        String msg = t.getMessage();
        return t.getClass().getSimpleName() + (msg == null ? "" : ": " + msg);
    }

    static void head(String s) {
        System.out.println("=== " + s + " ===");
    }

    static void check(String name, boolean ok, String detail) {
        RESULTS.add((ok ? "[PASS] " : "[FAIL] ") + name
                + (detail == null || detail.isEmpty() ? "" : "   (" + detail + ")"));
        if (!ok) {
            failed++;
        }
        System.out.println("    " + (ok ? "✓ " : "✗ ") + name
                + (detail == null || detail.isEmpty() ? "" : "   " + detail));
    }

    static void board() {
        System.out.println();
        System.out.println("──────── 封板清单 ────────");
        for (String line : RESULTS) {
            System.out.println("  " + line.replace("[PASS] ", "通过  ").replace("[FAIL] ", "不成立  "));
        }
        System.out.println();
        System.out.println("  " + (RESULTS.size() - failed) + " / " + RESULTS.size() + " 条通过");
        System.out.println();
        System.out.println("  五段读下来其实只有一句话：");
        System.out.println("  异步换的是「哪条线程干活」，而事务、连接、请求上下文、ThreadLocal 全都挂在原来那条线程上。");
        System.out.println("  所以「异步里为什么拿不到 X」不是缺配置，是 X 本来就不跨线程 —— 要过去得自己搬。");
    }
}
