package com.newt.java48.w08.day1.support;

/**
 * 一条统一的时间线 + 一行「谁在什么时候干了什么」。
 *
 * 为什么不用 System.out.println 拼字符串：
 *   证据必须能对齐 —— 同一个毫秒起点，才敢说「A 比 B 晚」。
 * W07 踩过一次（两块电表各用各的 t0，顺序颠倒），这里只有一条时钟。
 */
public final class Beat {

    private static final long T0 = System.nanoTime();

    /** 批量压测时把逐条日志关掉，只看汇总 —— 否则一页全是「方法体开始」。 */
    public static boolean verbose = true;

    private Beat() {
    }

    /** 距程序启动的毫秒数，固定宽度的 ASCII，方便列对齐。 */
    public static String stamp() {
        long ms = (System.nanoTime() - T0) / 1_000_000L;
        return String.format("%5d", ms);
    }

    /** 当前线程名（判断「换没换线程」的唯一可靠依据）。 */
    public static String who() {
        return Thread.currentThread().getName();
    }

    public static void say(String tag, String msg) {
        if (!verbose) {
            return;
        }
        System.out.printf("%sms  %-14s [%-26s] %s%n", stamp(), tag, who(), msg);
    }

    public static void rule(String title) {
        System.out.println();
        System.out.println("──────── " + title + " ────────");
    }

    public static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        }
        catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** 按显示宽度补空格：一个汉字占两位，%-Ns 按字符数算会歪。 */
    public static String pad(String s, int width) {
        int w = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            w += (c >= 0x2E80) ? 2 : 1;
        }
        StringBuilder sb = new StringBuilder(s);
        for (int i = w; i < width; i++) {
            sb.append(' ');
        }
        return sb.toString();
    }

    /** 数一数「名字以某个前缀开头的活线程」有几个 —— 用来证明线程有没有被复用 / 回收。 */
    public static long liveThreads(String prefix) {
        return Thread.getAllStackTraces().keySet().stream()
                .filter(t -> t.getName().startsWith(prefix) && t.isAlive())
                .count();
    }
}
