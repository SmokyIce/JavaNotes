package com.newt.java48.w08.day3.support;

/**
 * 一次「在异步线程里读变量」的结果：值和读它的线程名，一起带回来。
 *
 * <p>为什么要成对返回：只带值的话，输出里只能打「当前是 main」，
 * 看不出到底哪条线程读的 —— 而今天所有结论都建立在「值是哪条线程读到的」上面。
 */
public record Read(String value, String thread) {

    public String brief() {
        return value + "  @ " + thread;
    }
}
