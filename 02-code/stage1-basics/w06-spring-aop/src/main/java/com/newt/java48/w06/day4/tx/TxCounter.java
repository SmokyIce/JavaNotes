package com.newt.java48.w06.day4.tx;

import org.aopalliance.intercept.MethodInterceptor;
import org.aopalliance.intercept.MethodInvocation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 「事务拦截器」的替身：进一次 = 开一次事务。
 *
 * <p>为什么不用真的 {@code spring-tx}？因为本机没有数据库，`DataSourceTransactionManager`
 * 拿不到连接就抛异常，那样测出来的是「连不上库」而不是「事务有没有开」。
 * 而 {@code @Transactional} 失效的三种形态**全部发生在代理这一层** ——
 * 拦截器根本没被调用，后面事务管理器是什么样的都无所谓。
 * 用一个只会加一的方法拦截器，测的就是「这条链穿没穿上」，这正是 W06 的射程。
 *
 * <p>W07 会换真的 `TransactionInterceptor` 复核一遍：那时验的是「开了之后回不回滚」，
 * 和今天这件事是两个问题。
 */
public class TxCounter implements MethodInterceptor {

    public final AtomicInteger opened = new AtomicInteger();
    public final List<String> methods = Collections.synchronizedList(new ArrayList<>());

    @Override
    public Object invoke(MethodInvocation invocation) throws Throwable {
        opened.incrementAndGet();
        methods.add(invocation.getMethod().getName());
        return invocation.proceed();
    }

    public void reset() {
        opened.set(0);
        methods.clear();
    }

    /** 某个方法名被拦了几次。 */
    public int countOf(String name) {
        int n = 0;
        synchronized (methods) {
            for (String m : methods) {
                if (m.equals(name)) {
                    n++;
                }
            }
        }
        return n;
    }
}
