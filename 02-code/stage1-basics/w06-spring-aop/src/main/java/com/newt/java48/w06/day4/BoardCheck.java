package com.newt.java48.w06.day4;

import com.newt.java48.w06.day1.Greeting;
import com.newt.java48.w06.day1.GreetingImpl;
import com.newt.java48.w06.day1.PlainJob;
import com.newt.java48.w06.day1.TraceAspect;
import com.newt.java48.w06.day2.PointcutMatrix;
import com.newt.java48.w06.day2.shop.Cart;
import com.newt.java48.w06.day2.shop.Shop;
import com.newt.java48.w06.day2.stock.Warehouse;
import com.newt.java48.w06.day4.probe.Built;
import com.newt.java48.w06.day4.probe.Ledger;
import com.newt.java48.w06.day4.probe.LedgerImpl;
import org.aopalliance.intercept.MethodInterceptor;
import org.aopalliance.intercept.MethodInvocation;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.aop.Advisor;
import org.springframework.aop.ClassFilter;
import org.springframework.aop.MethodMatcher;
import org.springframework.aop.Pointcut;
import org.springframework.aop.framework.Advised;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.aop.support.AopUtils;
import org.springframework.aop.support.DefaultPointcutAdvisor;
import org.springframework.aop.support.NameMatchMethodPointcut;
import org.springframework.beans.factory.BeanNotOfRequiredTypeException;
import org.springframework.beans.factory.NoSuchBeanDefinitionException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.core.Ordered;
import org.springframework.core.SpringVersion;
import org.springframework.cglib.proxy.Enhancer;
import org.springframework.cglib.proxy.NoOp;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * W06 Day 4 · 封板自检：把四天口述过的结论，逐条变成「跑一遍能对上的断言」。
 *
 * <p>前三天每个论点都是一段独立 Demo，靠眼睛看输出（Day 1 的 189 行、Day 2 的 288 行、Day 3 的 171 行）；
 * 今天反过来 —— 先写期望值，再让程序告诉你哪条对不上。封板的标准不是「笔记写完了」，
 * 而是「换个 JDK / 换个 Spring 小版本，有东西会告诉你哪个数字过期了」。
 *
 * <p>七段对应笔记里的七块结论：
 * <ol>
 *   <li><b>S1 代理身份</b> —— 代理在 <b>S2 切点矩阵</b> —— 八种切点各命中几；</li>
 *   <li><b>S3 通知能力</b> —— 谁能改结果、谁静默跳过；</li>
 *   <li><b>S4 顺序</b> —— `@Order` 谁在外层、不写时按什么排；</li>
 *   <li><b>S5 CGLIB</b> —— 父类是谁、final 静默、构造器只跑一次；</li>
 *   <li><b>S6 mini AOP</b> —— 裸 `ProxyFactory` 的四条边界；</li>
 *   <li><b>S7 交接</b> —— `@Transactional` 失效三形态的拦截计数。</li>
 * </ol>
 *
 * <p><b>写断言的三条自我约束</b>（前三天栽过的地方）：
 * <ul>
 *   <li>不许断言会抖的值：`$ProxyN` 编号、`$$&lt;hash&gt;`、时间戳、线程数、耗时 ——
 *       只断言「类型关系」和「计数」；</li>
 *   <li>每个「0 次」都必须配一个「1 次」的对照，否则 0 次可能只是链没穿上；</li>
 *   <li>静态字段先归零再计数：`TraceAspect` / `Built.CONSTRUCTED` / `Recorder` 的列表都是全局的。</li>
 * </ul>
 */
public class BoardCheck {

    private static final List<String> RESULTS = new ArrayList<>();
    private static int failed = 0;

    public static void main(String[] args) throws Exception {
        System.out.println("W06 封板自检 · Spring " + SpringVersion.getVersion()
                + " / JDK " + System.getProperty("java.version"));
        System.out.println();

        section1ProxyIdentity();
        section2PointcutMatrix();
        section3AdvicePower();
        section4Order();
        section5Cglib();
        section6MiniAop();
        section7TxHandoff();
        section8Board();

        if (failed > 0) {
            System.out.println();
            System.out.println("封板失败：" + failed + " 条断言不成立 —— 先别把状态改成 🟩。");
            System.exit(1);
        }
    }

    // ================================================================== S1 代理身份

