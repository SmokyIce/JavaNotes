package com.newt.java48.w08.day3.support;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * 对照组：配了池、但<b>没有</b>任何「传递上下文」的补丁。
 *
 * <p>池子钉死 1 条线程（{@code ctx-1}），这是刻意的：线程一旦被复用，
 * 「继承只发生在建线程那一刻」这件事才有机会暴露出来。用 {@code fixed(2)} 的话，
 * 两个任务落到不同线程，残留和继承都测不到（W04 的 ThreadLocal 串味实验就栽在这上面）。
 */
@Configuration
@EnableAsync
@ComponentScan("com.newt.java48.w08.day3")
public class CtxCfg {

    @Bean
    public ThreadPoolTaskExecutor taskExecutor() {
        return pool("ctx-", 1);
    }

    static ThreadPoolTaskExecutor pool(String prefix, int size) {
        ThreadPoolTaskExecutor ex = new ThreadPoolTaskExecutor();
        ex.setCorePoolSize(size);
        ex.setMaxPoolSize(size);
        ex.setQueueCapacity(16);
        ex.setThreadNamePrefix(prefix);
        return ex;
    }
}
