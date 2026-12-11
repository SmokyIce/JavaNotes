package com.newt.java48.w09.support;

/**
 * 一条执行计划的「读数」。
 *
 * <p>H2 的 {@code EXPLAIN ANALYZE} 会在计划树里塞两种注释：
 * <pre>
 *   /* PUBLIC.IX_UID: UID = 42 *&#47;     &lt;- 用的是哪个访问路径
 *   /* scanCount: 101 *&#47;              &lt;- 这条路径一共扫了多少行
 * </pre>
 * {@code scanCount} 就是我们要的那一层可移植读数：它只回答「引擎摸了几行」，
 * 不掺缓存、不掺毫秒，也不依赖优化器的实现细节。
 * MySQL 上对应的是 {@code Handler_read_next} + {@code Handler_read_rnd_next}。
 */
public final class Plan {

    /** 访问路径，已去掉 PUBLIC. 前缀。tableScan 表示全表扫。 */
    public final String node;
    /** 扫描行数；-1 表示计划里没有 scanCount（例如 direct lookup）。 */
    public final long scan;
    /** 计划里出现 "index sorted"，说明排序被索引免掉了。 */
    public final boolean indexSorted;
    /** 计划里出现 "direct lookup"，说明连索引行都没逐条扫。 */
    public final boolean directLookup;
    /** 原始计划文本，落盘取证用。 */
    public final String raw;

    Plan(String node, long scan, boolean indexSorted, boolean directLookup, String raw) {
        this.node = node;
        this.scan = scan;
        this.indexSorted = indexSorted;
        this.directLookup = directLookup;
        this.raw = raw;
    }

    public boolean isTableScan() {
        return node.endsWith("tableScan");
    }

    public String scanText() {
        return scan < 0 ? "-" : String.valueOf(scan);
    }

    public String extra() {
        if (directLookup) return "direct lookup";
        if (indexSorted) return "index sorted";
        return "-";
    }
}