    /** exposeProxy=true 才能用 `AopContext.currentProxy()`；默认 JDK 代理（目标有接口）。 */
    @Configuration
    @EnableAspectJAutoProxy(exposeProxy = true)
    static class ExposeConfig {
        @Bean
        public Greeting greeting() {
            return new GreetingImpl();
        }

        @Bean
        public TraceAspect traceAspect() {
            return new TraceAspect();
        }
    }

    static void section1ProxyIdentity() throws Exception {
        head("S1 代理身份（Day 1）");

        TraceAspect.reset();
        Greeting manual = new GreetingImpl();
        String manualRet = manual.hi("S1");

        check("手工 new 出来的对象不是 AOP 代理", !AopUtils.isAopProxy(manual));
        check("手工 new 的对象调 hi() 后切面计数仍为 0",
                "hi S1".equals(manualRet) && TraceAspect.BEFORE.get() == 0,
                "before=" + TraceAspect.BEFORE.get());

        AnnotationConfigApplicationContext ctx =
                new AnnotationConfigApplicationContext(ExposeConfig.class);
        TraceAspect.reset();
        Greeting bean = ctx.getBean(Greeting.class);
        Object target = ((Advised) bean).getTargetSource().getTarget();

        check("容器里放的是 JDK 动态代理",
                AopUtils.isAopProxy(bean) && AopUtils.isJdkDynamicProxy(bean),
                bean.getClass().getSimpleName());
        check("代理 ≠ 真身，真身的类型是 GreetingImpl",
                bean != target && target instanceof GreetingImpl,
                "target=" + target.getClass().getSimpleName());
        check("getBean(GreetingImpl.class) 抛 NoSuchBeanDefinitionException",
                throwsType(NoSuchBeanDefinitionException.class, () -> ctx.getBean(GreetingImpl.class)));
        check("getBean(\"greeting\", GreetingImpl.class) 抛 BeanNotOfRequiredTypeException",
                throwsType(BeanNotOfRequiredTypeException.class,
                        () -> ctx.getBean("greeting", GreetingImpl.class)));

        TraceAspect.reset();
        bean.outer("S1");
        check("this.hi() —— before 只进 1 次", TraceAspect.BEFORE.get() == 1,
                "before=" + TraceAspect.BEFORE.get() + " " + TraceAspect.intercepted());

        TraceAspect.reset();
        bean.outerViaSelf("S1");
        check("self.hi() —— before 进 2 次", TraceAspect.BEFORE.get() == 2,
                "before=" + TraceAspect.BEFORE.get() + " " + TraceAspect.intercepted());

        TraceAspect.reset();
        bean.outerViaAopContext("S1");
        check("AopContext.currentProxy().hi() —— before 进 2 次",
                TraceAspect.BEFORE.get() == 2,
                "before=" + TraceAspect.BEFORE.get());
        ctx.close();
    }

    // ================================================================== S2 切点矩阵

    /**
     * 用 Day 2 原样的 `PointcutMatrix`（八个切点各一个 `@Before`）+ 同一份 10 次调用脚本，
     * 断言就是笔记里那张表。{@code proxyTargetClass = true} 与 Day 2 保持一致 ——
     * 否则 `plain()`（不在接口里）在 JDK 代理下调不到，矩阵会缺一格。
     */
    @Configuration(proxyBeanMethods = false)
    @EnableAspectJAutoProxy(proxyTargetClass = true)
    static class PointcutConfig {
        @Bean
        public Shop shop() {
            return new Shop();
        }

        @Bean
        public Cart cart() {
            return new Cart();
        }

        @Bean
        public Warehouse warehouse() {
            return new Warehouse();
        }

        @Bean
        public PointcutMatrix pointcutMatrix() {
            return new PointcutMatrix();
        }
    }

