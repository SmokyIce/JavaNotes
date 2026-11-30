package com.newt.java48.w06.day4.probe;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * 一个没有接口、构造器有副作用的类 —— 专供两件事取证：
 * <ol>
 *   <li>没有接口 → Spring 自动退回 CGLIB，不用你配；</li>
 *   <li>构造器跑几次 → 证明 Spring 用 Objenesis 绕过了构造器（只 1 次）。</li>
 * </ol>
 *
 * <p>计数放在静态字段里，所以断言「== 1」之前必须先 {@link #CONSTRUCTED}{@code .set(0)}。
 */
public class Built {

    public static final AtomicInteger CONSTRUCTED = new AtomicInteger();

    public Built() {
        CONSTRUCTED.incrementAndGet();
    }

    public String tag() {
        return "built";
    }
}
