package com.newt.java48.w06.day4.tx;

/**
 * 订单接口 —— 「事务失效三形态」的靶子之一。
 *
 * <p>注意它<b>没有</b> {@code refund} / {@code audit}：那两个方法只在实现类上。
 * 这不是遗漏，是实验设计 —— 接口外的方法正是 {@code @Transactional} 失效的第二、第三种形态。
 */
public interface Order {

    String place(String sku);

    String pay(String sku);
}