    static void section2PointcutMatrix() {
        head("S2 切点矩阵（Day 2）");

        AnnotationConfigApplicationContext ctx =
                new AnnotationConfigApplicationContext(PointcutConfig.class);
        Shop shop = ctx.getBean(Shop.class);
        Cart cart = ctx.getBean(Cart.class);
        Warehouse wh = ctx.getBean(Warehouse.class);

        PointcutMatrix.clear();
        PointcutMatrix.recording = true;
        shop.buy("apple");
        shop.buy((Object) "apple");
        shop.buy("apple", 3);
        shop.count();
        shop.tagged();
        shop.plain();
        cart.add("pear");
        cart.size();
        wh.stock("sku-1");
        shop.toString();
        PointcutMatrix.recording = false;

        hits("execution buy(String)", 1);
        hits("execution buy(Object)", 1);
        hits("within(Shop) 单类", 6);
        hits("within(shop..*) 整包", 8);
        hits("within(Buyer) 接口", 0);
        hits("args(String)", 4);
        hits("args(String,..)", 5);
        hits("@annotation(Traced)", 1);
        ctx.close();
    }

    private static void hits(String key, int expect) {
        List<String> got = PointcutMatrix.HITS.get(key);
        int n = got == null ? -1 : got.size();
        String name = expect == 0
                ? key + " 命中 0 次（写窄了，且不报错）"
                : key + " 命中 " + expect + " 次";
        check(name, n == expect, "实测 " + n);
    }

    // ================================================================== S3 通知能力

    /** 五个通知里最容易被想当然的两种，加上唯一有 `proceed()` 的那一种。 */
    @Aspect
    static class MutationAspect {
        @AfterReturning(pointcut = "execution(* com.newt.java48.w06.day4.probe.LedgerImpl.label(..))",
                returning = "ret")
        public void replace(String ret) {
            ret = "REPLACED";               // 只改了局部引用
        }

        @AfterReturning(pointcut = "execution(* com.newt.java48.w06.day4.probe.LedgerImpl.buf(..))",
                returning = "sb")
        public void mutate(StringBuilder sb) {
            sb.append("!");                 // 改的是共用对象
        }
    }

    @Aspect
    static class TypeMismatchAspect {
        static final AtomicInteger HIT = new AtomicInteger();

        @AfterReturning(pointcut = "execution(* com.newt.java48.w06.day4.probe.LedgerImpl.number(..))",
                returning = "ret")
        public void wantsString(String ret) {
            HIT.incrementAndGet();          // 永远进不来：number() 返回 int
        }
    }

    @Aspect
    static class SwallowAspect {
        static final AtomicInteger COUNT = new AtomicInteger();

        @AfterThrowing(pointcut = "execution(* com.newt.java48.w06.day4.probe.LedgerImpl.boom(..))",
                throwing = "ex")
        public void see(IllegalArgumentException ex) {
            COUNT.incrementAndGet();        // 看到了，但改变不了「异常继续抛」
        }
    }

    @Aspect
    static class AroundAspect {
        @Around("execution(* com.newt.java48.w06.day4.probe.LedgerImpl.fail(..))")
        public Object swallow(ProceedingJoinPoint pjp) {
            try {
                return pjp.proceed();
            } catch (Throwable t) {
                return "swallowed";         // 唯一吞得掉的写法
            }
        }
    }

    @Configuration(proxyBeanMethods = false)
    @EnableAspectJAutoProxy
    static class AdviceConfig {
        @Bean
        public Ledger ledger() {
            return new LedgerImpl();
        }

        @Bean
        public MutationAspect mutationAspect() {
            return new MutationAspect();
        }

        @Bean
        public TypeMismatchAspect typeMismatchAspect() {
            return new TypeMismatchAspect();
        }

        @Bean
        public SwallowAspect swallowAspect() {
            return new SwallowAspect();
        }

        @Bean
        public AroundAspect aroundAspect() {
            return new AroundAspect();
        }
    }

    static void section3AdvicePower() {
        head("S3 通知能力（Day 2）");

        TypeMismatchAspect.HIT.set(0);
        SwallowAspect.COUNT.set(0);

        AnnotationConfigApplicationContext ctx =
                new AnnotationConfigApplicationContext(AdviceConfig.class);
        Ledger ledger = ctx.getBean(Ledger.class);

        check("@AfterReturning 换引用无效（String 还是 L）", "L".equals(ledger.label()));
        check("@AfterReturning 改对象内部有效（A 变 A!）", "A!".equals(ledger.buf().toString()));

        int n = ledger.number();
        check("returning 类型接不住 → 通知静默跳过（不报错、不执行）",
                n == 100 && TypeMismatchAspect.HIT.get() == 0,
                "返回值=" + n + " 通知执行=" + TypeMismatchAspect.HIT.get());

        boolean thrown = false;
        try {
            ledger.boom();
        } catch (IllegalArgumentException e) {
            thrown = true;
        }
        check("@AfterThrowing 吞不掉异常（调用方照样收到）",
                thrown && SwallowAspect.COUNT.get() == 1,
                "收到异常=" + thrown + " 通知执行=" + SwallowAspect.COUNT.get());

        check("@Around 是唯一能吞的（返回 swallowed）", "swallowed".equals(ledger.fail()));
        ctx.close();
    }

