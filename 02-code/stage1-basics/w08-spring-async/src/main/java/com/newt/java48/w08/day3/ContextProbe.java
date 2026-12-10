package com.newt.java48.w08.day3;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import com.newt.java48.w08.day1.support.Beat;
import com.newt.java48.w08.day3.app.CtxJob;
import com.newt.java48.w08.day3.support.CtxCfg;
import com.newt.java48.w08.day3.support.DecoCfg;
import com.newt.java48.w08.day3.support.FreshCfg;
import com.newt.java48.w08.day3.support.Read;
import com.newt.java48.w08.day3.support.ReqAttrs;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.web.context.request.RequestContextHolder;

/**
 * W08 Day 3 第一段 · 上下文过不过得去。
 *
 * <p>Day 2 量的是「事务过不去」，今天量更普通的一件事：<b>线程本地变量过不过得去</b>。
 * 结论其实 Day 2 已经用过一次（事务连接就是 ThreadLocal），但那条是「框架的上下文」，
 * 这次换成「自己的变量」和「Web 请求上下文」，三种情况一起量：
 *
 * <ol>
 *   <li><b>普通 {@code ThreadLocal}</b> —— 一定过不去，新线程第一次读是 null；</li>
 *   <li><b>{@code InheritableThreadLocal}</b> —— 有时候过得去，但只在<b>建线程那一刻</b>抄一份，
 *       池子一复用就变成「脏值」，比没有更危险；</li>
 *   <li><b>TaskDecorator</b> —— 唯一稳定的做法，代价是「复制和清理都归你管」。</li>
 * </ol>
 *
 * <p>为什么 B 段不用 Spring 的池：那一段要验的是 {@code InheritableThreadLocal} 本身的行为，
 * 拉进容器只会多一个变量（池子什么时候建线程、拦截器什么时候包装），结论就归不到 ThreadLocal 头上了。
 */
public class ContextProbe {

    public static void main(String[] args) throws Exception {
        System.out.println("══ W08 Day 3 · 上下文过不过得去 ══");
        System.out.println("A 普通 ThreadLocal ｜ B InheritableThreadLocal（纯 Java）｜ C RequestContextHolder 与 TaskDecorator");
        System.out.println();

        plainThreadLocal();
        inheritableTiming();
        requestContext();

        summary();
    }

    // ================================================================ A 普通 ThreadLocal

