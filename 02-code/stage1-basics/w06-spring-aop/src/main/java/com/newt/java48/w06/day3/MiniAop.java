package com.newt.java48.w06.day3;

import org.aopalliance.intercept.MethodInterceptor;
import org.aopalliance.intercept.MethodInvocation;
import org.springframework.aop.Advisor;
import org.springframework.aop.PointcutAdvisor;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.aop.support.AopUtils;
import org.springframework.aop.support.DefaultPointcutAdvisor;
import org.springframework.aop.support.NameMatchMethodPointcut;

import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 手写 mini AOP：把 {@code @EnableAspectJAutoProxy} 拿掉，只用
 * {@code ProxyFactory} + {@code MethodInterceptor} + {@code Advisor} 织进去。
 *
 * <pre>
 *   S1  裸代理：不经过容器，main 里 new 的目标对象也能被增强（反证 Day 1）
 *   S2  addAdvice 到底被包成了什么：一个「恒真切点」的 DefaultPointcutAdvisor
 *   S3  addAdvisor + NameMatchMethodPointcut：有条件增强，命中 1/3 且不报错
 *   S4  两条 advice 的顺序：插入顺序说了算，setOrder 在裸代理里被忽略
 *   S5  JDK 还是 CGLIB：同一句判据，只是 flag 的来源换了个地方
 * </pre>
 *
 * <p>为什么要写这一遍：前两天的所有魔法都在 {@code @Aspect} 后面。把注解拿掉还能织进去，
 * 说明注解只是语法糖；织不进去的地方，才是它真正替我们做的事 —— 扫包、排序、决定谁该被包。
 */
public class MiniAop {

    static void sec(String s) {
        System.out.println();
        System.out.println("== " + s + " ==");
    }

    // ---------------------------------------------------------------- 靶子

    public interface OrderService {
        String place(String sku);

        int cancel(int id);

        String list();
    }

    public static class OrderServiceImpl implements OrderService {

        final AtomicInteger calls = new AtomicInteger();

        @Override
        public String place(String sku) {
            calls.incrementAndGet();
            return "placed:" + sku;
        }

        @Override
        public int cancel(int id) {
            calls.incrementAndGet();
            return id;
        }

        @Override
        public String list() {
            calls.incrementAndGet();
            return "[]";
        }
    }

    /** 没有实现任何接口 —— 用来验证「无接口自动 CGLIB」这条判据的另一半。 */
    public static class PlainWorker {

        public String work() {
            return "done";
        }
    }

    // ---------------------------------------------------------------- 增强

    static class Tagger implements MethodInterceptor {

        final String tag;
        final AtomicInteger in = new AtomicInteger();

        Tagger(String tag) {
            this.tag = tag;
        }

        @Override
        public Object invoke(MethodInvocation mi) throws Throwable {
            in.incrementAndGet();
            System.out.println("    [" + tag + "] 进入 " + mi.getMethod().getName());
            return mi.proceed();
        }
    }

