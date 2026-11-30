package com.newt.java48.w06.day4.probe;

/**
 * 靶子实现。方法体刻意写得「没有副作用」——除了 {@code boom} / {@code fail}，
 * 这样断言只需要看返回值，不用去数别的状态。
 */
public class LedgerImpl implements Ledger {

    @Override
    public String label() {
        return "L";
    }

    @Override
    public StringBuilder buf() {
        // 每次给新的一个，避免多个断言共用同一个可变对象
        return new StringBuilder("A");
    }

    @Override
    public int number() {
        return 100;
    }

    @Override
    public void boom() {
        throw new IllegalArgumentException("boom-arg");
    }

    @Override
    public String fail() {
        throw new IllegalStateException("fail-state");
    }
}
