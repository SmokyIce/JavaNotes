package com.newt.java48.w06.day3;

import org.aopalliance.aop.Advice;
import org.aopalliance.intercept.MethodInterceptor;
import org.aopalliance.intercept.MethodInvocation;
import org.springframework.aop.ClassFilter;
import org.springframework.aop.MethodMatcher;
import org.springframework.aop.Pointcut;
import org.springframework.aop.PointcutAdvisor;
import org.springframework.aop.framework.ProxyFactory;

import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 手写一个 {@link PointcutAdvisor} + {@link MethodMatcher}：不用 {@code execution} 表达式，
 * 自己决定哪些方法被拦。
 *
 * <pre>
 *   S1  静态匹配：只看方法名，一次调用都不用看实参
 *   S2  isRuntime 的分水岭：静态版三参 matches 一次都不被调，动态版每次调用都调
 *   S3  真动态：同一个方法，短实参不进切面、长实参进
 *   S4  ClassFilter 返回 false：命中 0，安静得像没问题
 *   S5  1000 次调用：静态匹配算 1 次，动态匹配算 1000 次（缓存证据）
 * </pre>
 *
 * <p>为什么值得手写一遍：{@code args(String)} / {@code @args} 这类切点写完就完事，
 * 但它们会把整个切点变成「运行时切点」—— 源码里 {@code AspectJExpressionPointcut.isRuntime:353}
 * 就是 {@code mayNeedDynamicTest()}。S5 拿数字说清这笔开销从哪儿来。
 */
public class OwnAdvisor {

    static void sec(String s) {
        System.out.println();
        System.out.println("== " + s + " ==");
    }

    // ---------------------------------------------------------------- 靶子

    public static class Report {

        public String query(String sql) {
            return "rows:" + sql;
        }

        public String queryAll() {
            return "all";
        }

        public String update(String sql) {
            return "updated:" + sql;
        }

        public String dump() {
            return "dump";
        }
    }

    // ---------------------------------------------------------------- 增强

    static class Counter implements MethodInterceptor {

        final AtomicInteger in = new AtomicInteger();

        @Override
        public Object invoke(MethodInvocation mi) throws Throwable {
            in.incrementAndGet();
            return mi.proceed();
        }
    }

    /** 静态匹配：只看方法名，永远不需要实参。 */
    static class QueryPrefix implements MethodMatcher {

        final AtomicInteger staticHit = new AtomicInteger();
        final AtomicInteger runtimeAsked = new AtomicInteger();

        @Override
        public boolean matches(Method method, Class<?> targetClass) {
            staticHit.incrementAndGet();
            return method.getName().startsWith("query");
        }

        @Override
        public boolean isRuntime() {
            return false;
        }

        @Override
        public boolean matches(Method method, Class<?> targetClass, Object... args) {
            // 按 MethodMatcher 的约定，isRuntime() 返回 false 时这个方法永远不会被调 —— S2 验证它
            runtimeAsked.incrementAndGet();
            return true;
        }
    }

    /** 动态匹配：静态部分只放行 update，真正的判断要看实参长度。 */
    static class LongSqlUpdater implements MethodMatcher {

        final AtomicInteger staticHit = new AtomicInteger();
        final AtomicInteger runtimeAsked = new AtomicInteger();
        static final int MIN_LEN = 6;

        @Override
        public boolean matches(Method method, Class<?> targetClass) {
            staticHit.incrementAndGet();
            return method.getName().equals("update");
        }

        @Override
        public boolean isRuntime() {
            return true;
        }

        @Override
        public boolean matches(Method method, Class<?> targetClass, Object... args) {
            runtimeAsked.incrementAndGet();
            if (args == null || args.length != 1 || !(args[0] instanceof String)) {
                return false;
            }
            return ((String) args[0]).length() >= MIN_LEN;
        }
    }

    // ---------------------------------------------------------------- 组装

    static PointcutAdvisor advisor(final MethodMatcher mm, final Advice advice, final ClassFilter cf) {
        return new PointcutAdvisor() {
            @Override
            public Advice getAdvice() {
                return advice;
            }

            @Override
            public boolean isPerInstance() {
                return false;
            }

            @Override
            public Pointcut getPointcut() {
                return new Pointcut() {
                    @Override
                    public ClassFilter getClassFilter() {
                        return cf;
                    }

                    @Override
                    public MethodMatcher getMethodMatcher() {
                        return mm;
                    }
                };
            }
        };
    }

    static Object proxy(Object target, MethodMatcher mm, Counter counter) {
        ProxyFactory pf = new ProxyFactory(target);
        pf.addAdvisor(advisor(mm, counter, ClassFilter.TRUE));
        return pf.getProxy();
    }

