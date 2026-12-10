package com.newt.java48.w08.day3.support;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * 和 {@link CtxCfg} 一模一样，只是线程前缀换成 {@code fresh-}。
 *
 * <p>为什么要多一个几乎重复的配置：C3 要验「线程还没建时设成可继承，能不能抄到」。
 * 如果还用 {@code ctx-} 那个池，线程名会和 C1/C2 一模一样（都叫 {@code ctx-1}），
 * 快照里就分不清「换了个新线程」还是「同一个线程前后不一致」—— 结论会被自己读错。
 * 换个前缀，是让输出自己能说清话，不是多此一举。
 */
@Configuration
@EnableAsync
@ComponentScan("com.newt.java48.w08.day3")
public class FreshCfg {

    @Bean
    public ThreadPoolTaskExecutor taskExecutor() {
        return CtxCfg.pool("fresh-", 1);
    }
}
