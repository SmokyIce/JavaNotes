package com.newt.java48.w07.day1.support;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 一条以毫秒为刻度的时间线。
 *
 * <p>事务的传播行为没法靠「最后数据对不对」看出来 —— P1 和 P2 都会留下一些行。
 * 能看出来的只有<b>顺序</b>：谁先 begin、谁挂起了谁、谁先提交、外层什么时候回来。
 * 所以每件事都打一个相对时间戳，事后把两条时间线摆在一起比。
 *
 * <p>为什么不用 {@code System.currentTimeMillis()}：这里量的是「差几百微秒」，
 * 毫秒精度会把顺序抹平。{@code nanoTime()} 才有分辨率，而且它才是量间隔该用的时钟。
 */
public final class Trace {

    private static long t0 = System.nanoTime();
    private static final List<String> LINES = new ArrayList<>();

    private Trace() {
    }

    public static void start() {
        t0 = System.nanoTime();
        LINES.clear();
    }

    public static void log(String what) {
        LINES.add(String.format(Locale.ROOT, "%+9.3f ms  %s", (System.nanoTime() - t0) / 1_000_000.0, what));
    }

    public static List<String> lines() {
        return LINES;
    }
}
