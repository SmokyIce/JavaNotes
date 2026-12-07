package com.newt.java48.w08.day1;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import com.newt.java48.w08.day1.app.Job;
import com.newt.java48.w08.day1.support.Beat;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * W08 Day 1 · 不指定 executor 时，活到底交给谁。
 *
 * 文档的说法是 SimpleAsyncTaskExecutor，但「是不是每个任务一条新线程」必须数出来。
 * 这里用三样东西当证据，全都不依赖反射去偷 private 字段：
 *   ① 线程名 —— SimpleAsyncTaskExecutor 的线程名是「类短名 + 递增序号」（CustomizableThreadCreator:186）
 *   ② 8 个任务里有几个不同线程 —— 1 个任务 1 条 = 没有池
 *   ③ 跑完之后还剩几条线程 —— 池的核心线程常驻，不复用的当场就死
 */
public class DefaultExecutor {

    @Configuration
    @EnableAsync
    static class NoExecutorCfg {
    }

    /** 唯一一个 TaskExecutor（名字随便叫）—— getBean(TaskExecutor.class) 就能找到。 */
    @Configuration
    @EnableAsync
    static class OnePoolCfg {
        @Bean(name = "bizPool")
        public ThreadPoolTaskExecutor bizPool() {
            return pool("biz-", 2);
        }
    }

    /** 两个 TaskExecutor，没有 primary，也没一个叫 taskExecutor —— 命中 NoUniqueBeanDefinition。 */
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

    /** 两个 + 一个 @Primary —— 唯一候选又回来了。 */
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
        ThreadPoolTaskExecutor exec = new ThreadPoolTaskExecutor();
        exec.setCorePoolSize(size);
        exec.setMaxPoolSize(size);
        exec.setQueueCapacity(100);
        exec.setThreadNamePrefix(prefix);
        return exec;
    }

    static final int TASKS = 8;

    public static void main(String[] args) throws Exception {
        Beat.verbose = false;
        System.out.println("══ W08 Day 1 · B 默认执行器到底是谁 ══");
        System.out.println("每组都提交 " + TASKS + " 个任务（每个睡 120ms），看线程名与线程数");
        System.out.println();

        run("A 没有 TaskExecutor bean", NoExecutorCfg.class, "SimpleAsyncTaskExecutor-");
        run("B 唯一 TaskExecutor（biz-，2 线程）", OnePoolCfg.class, "biz-");
        run("C 两个 TaskExecutor，都没叫 taskExecutor", TwoPoolCfg.class, "SimpleAsyncTaskExecutor-");
        run("D 两个 TaskExecutor，其中一个 @Primary", PrimaryPoolCfg.class, "pri-");

        System.out.println("结论口径：");
        System.out.println("  A/C 的线程名以 SimpleAsyncTaskExecutor- 开头 → 无池，一个任务一条线程，序号 1.." + TASKS);
        System.out.println("  B/D 只有 2 个线程名 → 线程被复用，8 个任务分 4 批跑完");
    }

    static void run(String title, Class<?> cfg, String expectPrefix) throws Exception {
        Beat.rule(title);
        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext()) {
            ctx.register(cfg, Job.class);
            ctx.refresh();
            Job job = ctx.getBean(Job.class);
            job.setCost(120);

            List<Future<String>> futures = new ArrayList<>();
            long t0 = System.nanoTime();
            for (int i = 0; i < TASKS; i++) {
                futures.add(job.fast("T" + i));
            }
            long submitMs = (System.nanoTime() - t0) / 1_000_000L;

            Set<String> threads = new LinkedHashSet<>();
            for (Future<String> f : futures) {
                String v = f.get(5, TimeUnit.SECONDS);
                threads.add(v.substring(v.lastIndexOf('@') + 1));
            }
            long totalMs = (System.nanoTime() - t0) / 1_000_000L;

            System.out.println("  提交 " + TASKS + " 个任务用时 " + submitMs + "ms（首组含类加载与建线程，别拿它当判据）");
            System.out.println("  " + TASKS + " 个任务全部执行完用时 " + totalMs + "ms");
            System.out.println("  用到的不同线程数：" + threads.size() + " → " + threads);
            long alive = Beat.liveThreads(expectPrefix);
            System.out.println("  结束后还活着、名字以 " + expectPrefix + " 开头的线程：" + alive);
            System.out.println();
        }
    }
}