    // ================================================================== S4 顺序

    /**
     * 一个切面类、四个实例 —— 顺序靠构造参数里的 {@link Ordered} 值，不靠类上的 `@Order`。
     * 这样「谁先注册」和「谁 order 小」可以任意错开，正好用来证伪「按注册顺序」和「按名字」。
     */
    @Aspect
    static class Recorder implements Ordered {

        static final List<String> ENTER = Collections.synchronizedList(new ArrayList<>());
        static final List<String> EXIT = Collections.synchronizedList(new ArrayList<>());

        private final String name;
        private final int order;

        Recorder(String name, int order) {
            this.name = name;
            this.order = order;
        }

        @Override
        public int getOrder() {
            return order;
        }

        @Around("within(com.newt.java48.w06.day4.probe.LedgerImpl)")
        public Object around(ProceedingJoinPoint pjp) throws Throwable {
            ENTER.add(name);
            try {
                return pjp.proceed();
            } finally {
                EXIT.add(name);
            }
        }

        static void reset() {
            ENTER.clear();
            EXIT.clear();
        }
    }

    /** 注册顺序 beta(2) → alpha(1)：如果按注册顺序，进入应该是 [beta, alpha]。 */
    @Configuration(proxyBeanMethods = false)
    @EnableAspectJAutoProxy(proxyTargetClass = true)
    static class OrderConfig {
        @Bean
        public Recorder beta() {
            return new Recorder("beta", 2);
        }

        @Bean
        public Recorder alpha() {
            return new Recorder("alpha", 1);
        }

        @Bean
        public LedgerImpl ledger() {
            return new LedgerImpl();
        }
    }

    /** 两个都不写 order：同为 LOWEST_PRECEDENCE，注册 zeta → aaa，看是否按注册顺序。 */
    @Configuration(proxyBeanMethods = false)
    @EnableAspectJAutoProxy(proxyTargetClass = true)
    static class NoOrderConfig {
        @Bean
        public Recorder zeta() {
            return new Recorder("zeta", Ordered.LOWEST_PRECEDENCE);
        }

        @Bean
        public Recorder aaa() {
            return new Recorder("aaa", Ordered.LOWEST_PRECEDENCE);
        }

        @Bean
        public LedgerImpl ledger() {
            return new LedgerImpl();
        }
    }

    static void section4Order() {
        head("S4 切面顺序（Day 2）");

        Recorder.reset();
        AnnotationConfigApplicationContext ctx =
                new AnnotationConfigApplicationContext(OrderConfig.class);
        ctx.getBean(LedgerImpl.class).label();
        check("@Order 数字小的在外层（注册顺序相反也照样）",
                List.of("alpha", "beta").equals(Recorder.ENTER),
                "进入 " + Recorder.ENTER);
        check("退出顺序整体翻转（先进后出）",
                List.of("beta", "alpha").equals(Recorder.EXIT),
                "退出 " + Recorder.EXIT);
        ctx.close();

        Recorder.reset();
        AnnotationConfigApplicationContext ctx2 =
                new AnnotationConfigApplicationContext(NoOrderConfig.class);
        ctx2.getBean(LedgerImpl.class).label();
        check("都不写 order 时按注册顺序（zeta 先注册就先进）",
                List.of("zeta", "aaa").equals(Recorder.ENTER),
                "进入 " + Recorder.ENTER);
        ctx2.close();
    }

    // ================================================================== S5 CGLIB

    @Aspect
    static class BuiltAspect {
        @Before("within(com.newt.java48.w06.day4.probe.Built)")
        public void before(JoinPoint jp) {
            // 只为让 Built 成为「有顾问的 Bean」，从而必须被 CGLIB 代理
        }
    }

    @Configuration(proxyBeanMethods = false)
    @EnableAspectJAutoProxy(proxyTargetClass = true)
    static class CglibConfig {
        @Bean
        public Greeting greeting() {
            return new GreetingImpl();
        }