    public static void main(String[] args) {
        System.out.println("MiniAop · 不用 @Aspect，只用 ProxyFactory 把增强织进去");
        System.out.println("Spring = " + org.springframework.core.SpringVersion.getVersion());

        // ============================================================ S1
        sec("S1 裸代理：容器全程没有出现");
        OrderServiceImpl target = new OrderServiceImpl();
        Tagger t1 = new Tagger("T1");
        ProxyFactory pf1 = new ProxyFactory(target);
        pf1.addAdvice(t1);
        OrderService proxy1 = (OrderService) pf1.getProxy();

        System.out.println("  目标是 main 里 new 的，没有 ApplicationContext、没有 refresh、没有 BeanPostProcessor");
        System.out.println("  代理类       = " + proxy1.getClass().getName());
        System.out.println("  isAopProxy(target) = " + AopUtils.isAopProxy(target));
        System.out.println("  isAopProxy(proxy)  = " + AopUtils.isAopProxy(proxy1));
        String r = proxy1.place("A-1");
        System.out.println("  place(\"A-1\") = " + r + "   T1 计数 = " + t1.in.get());
        System.out.println("  -> Day 1 的结论要补一句：容器不是「造代理」的必要条件，它只是");
        System.out.println("     「替你扫出谁身上有切面、再顺手 new 一个 ProxyFactory」（S5 给源码行）");

        // ============================================================ S2
        sec("S2 addAdvice 被包成了什么");
        Advisor[] advisors = pf1.getAdvisors();
        for (Advisor a : advisors) {
            System.out.println("  advisor = " + a.getClass().getSimpleName()
                    + "   pointcut = " + ((PointcutAdvisor) a).getPointcut()
                    + "   advice = " + a.getAdvice().getClass().getSimpleName());
        }
        System.out.println("  -> addAdvice(x) 等价于 addAdvisor(new DefaultPointcutAdvisor(x))");
        System.out.println("     （AdvisedSupport:377 一路走到 :398 的 new DefaultPointcutAdvisor(advice)）");
        System.out.println("     而它默认带的切点是 Pointcut.TRUE —— 恒真，等于「全命中」");

        sec("S2b 三个业务方法 + Object 的三个方法，各自进不进拦截器");
        t1.in.set(0);
        proxy1.place("A-2");
        proxy1.cancel(7);
        proxy1.list();
        System.out.println("  三个业务方法之后 T1 = " + t1.in.get());
        int before = t1.in.get();
        String s = proxy1.toString();
        System.out.println("  toString()  -> " + s.substring(0, Math.min(28, s.length())) + "...  增量 = " + (t1.in.get() - before));
        before = t1.in.get();
        int h = proxy1.hashCode();
        System.out.println("  hashCode()  -> " + h + "  增量 = " + (t1.in.get() - before));
        before = t1.in.get();
        boolean eq = proxy1.equals(proxy1);
        System.out.println("  equals(self) -> " + eq + "  增量 = " + (t1.in.get() - before));
        System.out.println("  -> toString 走完整条链（它是普通 Object 方法，没人给它开后门）；");
        System.out.println("     equals / hashCode 被 JdkDynamicAopProxy:194·198 提前截走了");
        System.out.println("     （`!this.equalsDefined && AopUtils.isEqualsMethod(method)` → 直接 return equals(...)），");
        System.out.println("     所以它们既不进切面、也不会因为「代理包了一层」而入参错位");

        // ============================================================ S3
        sec("S3 addAdvisor + NameMatchMethodPointcut：有条件增强");
        OrderServiceImpl t2target = new OrderServiceImpl();
        Tagger t2 = new Tagger("T2");
        NameMatchMethodPointcut nmp = new NameMatchMethodPointcut();
        nmp.addMethodName("place");
        ProxyFactory pf2 = new ProxyFactory(t2target);
        pf2.addAdvisor(new DefaultPointcutAdvisor(nmp, t2));
        OrderService proxy2 = (OrderService) pf2.getProxy();

        t2.in.set(0);
        proxy2.place("B-1");
        proxy2.cancel(1);
        proxy2.list();
        System.out.println("  三次调用（place / cancel / list）后 T2 = " + t2.in.get());
        System.out.println("  -> 只有 place 命中。cancel / list 既不报错也没有任何提示，");
        System.out.println("     这就是 Day 2「切点写窄了」在代码层面的样子 —— 它只是一个 boolean");

        // ============================================================ S4
        sec("S4 两条 advice 的顺序：插入顺序 vs setOrder");
        OrderServiceImpl t3target = new OrderServiceImpl();
        Tagger first = new Tagger("FIRST-added  ");
        Tagger second = new Tagger("SECOND-added ");

        // 故意让「后加的」order 更小（1 < 2），看 order 在裸代理里算不算数
        DefaultPointcutAdvisor advA = new DefaultPointcutAdvisor(first);
        advA.setOrder(2);
        DefaultPointcutAdvisor advB = new DefaultPointcutAdvisor(second);
        advB.setOrder(1);

        ProxyFactory pf3 = new ProxyFactory(t3target);
        pf3.addAdvisor(advA);
        pf3.addAdvisor(advB);
        OrderService proxy3 = (OrderService) pf3.getProxy();
        System.out.println("  添加顺序 = [advA(order=2), advB(order=1)]");
        proxy3.place("C-1");
        System.out.println("  -> 先打印的是外层。这里 order 完全没起作用，链就是插入顺序：");
        System.out.println("     因为排序不在 AOP 链里做，而在容器的 AbstractAdvisorAutoProxyCreator:154 sortAdvisors 做");
        System.out.println("     （AnnotationAwareOrderComparator.sort(advisors)，Day 2 的 @Order 就是从这儿来的）");
        System.out.println("     addAdvice / addAdvisor 只是 addAdvisorInternal(pos, advisor)，一趟 ArrayList.add");

        // ============================================================ S5
        sec("S5 JDK 还是 CGLIB：flag 从哪儿来");
        System.out.println("  [a] ProxyFactory(target)，target 实现了 OrderService");
        ProxyFactory a = new ProxyFactory(new OrderServiceImpl());
        a.addAdvice(new Tagger("a"));
        Object pa = a.getProxy();
        System.out.println("      类名     = " + pa.getClass().getName());
        System.out.println("      实现的接口 = " + Arrays.toString(pa.getClass().getInterfaces()));
        System.out.println("      父类     = " + pa.getClass().getSuperclass().getName());
        System.out.println("      isJdkDynamicProxy = " + AopUtils.isJdkDynamicProxy(pa)
                + " / isCglibProxy = " + AopUtils.isCglibProxy(pa));

        System.out.println("  [b] 同一个 target，再 setProxyTargetClass(true)");
        ProxyFactory b = new ProxyFactory(new OrderServiceImpl());
        b.setProxyTargetClass(true);
        b.addAdvice(new Tagger("b"));
        Object pb = b.getProxy();
        System.out.println("      类名     = " + pb.getClass().getName());
        System.out.println("      父类     = " + pb.getClass().getSuperclass().getName());
        System.out.println("      instanceof OrderServiceImpl = " + (pb instanceof OrderServiceImpl));
        System.out.println("      isCglibProxy = " + AopUtils.isCglibProxy(pb));

        System.out.println("  [c] 目标没有接口（PlainWorker），什么都不设");
        ProxyFactory c = new ProxyFactory(new PlainWorker());
        c.addAdvice((MethodInterceptor) mi -> mi.proceed());
        Object pc = c.getProxy();
        System.out.println("      类名     = " + pc.getClass().getName());
        System.out.println("      isCglibProxy = " + AopUtils.isCglibProxy(pc));
        System.out.println("  -> 三种形态对应同一句判据：isProxyTargetClass() || hasNoUserSuppliedProxyInterfaces()");
        System.out.println("     [a] false && 有接口 → JDK；[b] true → CGLIB；[c] false 但零接口 → CGLIB");
        System.out.println("     和 Day 1 的 DefaultAopProxyFactory:58 是同一句话，区别只在 flag 谁给的：");
        System.out.println("     容器有 @EnableAspectJAutoProxy(proxyTargetClass)，裸代理只有 setProxyTargetClass()");

        System.out.println();
        System.out.println("一句话：@Aspect 不是必需品 —— ProxyFactory 一个 new、一个 addAdvisor 就能织；"
                + "注解真正替你做的是「扫包 + 排序 + 决定谁该被包」。");
    }
}
