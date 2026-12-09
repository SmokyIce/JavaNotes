package com.newt.java48.w08.day2.support;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.PlatformTransactionManager;

import javax.sql.DataSource;

/**
 * 一句话：两个开关都打开，池子显式配好，这样今天量到的每一条结论都不是「配置没写对」造成的。
 *
 * <p>Day 1 的教训：容器里没有 TaskExecutor 时，8 个任务开 8 条线程，还「更快」。
 * 今天要量的是事务边界，所以必须把线程数钉死（2 条，前缀 {@code async-}），
 * 否则「子线程」到底是哪条都说不清，结论也就没法复述。
 */
@Configuration
@EnableAsync
@EnableTransactionManagement
@ComponentScan("com.newt.java48.w08.day2")
public class AppCfg {

    @Bean
    public DataSource dataSource() {
        return Db.ds();
    }

    /** 电表版事务管理器：begin/commit/rollback 都会记下线程名。 */
    @Bean
    public PlatformTransactionManager txManager(DataSource ds) {
        return new TxMeter(ds);
    }

    /**
     * 名字必须叫 {@code taskExecutor}，或者它是唯一的 {@code TaskExecutor}。
     * 这里两个条件都满足 —— Day 1 那个静默回落，今天不许再出现。
     */
    @Bean
    public ThreadPoolTaskExecutor taskExecutor() {
        ThreadPoolTaskExecutor ex = new ThreadPoolTaskExecutor();
        ex.setCorePoolSize(2);
        ex.setMaxPoolSize(4);
        ex.setQueueCapacity(16);
        ex.setThreadNamePrefix("async-");
        return ex;
    }
}