        @Bean
        public PlainJob plainJob() {
            return new PlainJob();
        }

        @Bean
        public Built built() {
            return new Built();
        }

        @Bean
        public TraceAspect traceAspect() {
            return new TraceAspect();
        }

        @Bean
        public BuiltAspect builtAspect() {
            return new BuiltAspect();
        }
    }

    static void section5Cglib() {
        head("S5 CGLIB（Day 1 + Day 2）");

        try {
            Enhancer e = new Enhancer();
            e.setSuperclass(String.class);
            e.setCallback(NoOp.INSTANCE);        // 不设 callback 会先撞 NPE，把真正的错盖住
            e.create();
            check("final 类不能生成子类", false, "没有报错");
        } catch (IllegalArgumentException ex) {
            String msg = String.valueOf(ex.getMessage());
            check("final 类不能生成子类（Cannot subclass final class）",
                    msg.contains("Cannot subclass final class"), msg);
        }

        Built.CONSTRUCTED.set(0);
        TraceAspect.reset();
        AnnotationConfigApplicationContext ctx =
                new AnnotationConfigApplicationContext(CglibConfig.class);

        Greeting g = ctx.getBean(Greeting.class);
        check("proxyTargetClass=true 时父类就是目标类",
                g.getClass().getSuperclass() == GreetingImpl.class,
                g.getClass().getSuperclass().getSimpleName());

        PlainJob job = ctx.getBean(PlainJob.class);
        check("没有接口的类自动 CGLIB（不用配）",
                AopUtils.isCglibProxy(job) && job.getClass().getSuperclass() == PlainJob.class,
                job.getClass().getSuperclass().getSimpleName());

        TraceAspect.reset();
        job.run();
        int afterRun = TraceAspect.BEFORE.get();
        TraceAspect.reset();
        job.sealed();
        int afterSealed = TraceAspect.BEFORE.get();
        check("普通方法被拦 1 次，final 方法 0 次（且不报错）",
                afterRun == 1 && afterSealed == 0,
                "run=" + afterRun + " sealed=" + afterSealed);

        Built built = ctx.getBean(Built.class);
        check("被增强的 Built 构造器只跑 1 次（Objenesis 绕过构造器）",
                AopUtils.isCglibProxy(built) && Built.CONSTRUCTED.get() == 1,
                "isCglib=" + AopUtils.isCglibProxy(built) + " 构造次数=" + Built.CONSTRUCTED.get());
        ctx.close();
    }

    // ================================================================== S6 mini AOP

    /** 容器外的靶子：有接口，所以默认走 JDK 代理 —— 和容器里的行为一模一样。 */
    interface Service {
        String place(String s);

        String cancel();

        String list();

        String query();

        Repo repoRef();
    }

    interface Repo {
        String name();
    }

    static class JdbcRepo implements Repo {
        @Override
        public String name() {
            return "jdbc";
        }
    }

    static class Desk implements Service {
        @Autowired
        Repo repo;

        @Override
        public String place(String s) {
            return "placed:" + s;
        }

        @Override
        public String cancel() {
            return "canceled";
        }

        @Override
        public String list() {
            return "listed";
        }

        @Override
        public String query() {
            return "queried";
        }

        @Override
        public Repo repoRef() {
            return repo;
        }
    }

    @Configuration(proxyBeanMethods = false)
    static class DeskConfig {
        @Bean
        public Service desk() {
            return new Desk();
        }

        @Bean
        public Repo repo() {
            return new JdbcRepo();
        }
    }

    /** 数「进链几次」，顺带记方法名。 */
    static class Count implements MethodInterceptor {
        final AtomicInteger n = new AtomicInteger();
        final List<String> names = Collections.synchronizedList(new ArrayList<>());

        @Override
        public Object invoke(MethodInvocation mi) throws Throwable {
            n.incrementAndGet();
            names.add(mi.getMethod().getName());
            return mi.proceed();
        }

        void reset() {
            n.set(0);
            names.clear();
        }
    }

    /** 往顺序表里写自己名字的拦截器 —— 用来证明链的先后。 */
    static class Tag implements MethodInterceptor {
        private final String name;
        private final List<String> sink;

        Tag(String name, List<String> sink) {
            this.name = name;
            this.sink = sink;
        }

