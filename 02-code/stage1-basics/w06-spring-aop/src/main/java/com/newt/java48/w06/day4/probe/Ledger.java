package com.newt.java48.w06.day4.probe;

/**
 * Day 4 封板自检用的靶子接口。
 *
 * <p>五个方法正好各占一种「通知能力边界」：
 * <pre>
 *   label()   返回 String       -> @AfterReturning 换引用无效
 *   buf()     返回 StringBuilder -> @AfterReturning 改对象内部有效
 *   number()  返回 int          -> returning 声明 String 时静默跳过
 *   boom()    抛 IAE            -> @AfterThrowing 吞不掉
 *   fail()    抛 ISE            -> @Around 才吞得掉
 * </pre>
 */
public interface Ledger {

    String label();

    StringBuilder buf();

    int number();

    void boom();

    String fail();
}
