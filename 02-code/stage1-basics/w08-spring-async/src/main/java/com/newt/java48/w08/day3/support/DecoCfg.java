package com.newt.java48.w08.day3.support;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskDecorator;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

/**
 * 补丁组：同样的池，多一个 {@link TaskDecorator} —— 上下文能过去，但这活儿是<b>你</b>干的。
 *
 * <p>为什么它能成：{@code decorate()} 是在<b>提交任务的那条线程</b>上调的（这里是 main），
 * 所以能顺手把 main 身上的上下文抓住；包装后的 {@code Runnable} 在<b>工作线程</b>里执行，
 * 先恢复、再跑、最后清理。三步缺一不可 —— 少最后一步，池子一复用就串味。
 *
 * <p>为什么不是「框架帮你继承」：{@code ThreadPoolTaskExecutor.initializeExecutor} 里
 * 把 {@code taskDecorator.decorate(...)} 挂在 {@code execute()} 上，这就是唯一的入口。
 * 没配它的时候，容器不会替你做任何事。
 */
@Configuration
@EnableAsync
@ComponentScan("com.newt.java48.w08.day3")
public class DecoCfg {

    @Bean
    public ThreadPoolTaskExecutor taskExecutor() {
        ThreadPoolTaskExecutor ex = CtxCfg.pool("dec-", 1);

        TaskDecorator carryContext = task -> {
            // 这一行在「谁提交」就在「谁的线程」上跑，抓的是提交方的上下文
            RequestAttributes captured = RequestContextHolder.getRequestAttributes();
            return () -> {
                RequestContextHolder.setRequestAttributes(captured);
                try {
                    task.run();
                }
                finally {
                    // 必须清：池线程是复用的，不清就把这次请求的 traceId 留给下一个任务
                    RequestContextHolder.resetRequestAttributes();
                }
            };
        };
        ex.setTaskDecorator(carryContext);
        return ex;
    }
}
