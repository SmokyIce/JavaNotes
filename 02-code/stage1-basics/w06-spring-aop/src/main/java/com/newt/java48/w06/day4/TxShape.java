package com.newt.java48.w06.day4;

import com.newt.java48.w06.day4.tx.Order;
import com.newt.java48.w06.day4.tx.OrderImpl;
import com.newt.java48.w06.day4.tx.TxCounter;
import org.springframework.aop.framework.Advised;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.aop.support.AopUtils;

/**
 * W06 → W07 的交接件：{@code @Transactional} 失效的三种形态，各自对上一份 AOP 实测。
 *
 * <p>三种形态其实是同一句话的三个侧面 —— <b>拦截器没进，事务当然没开</b>：
 *
 * <pre>
 *   形态 1  自调用      this.pay()          字节码是 invokevirtual，落在真身上
 *   形态 2  方法不在接口里 refund()           JDK 代理造出来的类里根本没有这个方法
 *   形态 3  final 方法  audit()              CGLIB 生成子类也覆写不了
 * </pre>
 *
 * <p>每一形态都配一个<b>对照组</b>：同一个代理、同一个拦截器，调一个「正常」的方法必须进 1 次。
 * 没有对照的 0 次毫无意义 —— 可能整条链压根没穿上（那是第四种故障，叫「代理没生效」）。
 *
 * <p>{@link #counts()} 按 {@code [形态1, 对照1, 形态2, 对照2, 形态3, 对照3]} 的顺序返回六个计数，
 * {@code day4.BoardCheck} 拿它做断言；{@code main} 拿它写人话。一份实现，两个消费者。
 */
public class TxShape {

    public static void main(String[] args) throws Exception {
        System.out.println("TxShape · @Transactional 失效的三种形态（拦截器视角）");
        System.out.println();

        System.out.println("== S1 自调用：this.pay() ==");
        System.out.println("  proxy.place() 里写着 this.pay()");
        System.out.println("    pay  被拦 " + selfCall() + " 次      <- 形态 1");
        System.out.println("    place 被拦 1 次（外层是别人调的，当然进）");
        System.out.println("  对照：proxy.pay() 被拦 " + selfControl() + " 次");
        System.out.println("  -> 同一行代码，从外面调就有事务，从里面调就没有。");

        System.out.println();
        System.out.println("== S2 方法不在接口里：refund() ==");
        OrderImpl raw = new OrderImpl();
        ProxyFactory pf = new ProxyFactory(raw);
        TxCounter tx = new TxCounter();
        pf.addAdvice(tx);
        Object proxy = pf.getProxy();
        System.out.println("  代理类            = " + AopUtils.isJdkDynamicProxy(proxy)
                + "（isJdkDynamicProxy）");
        System.out.println("  proxy instanceof OrderImpl = " + (proxy instanceof OrderImpl));
        try {
            OrderImpl wrong = (OrderImpl) proxy;
            System.out.println("  强转成功了（不该发生）：" + wrong.getClass().getName());
        } catch (ClassCastException e) {
            System.out.println("  强转 -> " + e.getClass().getSimpleName() + ": " + e.getMessage());
        }
        System.out.println("  只能绕到真身上调 refund(),被拦 " + hiddenCall() + " 次     <- 形态 2");
        System.out.println("  对照：proxy.pay() 被拦 " + hiddenControl() + " 次");
        System.out.println("  -> 「加了 @Transactional 却没事务」的第二条路：注解写在了接口外的方法上。");

        System.out.println();
        System.out.println("== S3 final 方法：audit() ==");
        System.out.println("  CGLIB 代理下调 final audit(),被拦 " + finalCall() + " 次          <- 形态 3");
        System.out.println("  对照：同一个代理调 pay(),被拦 " + finalControl() + " 次");
        System.out.println("  -> 启动不报错、调用不报错、事务就是没开。三种形态里最难查的一种。");

        System.out.println();
        System.out.println("交接 W07：三种形态都发生在「代理这一层」—— 拦截器没进，");
        System.out.println("所以换真的 TransactionInterceptor 结论也一样；W07 要验的是进去之后回不回滚。");
    }

    // ---------------------------------------------------------------- 一份实现，两个消费者

    /** {形态1, 对照1, 形态2, 对照2, 形态3, 对照3} —— 六个数都是「被拦次数」。 */
    public static int[] counts() {
        return new int[]{selfCall(), selfControl(), hiddenCall(), hiddenControl(),
                finalCall(), finalControl()};
    }

    // 形态 1：this.pay() —— 被拦 0
    private static int selfCall() {
        TxCounter tx = new TxCounter();
        Order proxy = (Order) jdkProxy(new OrderImpl(), tx);
        tx.reset();
        proxy.place("S1");
        return tx.countOf("pay");
    }

    private static int selfControl() {
        TxCounter tx = new TxCounter();
        Order proxy = (Order) jdkProxy(new OrderImpl(), tx);
        tx.reset();
        proxy.pay("S1");
        return tx.countOf("pay");
    }

    // 形态 2：方法不在接口里 —— 只能绕过代理，被拦 0
    private static int hiddenCall() {
        TxCounter tx = new TxCounter();
        Object proxy = jdkProxy(new OrderImpl(), tx);
        tx.reset();
        try {
            OrderImpl raw = (OrderImpl) ((Advised) proxy).getTargetSource().getTarget();
            raw.refund("S2");
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        return tx.countOf("refund");
    }

    private static int hiddenControl() {
        TxCounter tx = new TxCounter();
        Order proxy = (Order) jdkProxy(new OrderImpl(), tx);
        tx.reset();
        proxy.pay("S2");
        return tx.countOf("pay");
    }

    // 形态 3：final 方法 —— 被拦 0
    private static int finalCall() {
        TxCounter tx = new TxCounter();
        OrderImpl proxy = (OrderImpl) cglibProxy(new OrderImpl(), tx);
        tx.reset();
        proxy.audit("S3");
        return tx.countOf("audit");
    }

    private static int finalControl() {
        TxCounter tx = new TxCounter();
        OrderImpl proxy = (OrderImpl) cglibProxy(new OrderImpl(), tx);
        tx.reset();
        proxy.pay("S3");
        return tx.countOf("pay");
    }

    // ---------------------------------------------------------------- 工具

    /** 目标有接口 + 默认配置 ⇒ JDK 代理（和容器里的行为一致，只是没有容器）。 */
    private static Object jdkProxy(Object target, TxCounter tx) {
        ProxyFactory pf = new ProxyFactory(target);
        pf.addAdvice(tx);
        return pf.getProxy();
    }

    /** 强制 CGLIB —— 对应 Spring Boot 2.x 起的默认值 {@code proxyTargetClass=true}。 */
    private static Object cglibProxy(Object target, TxCounter tx) {
        ProxyFactory pf = new ProxyFactory(target);
        pf.setProxyTargetClass(true);
        pf.addAdvice(tx);
        return pf.getProxy();
    }
}
