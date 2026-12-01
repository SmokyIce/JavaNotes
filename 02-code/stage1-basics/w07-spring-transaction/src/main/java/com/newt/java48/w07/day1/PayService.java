package com.newt.java48.w07.day1;

/**
 * 收银接口。注意两件事：
 *
 * <ol>
 *   <li>{@link #checkout} <b>故意不带</b> {@code @Transactional} —— 它是「外层」，用来演示自调用。</li>
 *   <li>所有方法都「先写一行、然后失败」，因为事务失效的症状不是「数据没进去」，
 *       而是 <b>失败之后脏数据留下了</b>。这是生产里最难发现的那种。</li>
 * </ol>
 */
public interface PayService {

    /** 正常事务方法：写一行然后抛未检查异常，应该整体回滚。 */
    void payThenFail(String tag);

    /** 外层方法：不标注解，内部 {@code this.payThenFail(...)} —— 自调用，注解在这一行失效。 */
    void checkout(String tag);

    /** 受检异常 + 默认 {@code @Transactional}：<b>会提交</b>（默认只滚 RuntimeException / Error）。 */
    void chargeChecked() throws Exception;

    /** 受检异常 + {@code rollbackFor = Exception.class}：回滚。 */
    void chargeCheckedFixed() throws Exception;
}