        @Override
        public Object invoke(MethodInvocation mi) throws Throwable {
            sink.add(name);
            return mi.proceed();
        }
    }

    /**
     * 手写的 `MethodMatcher`：`isRuntime()` 是个可以现场拨动的开关，
     * 静态匹配 / 三参匹配各配一个计数器 —— 这就是「能不能缓存」的量化取证。
     */
    static class CountingMatcher implements MethodMatcher {
        final AtomicInteger statics = new AtomicInteger();
        final AtomicInteger dynamics = new AtomicInteger();
        private final boolean runtime;

        CountingMatcher(boolean runtime) {
            this.runtime = runtime;
        }

        @Override
        public boolean matches(Method method, Class<?> targetClass) {
            statics.incrementAndGet();
            return method.getName().startsWith("query");
        }

        @Override
        public boolean isRuntime() {
            return runtime;
        }

        @Override
        public boolean matches(Method method, Class<?> targetClass, Object... args) {
            dynamics.incrementAndGet();
            return true;
        }
    }

    private static Pointcut pointcutOf(MethodMatcher mm, ClassFilter cf) {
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

    static void section6MiniAop() {
        head("S6 mini AOP（Day 3）");

        Count count = new Count();
        Desk target = new Desk();
        ProxyFactory pf = new ProxyFactory(target);
        pf.addAdvice(count);
        Service proxy = (Service) pf.getProxy();

        count.reset();
        String r = proxy.place("S6");
        check("容器不在场也能织进去（main 里 new 的目标，place 进链 1 次）",
                "placed:S6".equals(r) && count.n.get() == 1,
                "进链=" + count.n.get());
        check("原对象不是代理、包出来的才是",
                !AopUtils.isAopProxy(target) && AopUtils.isAopProxy(proxy));

        Advisor advisor = ((Advised) proxy).getAdvisors()[0];
        check("addAdvice 就是 addAdvisor(DefaultPointcutAdvisor + Pointcut.TRUE)",
                advisor instanceof DefaultPointcutAdvisor
                        && ((DefaultPointcutAdvisor) advisor).getPointcut() == Pointcut.TRUE,
                advisor.getClass().getSimpleName());

        count.reset();
        String s = proxy.toString();
        int toStringHits = count.n.get();
        count.reset();
        proxy.hashCode();
        int hashCodeHits = count.n.get();
        count.reset();
        proxy.equals(proxy);
        int equalsHits = count.n.get();
        check("Object 三个方法不是一类：toString +1、hashCode +0、equals +0",
                toStringHits == 1 && hashCodeHits == 0 && equalsHits == 0,
                toStringHits + "/" + hashCodeHits + "/" + equalsHits);

        Count c2 = new Count();
        NameMatchMethodPointcut nmp = new NameMatchMethodPointcut();
        nmp.addMethodName("place");
        ProxyFactory pf2 = new ProxyFactory(new Desk());
        pf2.addAdvisor(new DefaultPointcutAdvisor(nmp, c2));
        Service p2 = (Service) pf2.getProxy();
        p2.place("x");
        p2.cancel();
        p2.list();
        check("NameMatchMethodPointcut 只拦 place（三次调用进链 1 次）",
                c2.n.get() == 1, "进链=" + c2.n.get());

        List<String> order = Collections.synchronizedList(new ArrayList<>());
        DefaultPointcutAdvisor advA = new DefaultPointcutAdvisor(Pointcut.TRUE, new Tag("A", order));
        advA.setOrder(2);
        DefaultPointcutAdvisor advB = new DefaultPointcutAdvisor(Pointcut.TRUE, new Tag("B", order));
        advB.setOrder(1);
        ProxyFactory pf3 = new ProxyFactory(new Desk());
        pf3.addAdvisor(advA);
        pf3.addAdvisor(advB);
        ((Service) pf3.getProxy()).cancel();
        check("裸 ProxyFactory 里 setOrder 白写，链就是插入顺序（A 先加就在外层）",
                List.of("A", "B").equals(order), order.toString());

        CountingMatcher stat = new CountingMatcher(false);
        ProxyFactory pf4 = new ProxyFactory(new Desk());
        pf4.addAdvisor(new DefaultPointcutAdvisor(pointcutOf(stat, ClassFilter.TRUE), new Count()));
        Service p4 = (Service) pf4.getProxy();
        for (int i = 0; i < 1000; i++) {
            p4.query();
        }
        check("isRuntime=false：1000 次调用只算 1 次，三参 matches 永不调用",
                stat.statics.get() == 1 && stat.dynamics.get() == 0,
                "静态=" + stat.statics.get() + " 三参=" + stat.dynamics.get());

        CountingMatcher dyn = new CountingMatcher(true);
        ProxyFactory pf5 = new ProxyFactory(new Desk());
        pf5.addAdvisor(new DefaultPointcutAdvisor(pointcutOf(dyn, ClassFilter.TRUE), new Count()));
        Service p5 = (Service) pf5.getProxy();
        for (int i = 0; i < 1000; i++) {
            p5.query();
        }
        check("isRuntime=true：1000 次调用算 1000 次（没有缓存）",
                dyn.statics.get() == 1 && dyn.dynamics.get() == 1000,
                "静态=" + dyn.statics.get() + " 三参=" + dyn.dynamics.get());

        CountingMatcher never = new CountingMatcher(false);
        ProxyFactory pf6 = new ProxyFactory(new Desk());
        pf6.addAdvisor(new DefaultPointcutAdvisor(pointcutOf(never, c -> false), new Count()));
        ((Service) pf6.getProxy()).place("x");
        check("ClassFilter=false 时连 MethodMatcher 都不问（静态匹配 0 次）",
                never.statics.get() == 0, "静态=" + never.statics.get());

        Service wrapped = (Service) new ProxyFactory(new Desk()).getProxy();
        AnnotationConfigApplicationContext ctx =
                new AnnotationConfigApplicationContext(DeskConfig.class);
        Service fromCtx = ctx.getBean(Service.class);
        check("代理不做注入：裸对象和包了代理的都是 repo=null，容器里的才是 jdbc",
                ((Desk) target).repoRef() == null
                        && wrapped.repoRef() == null
                        && fromCtx.repoRef() != null
                        && "jdbc".equals(fromCtx.repoRef().name()),
                "裸=" + target.repoRef() + " 包=" + wrapped.repoRef()
                        + " 容器=" + fromCtx.repoRef());
        ctx.close();
    }

    // ================================================================== S7 交接 W07

    static void section7TxHandoff() {
        head("S7 交接 W07：@Transactional 失效三形态（只看拦截器进没进）");

        int[] c = TxShape.counts();
        check("形态 1 自调用 this.pay()：pay 被拦 0 次，对照 1 次",
                c[0] == 0 && c[1] == 1, "形态=" + c[0] + " 对照=" + c[1]);
        check("形态 2 方法不在接口里 refund()：0 次，对照 1 次",
                c[2] == 0 && c[3] == 1, "形态=" + c[2] + " 对照=" + c[3]);
        check("形态 3 final 方法 audit()：0 次，对照 1 次",
                c[4] == 0 && c[5] == 1, "形态=" + c[4] + " 对照=" + c[5]);
    }

    // ================================================================== S8 封板表

    static void section8Board() {
        System.out.println();
        System.out.println("=== S8. 封板表 ===");
        for (String r : RESULTS) {
            System.out.println("  " + r);
        }
        System.out.println();
        System.out.println("  " + (RESULTS.size() - failed) + " / " + RESULTS.size() + " 条通过");
    }

    // ================================================================== 工具

    private static void head(String s) {
        System.out.println("=== " + s + " ===");
    }

    private static void check(String name, boolean ok, String detail) {
        RESULTS.add((ok ? "[PASS] " : "[FAIL] ") + name + (detail == null || detail.isEmpty()
                ? "" : "   (" + detail + ")"));
        if (!ok) {
            failed++;
        }
        System.out.println("    " + (ok ? "✓ " : "✗ ") + name
                + (detail == null || detail.isEmpty() ? "" : "   " + detail));
    }

    private static void check(String name, boolean ok) {
        check(name, ok, "");
    }

    private interface Thrower {
        Object get();
    }

    /** 「这个调用必须抛某类异常」—— 断言的是异常类型，不是文案（文案会跟版本变）。 */
    private static boolean throwsType(Class<? extends Throwable> type, Thrower call) {
        try {
            call.get();
            return false;
        } catch (Throwable t) {
            return type.isInstance(t);
        }
    }
}