    public static void main(String[] args) {
        System.out.println("OwnAdvisor · 手写 PointcutAdvisor + MethodMatcher");

        // ============================================================ S1
        sec("S1 静态匹配：方法名以 query 开头");
        Counter c1 = new Counter();
        QueryPrefix qm = new QueryPrefix();
        Report r1 = (Report) proxy(new Report(), qm, c1);
        qm.staticHit.set(0);
        c1.in.set(0);
        r1.query("select 1");
        r1.queryAll();
        r1.update("update t set a=1");
        r1.dump();
        System.out.println("  四次调用（query / queryAll / update / dump）后 counter = " + c1.in.get());
        System.out.println("  -> 命中 2/4。update 和 dump 被静默跳过 —— 没有日志、没有异常，");
        System.out.println("     和 Day 2 的 within(接口) 是同一个病：切点只是一个返回 false 的 boolean");

        // ============================================================ S2
        sec("S2 isRuntime 的分水岭");
        System.out.println("  静态版（isRuntime=false）：静态 matches 被调 " + qm.staticHit.get()
                + " 次，三参 matches 被调 " + qm.runtimeAsked.get() + " 次");
        System.out.println("  -> 四个方法各问一次静态匹配（2 个命中、2 个不命中，都只问一次），");
        System.out.println("     三参 matches 一次都没被调 —— 这就是 MethodMatcher 的约定：");
        System.out.println("     isRuntime() 返回 false 时，3 参 matches 永远不会被调用（接口注释原文）");

        Counter c2 = new Counter();
        LongSqlUpdater lm = new LongSqlUpdater();
        Report r2 = (Report) proxy(new Report(), lm, c2);
        lm.staticHit.set(0);
        lm.runtimeAsked.set(0);
        r2.update("update t set a=1");   // 17 字符 → 进
        r2.update("x");                  // 1 字符 → 不进
        r2.update("delete from t");      // 13 字符 → 进
        System.out.println();
        System.out.println("  动态版（isRuntime=true）：静态 matches " + lm.staticHit.get()
                + " 次，三参 matches " + lm.runtimeAsked.get() + " 次");
        System.out.println("  -> 静态只问 1 次（update 这一个方法），三参问了 3 次 —— 每调一次问一次");
        System.out.println("     静态匹配的结果被缓存了，动态判断没人能替它缓存");

        // ============================================================ S3
        sec("S3 真动态：同一个方法，实参不同结论不同");
        Counter c3 = new Counter();
        LongSqlUpdater lm3 = new LongSqlUpdater();
        Report r3 = (Report) proxy(new Report(), lm3, c3);
        c3.in.set(0);
        String a = r3.update("x");
        int afterShort = c3.in.get();
        String b = r3.update("select * from orders");
        int afterLong = c3.in.get();
        System.out.println("  update(\"x\")                    = " + a + "   切面增量 = " + afterShort);
        System.out.println("  update(\"select * from orders\") = " + b + "   切面增量 = " + (afterLong - afterShort));
        System.out.println("  -> 这是 args(...) / @args 能做到「按实参决定拦不拦」的原因，");
        System.out.println("     也是它贵的原因：每次调用都要重新算一遍（ReflectiveMethodInvocation:168-180 那段 if/else）");

        // ============================================================ S4
        sec("S4 ClassFilter 返回 false");
        Counter c4 = new Counter();
        QueryPrefix qm4 = new QueryPrefix();
        ProxyFactory pf4 = new ProxyFactory(new Report());
        pf4.addAdvisor(advisor(qm4, c4, (ClassFilter) clazz -> false));
        Report r4 = (Report) pf4.getProxy();
        qm4.staticHit.set(0);
        c4.in.set(0);
        r4.query("select 1");
        r4.queryAll();
        System.out.println("  两次 query 之后 counter = " + c4.in.get()
                + "，静态 matches 被调 " + qm4.staticHit.get() + " 次");
        System.out.println("  -> ClassFilter 先拦一道，连 MethodMatcher 都不问了（DefaultAdvisorChainFactory:66 的短路）");
        System.out.println("     所以「一个切面配了但完全不生效」还有第三个原因：类没说对");

        // ============================================================ S5
        sec("S5 1000 次调用：静态算几次、动态算几次");
        Counter cs = new Counter();
        QueryPrefix qs = new QueryPrefix();
        Report rs = (Report) proxy(new Report(), qs, cs);
        qs.staticHit.set(0);
        qs.runtimeAsked.set(0);
        for (int i = 0; i < 1000; i++) {
            rs.query("q" + i);
        }
        System.out.println("  静态版 1000 次 query -> 静态 matches " + qs.staticHit.get()
                + " 次，三参 matches " + qs.runtimeAsked.get() + " 次，切面进 " + cs.in.get() + " 次");

        Counter cd = new Counter();
        LongSqlUpdater ld = new LongSqlUpdater();
        Report rd = (Report) proxy(new Report(), ld, cd);
        ld.staticHit.set(0);
        ld.runtimeAsked.set(0);
        for (int i = 0; i < 1000; i++) {
            rd.update("update t set a=" + i);
        }
        System.out.println("  动态版 1000 次 update -> 静态 matches " + ld.staticHit.get()
                + " 次，三参 matches " + ld.runtimeAsked.get() + " 次，切面进 " + cd.in.get() + " 次");
        System.out.println("  -> 1 vs 1，全在 methodCache 里（AdvisedSupport 按 Method 做 key）；");
        System.out.println("     1 vs 1000，动态部分每次调用都要重算。这就是「能写 execution 就别写 args」的量化版");

        System.out.println();
        System.out.println("一句话：切点 = ClassFilter + MethodMatcher；"
                + "isRuntime() 决定这份判断能不能缓存，写错它不会报错，只会每调一次多算一次。");
    }
}
