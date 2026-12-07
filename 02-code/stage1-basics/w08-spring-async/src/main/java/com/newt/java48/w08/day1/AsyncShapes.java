package com.newt.java48.w08.day1;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

import com.newt.java48.w08.day1.app.Job;
import com.newt.java48.w08.day1.support.Beat;
import org.springframework.aop.support.AopUtils;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * W08 Day 1 · 四种形态：谁真的换了线程。
 *
 * 判据只有三个，一个都不能少：
 *   ① bean 是不是代理（引用层面）
 *   ② 调用方多久拿到控制权（调用层面）
 *   ③ 方法体在哪个线程里跑（执行层面）
 * 只 ① 会漏掉 final；只 ② 会被 final 那条 sleep(0) 骗过去（看着 0ms，其实没异步）。
 */
public class AsyncShapes {

    @Configuration
    @EnableAsync
    static class AsyncCfg {
    }

    /** 不写 @EnableAsync 的配置：容器里压根没有那个后处理器。 */
    @Configuration
    static class PlainCfg {
    }

    record Run(String name, boolean proxy, long callMs, boolean doneAtCall, String bodyThread, String verdict) {
    }

    private static final List<Run> RUNS = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        System.out.println("══ W08 Day 1 · A 四种形态：谁会真的换线程 ══");
        System.out.println("调用线程（main）：" + Beat.who() + "；方法体固定睡 300ms");
        System.out.println();

        noEnable();
        externalCall();
        selfCall();
        finalMethod();

        report();
    }

    /** 形态一：容器里没有 @EnableAsync。注解还在，但没有人读它。 */
    static void noEnable() throws Exception {
        Beat.rule("A · 没开 @EnableAsync：注解只是注释");
        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext()) {
            ctx.register(PlainCfg.class, Job.class);
            ctx.refresh();
            Job job = ctx.getBean(Job.class);
            warmup(job);
            measure("A no-enable", job, () -> job.fast("A"));
        }
    }

    /** 形态二：对照。外部拿到的是代理，调用即返回。 */
    static void externalCall() throws Exception {
        Beat.rule("B · 外部调用（对照）：调用即返回，活干在别的线程");
        try (AnnotationConfigApplicationContext ctx = newContext()) {
            Job job = ctx.getBean(Job.class);
            warmup(job);
            measure("B external", job, () -> job.fast("B"));
            System.out.println("    bean 的类型判断：isAopProxy=" + AopUtils.isAopProxy(job)
                    + "  isCglibProxy=" + AopUtils.isCglibProxy(job));
        }
    }

    /** 形态三：同类内部调用。外面看是代理，里面看是真身。 */
    static void selfCall() throws Exception {
        Beat.rule("C · 同类内部调用 this.fast()：代理就在手上，但进不去");
        try (AnnotationConfigApplicationContext ctx = newContext()) {
            Job job = ctx.getBean(Job.class);
            measure("C self-call", job, () -> job.viaSelf("C"));
        }
    }

    /** 形态四：final 方法。CGLIB 覆写不了 → 拦截器没地方挂。 */
    static void finalMethod() throws Exception {
        Beat.rule("D · final 方法 + @Async：耗时 0ms，但没有换线程");
        try (AnnotationConfigApplicationContext ctx = newContext()) {
            Job job = ctx.getBean(Job.class);
            measure("D final", job, () -> job.sealed("D"));
        }
    }

    static void warmup(Job job) throws Exception {
        // 第一次调用要建拦截器、建线程、加载一堆类，直接测会把 100ms 的冷启动算进「调用耗时」。
        // 计时前先跑一遍，但不让它污染输出。
        Beat.verbose = false;
        try {
            job.fast("warm").get(3, TimeUnit.SECONDS);
        }
        finally {
            Beat.verbose = true;
        }
    }

    /**
     * 一次调用要同时抄四个读数，漏一个就会得出错误结论（W07 的教训）。
     */
    static void measure(String name, Job job, Supplier<Future<String>> call) throws Exception {
        boolean proxy = AopUtils.isAopProxy(job);
        long t0 = System.nanoTime();
        Future<String> f = call.get();
        long callMs = (System.nanoTime() - t0) / 1_000_000L;
        boolean doneAtCall = f.isDone();
        String value = f.get(3, TimeUnit.SECONDS);
        String bodyThread = value.substring(value.lastIndexOf('@') + 1);
        String verdict = doneAtCall && "main".equals(bodyThread) ? "同步跑完（没换线程）" : "真异步（换了线程）";
        Beat.say(name, "调用方拿到 future，用时 " + callMs + "ms，此刻 isDone=" + doneAtCall);
        RUNS.add(new Run(name, proxy, callMs, doneAtCall, bodyThread, verdict));
        System.out.println();
    }

    static AnnotationConfigApplicationContext newContext() {
        AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext();
        ctx.register(AsyncCfg.class, Job.class);
        ctx.refresh();
        return ctx;
    }

    static void report() {
        Beat.rule("汇总：三个读数放在一起才说明问题");
        System.out.printf("%s %-8s %-8s %-7s %s%s%n",
                Beat.pad("case", 13), "proxy", "callMs", "done?", Beat.pad("方法体线程", 26), "判定");
        for (Run r : RUNS) {
            System.out.printf("%s %-8s %-8d %-7s %s%s%n",
                    Beat.pad(r.name(), 13), r.proxy(), r.callMs(), r.doneAtCall(),
                    Beat.pad(r.bodyThread(), 26), r.verdict());
        }
        System.out.println();
        System.out.println("D 行是最容易看错的一行：callMs≈0 通常被当成「异步生效」，");
        System.out.println("其实它是 final 方法跑在 CGLIB 空壳上、this.cost 读到 0 造成的。");
        System.out.println();
        System.out.println("B 段的方法体线程是 -2 而不是 -1：前面 warmup 已经用掉 1 号。");
        System.out.println("序号跨调用连续，说明 executor 是「每个拦截器一个实例、缓存起来复用」");
        System.out.println("（AsyncExecutionAspectSupport:106 的 SingletonSupplier）。");
    }
}