    static void plainThreadLocal() throws Exception {
        Beat.rule("A · 普通 ThreadLocal：换线程就是换了一份");
        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(CtxCfg.class)) {
            CtxJob job = ctx.getBean(CtxJob.class);

            CtxJob.PLAIN.set("订单#42");
            Read here = job.readPlainHere();
            System.out.println("    [main ] set 之后自己读：" + here.value() + "  在 " + here.thread()
                    + " 上（对照：变量本身没坏）");
            read("A1 异步里读同一个变量", job.readPlain());
            read("A2 异步线程里自己 set 再读", job.writeThenRead("异步自己设的"));
            System.out.println();
            System.out.println("    两句读下来：null 不是「被清空」，是这条线程从来没设过；");
            System.out.println("    在子线程里自己设，照样读得到 —— 说明变量本身没问题，问题在「谁设的」。");
            CtxJob.PLAIN.remove();
        }
    }

    // ================================================================ B InheritableThreadLocal 的时机

    static void inheritableTiming() throws Exception {
        Beat.rule("B · InheritableThreadLocal：只抄一次，抄的是「建线程那一刻」的值");

        InheritableThreadLocal<String> itl = new InheritableThreadLocal<>();

        // B1：先 set，再 new Thread —— 这是它唯一正常工作的场景
        itl.set("main-v1");
        String b1 = runOnNewThread(itl);
        System.out.println("    [B1 ] 先 set 再 new Thread   → " + b1 + "（建线程时抄到了）");
        itl.remove();

        // B2：池线程先建好（此时 main 没有值），之后再 set —— 线程早就抄完了
        ExecutorService pool = Executors.newFixedThreadPool(1);
        try {
            pool.submit(() -> itl.get()).get(5, TimeUnit.SECONDS);   // 这一下先把池线程建出来
            itl.set("main-v2");
            String b2 = pool.submit(() -> String.valueOf(itl.get())).get(5, TimeUnit.SECONDS);
            System.out.println("    [B2 ] 池线程建好之后才 set  → " + b2 + "（建线程时 main 身上没有值）");
        }
        finally {
            pool.shutdownNow();
        }
        itl.remove();

        // B3：换一个全新的池，让线程在「main 上有 task-1」的那一刻被创建 —— 脏值就从这里来
        ExecutorService pool2 = Executors.newFixedThreadPool(1);
        try {
            itl.set("task-1");
            String first = pool2.submit(() -> String.valueOf(itl.get())).get(5, TimeUnit.SECONDS);
            itl.set("task-2");
            String second = pool2.submit(() -> String.valueOf(itl.get())).get(5, TimeUnit.SECONDS);
            System.out.println("    [B3 ] 池复用：第一个任务读到 " + first + "，main 改成 task-2 后第二个任务读到 "
                    + second);
            System.out.println("           第二个任务拿到的是上一条任务的上下文，而且永远不会自己更新 ——");
            System.out.println("           这比 null 更糟：null 会当场报错，脏值会安静地把 A 用户的 traceId 写进 B 用户的日志。");
        }
        finally {
            pool2.shutdownNow();
            itl.remove();
        }
        System.out.println();
        System.out.println("    所以「搞个 InheritableThreadLocal 自动继承」不是解法：线程池会复用线程，");
        System.out.println("    继承只发生在创建那一刻，之后再也不更新。");
    }

    /** 新起一条线程读一次，读完就结束。 */
    static String runOnNewThread(InheritableThreadLocal<String> itl) throws Exception {
        String[] box = new String[1];
        Thread t = new Thread(() -> box[0] = String.valueOf(itl.get()), "probe-new");
        t.start();
        t.join(5000);
        return box[0];
    }

    // ================================================================ C RequestContextHolder

    static void requestContext() throws Exception {
        Beat.rule("C · Spring Web 的请求上下文：默认不可继承，三种救法只有一种稳");

        // C1：默认（不可继承）。main 上有，子线程没有。
        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(CtxCfg.class)) {
            CtxJob job = ctx.getBean(CtxJob.class);
            RequestContextHolder.setRequestAttributes(ReqAttrs.of("req-42"));
            try {
                System.out.println("    [main ] 请求上下文里的 traceId="
                        + RequestContextHolder.getRequestAttributes().getAttribute("traceId", 0));
                read("C1 默认（不可继承）", job.readRequest());

                // C2：换成可继承。但池线程在 C1 那一下已经建好了 —— 早抄完了。
                RequestContextHolder.setRequestAttributes(ReqAttrs.of("req-43"), true);
                read("C2 改成可继承（池线程已存在）", job.readRequest());
                System.out.println("           线程建好了再改成 inheritable，来不及 —— 继承是建线程时的一次性动作。");
            }
            finally {
                RequestContextHolder.resetRequestAttributes();
            }
        }

        // C3：新容器（线程前缀换成 fresh-，好和上一段区分）+ 一开始就设成可继承 → 建线程时正好抄到值
        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(FreshCfg.class)) {
            CtxJob job = ctx.getBean(CtxJob.class);
            RequestContextHolder.setRequestAttributes(ReqAttrs.of("req-44"), true);
            try {
                read("C3 可继承 + 全新池（线程还没建）", job.readRequest());
                System.out.println("           这一格能过，但靠的是「线程恰好还没建」，线上没有任何东西保证这件事。");
            }
            finally {
                RequestContextHolder.resetRequestAttributes();
            }
        }

        // C4：TaskDecorator —— 提交时抓、执行时放、跑完清
        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(DecoCfg.class)) {
            CtxJob job = ctx.getBean(CtxJob.class);
            RequestContextHolder.setRequestAttributes(ReqAttrs.of("req-45"));
            try {
                read("C4 TaskDecorator 搬运", job.readRequest());
                read("C4 再跑一次（池线程复用）", job.readRequest());
                System.out.println("           第二次还是 req-45 而不是上一次的残留 —— finally 里那句 reset 就是干这个的。");
            }
            finally {
                RequestContextHolder.resetRequestAttributes();
            }
        }
    }

    // ================================================================ 工具

    static void read(String label, Future<Read> f) throws Exception {
        Read r = f.get(5, TimeUnit.SECONDS);
        System.out.println("    " + Beat.pad("[" + label + "]", 36) + "读到=" + Beat.pad(r.value(), 14)
                + "在 " + r.thread() + " 上");
    }

    static void summary() {
        Beat.rule("三种变量，三种命运");
        System.out.println(Beat.pad("变量", 26) + Beat.pad("新线程读到", 14) + Beat.pad("池复用后", 14) + "能不能靠它传上下文");
        System.out.println(Beat.pad("ThreadLocal", 26) + Beat.pad("null", 14) + Beat.pad("null", 14) + "不能");
        System.out.println(Beat.pad("InheritableThreadLocal", 26) + Beat.pad("建线程时的值", 14)
                + Beat.pad("脏值（旧的）", 14) + "不能，而且更危险");
        System.out.println(Beat.pad("RequestContextHolder", 26) + Beat.pad("null", 14) + Beat.pad("null", 14)
                + "不能（要配 TaskDecorator）");
        System.out.println();
        System.out.println("一句话：上下文不跨线程，这不是 Spring 的选择，是 ThreadLocal 的定义。");
        System.out.println("要过去只有三种写法 —— TaskDecorator 显式搬 / 提交后再发（Day 2 的 afterCommit）/"
                + "任务自己重新取一份；没有第四种。");
    }
}
