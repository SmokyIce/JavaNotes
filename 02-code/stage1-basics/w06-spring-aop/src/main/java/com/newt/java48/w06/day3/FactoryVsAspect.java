package com.newt.java48.w06.day3;

import org.aopalliance.intercept.MethodInterceptor;
import org.aopalliance.intercept.MethodInvocation;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * {@code ProxyFactory} 和 {@code @EnableAspectJAutoProxy} 到底是不是一回事。
 *
 * <pre>
 *   S1  裸 ProxyFactory：默认 JDK / setProxyTargetClass(true) → CGLIB
 *   S2  容器：@EnableAspectJAutoProxy 的默认值与 proxyTargetClass=true
 *   S3  同一次调用、同一个数：手工织 vs @Aspect 织
 *   S4  手工代理不是容器：字段注入压根没发生
 *   S5  源码收口：@Aspect 的产物就是一个 ProxyFactory
 * </pre>
 *
 * <p>答案先给：是同一段代码，但**不是同一个作用域**。{@code ProxyFactory} 只管「我手上这一个对象」；
 * 注解管「容器里所有符合切点的 Bean」—— 因为注解那条路最后也是在
 * {@code AbstractAutoProxyCreator.createProxy:443} 里 {@code new ProxyFactory()}。
 */
public class FactoryVsAspect {

    static void sec(String s) {
        System.out.println();
        System.out.println("== " + s + " ==");
    }

    // ---------------------------------------------------------------- 靶子

    public interface PayService {
        String pay(String orderNo);

        String describeRepo();
    }

    public static class Repo {
        public String name() {
            return "jdbc";
        }
    }

    public static class PayServiceImpl implements PayService {

        @Autowired
        Repo repo;

        @Override
        @Watch
        public String pay(String orderNo) {
            return "paid:" + orderNo;
        }

        @Override
        public String describeRepo() {
            return repo == null ? "repo=null" : "repo=" + repo.name();
        }
    }

    // ---------------------------------------------------------------- 容器侧

    @Aspect
    public static class CountAspect {

        static final AtomicInteger N = new AtomicInteger();

        @Before("@annotation(com.newt.java48.w06.day3.Watch)")
        public void before() {
            N.incrementAndGet();
        }
    }

    static class Beans {

        @Bean
        public PayService payService() {
            return new PayServiceImpl();
        }

        @Bean
        public Repo repo() {
            return new Repo();
        }

        @Bean
        public CountAspect countAspect() {
            return new CountAspect();
        }
    }

    @Configuration(proxyBeanMethods = false)
    @EnableAspectJAutoProxy                      // 默认 proxyTargetClass = false
    static class JdkCfg extends Beans {
    }

    @Configuration(proxyBeanMethods = false)
    @EnableAspectJAutoProxy(proxyTargetClass = true)
    static class CglibCfg extends Beans {
    }

    // ---------------------------------------------------------------- 手工侧

    static class Tagger implements MethodInterceptor {

        final AtomicInteger in = new AtomicInteger();

        @Override
        public Object invoke(MethodInvocation mi) throws Throwable {
            in.incrementAndGet();
            return mi.proceed();
        }
    }

