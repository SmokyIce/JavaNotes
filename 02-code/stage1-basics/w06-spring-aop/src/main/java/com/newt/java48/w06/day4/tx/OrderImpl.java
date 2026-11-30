package com.newt.java48.w06.day4.tx;

/**
 * 订单实现 —— 三种失效形态各有专属方法。
 *
 * <pre>
 *   place()  -> 内部 this.pay()       形态 1：自调用，invokevirtual 直连真身
 *   refund() -> 不在接口里            形态 2：JDK 代理发不出这次调用
 *   audit()  -> final                形态 3：CGLIB 覆写不了，静默不拦
 * </pre>
 *
 * <p>{@code pay()} 同时是三种形态的「对照组」：它是接口里的、非 final 的、被外部直接调的，
 * 所以拦截器必然进 1 次。**没有对照组的 0 次不算证据** —— 可能整条链就没穿上。
 */
public class OrderImpl implements Order {

    @Override
    public String place(String sku) {
        // 同一行换成 this.pay 就是生产代码里最常见的写法，也是最常见的丢事务写法
        return "place[" + this.pay(sku) + "]";
    }

    @Override
    public String pay(String sku) {
        return "pay:" + sku;
    }

    /** 接口里没有它 —— JDK 代理下拿不到，CGLIB 下能调。 */
    public String refund(String sku) {
        return "refund:" + sku;
    }

    /** final —— CGLIB 生成子类也覆写不了。 */
    public final String audit(String sku) {
        return "audit:" + sku;
    }
}
