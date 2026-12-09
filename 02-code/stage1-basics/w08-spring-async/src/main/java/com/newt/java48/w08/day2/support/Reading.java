package com.newt.java48.w08.day2.support;

/**
 * 一次异步调用进来时抄下来的四个读数 —— 少一个都可能把「另一个事务」当成「接上了」。
 *
 * @param thread   方法体所在线程（唯一不会说谎的判据）
 * @param active   {@code isActualTransactionActive()}，问的是<b>当前线程</b>的 ThreadLocal
 * @param txName   {@code getCurrentTransactionName()}，有事务时是「类名.方法名」
 * @param bound    当前线程在数据源上绑的连接（没有就是 null）
 * @param writeConn 这次真正用来写库的连接
 */
public record Reading(String thread, boolean active, String txName, String bound, String writeConn) {

    /** 打印用：字段顺序固定，方便截图和逐行对撞。 */
    public String brief() {
        return String.format("线程=%-8s active=%-5s 事务名=%-9s 绑定=%-9s 写入=%s",
                thread, active, txName == null ? "null" : txName, bound, writeConn);
    }
}