    public static void main(String[] args) {
        System.out.println("FactoryVsAspect · 手工织 vs 注解织");
        System.out.println("Spring = " + org.springframework.core.SpringVersion.getVersion());

        // ============================================================ S1
        sec("S1 裸 ProxyFactory：同一个 target，改一个 flag");
        ProxyFactory f1 = new ProxyFactory(new PayServiceImpl());
        f1.addAdvice((MethodInterceptor) MethodInvocation::proceed);
        Object p1 = f1.getProxy();
        System.out.println("  默认              : " + p1.getClass().getName());
        System.out.println("                      isJdkDynamicProxy = " + AopUtils.isJdkDynamicProxy(p1)
                + " / isCglibProxy = " + AopUtils.isCglibProxy(p1));
        System.out.println("                      instanceof PayServiceImpl = " + (p1 instanceof PayServiceImpl));

        ProxyFactory f2 = new ProxyFactory(new PayServiceImpl());
        f2.setProxyTargetClass(true);
        f2.addAdvice((MethodInterceptor) MethodInvocation::proceed);
        Object p2 = f2.getProxy();
        System.out.println("  setProxyTargetClass(true) : " + p2.getClass().getName());
        System.out.println("                      isCglibProxy = " + AopUtils.isCglibProxy(p2)
                + " / instanceof PayServiceImpl = " + (p2 instanceof PayServiceImpl));

        // ============================================================ S2
        sec("S2 容器：注解上的 proxyTargetClass");
        String jdkClass;
        String jdkRepo;
        try (AnnotationConfigApplicationContext ctx =
                     new AnnotationConfigApplicationContext(JdkCfg.class)) {
            PayService bean = ctx.getBean(PayService.class);
            jdkClass = bean.getClass().getName();
            jdkRepo = bean.describeRepo();
            System.out.println("  @EnableAspectJAutoProxy（默认）        : " + jdkClass);
            System.out.println("                      isJdkDynamicProxy = " + AopUtils.isJdkDynamicProxy(bean)
                    + " / isCglibProxy = " + AopUtils.isCglibProxy(bean));
        }

        String cglibClass;
        String cglibRepo;
        try (AnnotationConfigApplicationContext ctx =
                     new AnnotationConfigApplicationContext(CglibCfg.class)) {
            PayService bean = ctx.getBean(PayService.class);
            cglibClass = bean.getClass().getName();
            cglibRepo = bean.describeRepo();
            System.out.println("  @EnableAspectJAutoProxy(true)          : " + cglibClass);
            System.out.println("                      isCglibProxy = " + AopUtils.isCglibProxy(bean));
        }
        System.out.println("  -> 两者结果与 S1 完全同构：注解只是把同一个 boolean 提前放进了一个后处理器。");
        System.out.println("     源码那条链是 @EnableAspectJAutoProxy → AspectJAutoProxyRegistrar →");
        System.out.println("     AopConfigUtils.registerAspectJAnnotationAutoProxyCreatorIfNecessary →");
        System.out.println("     proxyTargetClass 最终落到 AdvisedSupport.isProxyTargetClass()");

        // ============================================================ S3
        sec("S3 同一次调用、同一个数");
        CountAspect.N.set(0);
        try (AnnotationConfigApplicationContext ctx =
                     new AnnotationConfigApplicationContext(JdkCfg.class)) {
            PayService bean = ctx.getBean(PayService.class);
            String ret = bean.pay("N-1");
            System.out.println("  @Aspect 织的 : pay(\"N-1\") = " + ret + "   计数器 = " + CountAspect.N.get());
        }
        Tagger tagger = new Tagger();
        ProxyFactory f3 = new ProxyFactory(new PayServiceImpl());
        f3.addAdvice(tagger);
        PayService manual = (PayService) f3.getProxy();
        String ret3 = manual.pay("N-1");
        System.out.println("  手工织的     : pay(\"N-1\") = " + ret3 + "   计数器 = " + tagger.in.get());
        System.out.println("  -> 同一个数、同一个返回值。差别只在「谁来 new 这个 ProxyFactory」:");
        System.out.println("     手工：你自己；注解：AbstractAutoProxyCreator 在 Bean 初始化的最后一步替你 new");

        // ============================================================ S4
        sec("S4 手工代理 ≠ 容器：字段注入压根没发生");
        PayServiceImpl raw = new PayServiceImpl();
        System.out.println("  手工 new 的原始对象        : " + raw.describeRepo());
        ProxyFactory f4 = new ProxyFactory(raw);
        f4.addAdvice(tagger);
        PayService manual4 = (PayService) f4.getProxy();
        System.out.println("  再套一层 ProxyFactory      : " + manual4.describeRepo());
        System.out.println("  容器里的那个               : " + jdkRepo);
        System.out.println("  -> 代理只加拦截，不做注入。依赖注入是容器在 populateBean 那一步干的（W05 Day 2），");
        System.out.println("     所以「手工 new + 包一层代理」永远拿不到 @Autowired 的东西 ——");
        System.out.println("     这也是为什么单测里 mock 掉了仓储、跑起来还是 NPE 的经典现场");

        // ============================================================ S5
        sec("S5 源码收口：@Aspect 的产物就是一个 ProxyFactory");
        System.out.println("  AbstractAutoProxyCreator.createProxy:436");
        System.out.println("    protected Object createProxy(Class<?> beanClass, @Nullable String beanName,");
        System.out.println("        @Nullable Object[] specificInterceptors, TargetSource targetSource) {");
        System.out.println("      ...");
        System.out.println("      ProxyFactory proxyFactory = new ProxyFactory();     // :443");
        System.out.println("      proxyFactory.copyFrom(this);");
        System.out.println("      ...");
        System.out.println("      proxyFactory.setTargetSource(targetSource);");
        System.out.println("  -> 一样的两步：new ProxyFactory + setTargetSource + addAdvisors。");
        System.out.println("     我们在 S1/S3 手写的那三行，容器在 createProxy 里原封不动做了一遍。");
        System.out.println();
        System.out.println("  于是三天连起来了：");
        System.out.println("    Day 1  代理在 wrapIfNecessary:328 被套上（postProcessAfterInitialization）");
        System.out.println("    Day 2  切点决定「谁进链」，写宽写窄都不报错");
        System.out.println("    Day 3  套的动作就是 new ProxyFactory + addAdvisor —— 没有第 4 种可能");

        System.out.println();
        System.out.println("一句话：@Aspect 是语法糖，糖纸底下是 ProxyFactory；"
                + "注解真正多做的三件事是扫包、排序（sortAdvisors:154）、以及决定谁该被包。");
    }
}
