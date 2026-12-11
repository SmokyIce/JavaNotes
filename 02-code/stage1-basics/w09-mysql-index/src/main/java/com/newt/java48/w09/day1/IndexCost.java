package com.newt.java48.w09.day1;

import com.newt.java48.w09.support.Db;
import com.newt.java48.w09.support.Plan;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;

/**
 * 索引到底省了什么。
 *
 * <p>口径：只认 {@code scanCount}（扫了多少行），不认毫秒。毫秒会被缓存、被 JIT、
 * 被 15.6ms 的时钟精度骗；扫描行数是确定性的，同一份数据跑三遍一个数。
 *
 * <p>表：10 万行，{@code uid = i % 1000}（每个值 100 行），{@code stat = i % 3}（低选择性）。
 */
public class IndexCost {

    public static void main(String[] args) throws Exception {
        try (Connection c = Db.open("w09cost")) {
            Db.seed(c, 100_000);
            System.out.println("表 t：100000 行 / uid 每值 100 行 / stat 每值约 33334 行");

            sectionA(c);
            sectionB(c);
            sectionC(c);
            sectionD(c);
            sectionE(c);
            sectionF(c);
        }
    }

    /** A：同一个条件，建索引前后各量一次。 */
    private static void sectionA(Connection c) throws Exception {
        Db.title("A · 等值查询：索引省掉的是「摸过多少行」");
        String sql = "SELECT * FROM t WHERE uid = 42";

        Plan before = Db.explain(c, sql);
        int matched = Db.rows(c, sql);
        Db.note("建索引前：" + before.node + "，扫 " + before.scanText() + " 行");

        Db.index(c, "CREATE INDEX ix_uid ON t(uid)");
        Plan after = Db.explain(c, sql);
        Db.note("建索引后：" + after.node + "，扫 " + after.scanText() + " 行");

        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"no index", before.node, before.scanText(), String.valueOf(matched), ""});
        rows.add(new String[]{"ix_uid", after.node, after.scanText(), String.valueOf(matched), ""});
        Db.table(rows);

        Db.note("命中的都是 " + matched + " 行；扫描从 " + before.scanText()
                + " 掉到 " + after.scanText() + "，差 " + (before.scan - after.scan) + " 行。");
        Db.note("注意：扫描数 = 命中数 + 1。那个 +1 是定位到区间末尾要探一下，不是多扫了一条数据。");
    }

    /** B：范围查询扫的是「区间」不是「结果」。 */
    private static void sectionB(Connection c) throws Exception {
        Db.title("B · 范围查询：扫的是区间宽度，不是命中行数");
        String sql = "SELECT * FROM t WHERE uid BETWEEN 40 AND 45";
        Plan p = Db.explain(c, sql);
        int matched = Db.rows(c, sql);
        Db.note(sql + "  ->  " + p.node + "，扫 " + p.scanText() + " 行，命中 " + matched + " 行");

        String sql2 = "SELECT * FROM t WHERE uid = 40";
        Plan p2 = Db.explain(c, sql2);
        Db.note(sql2 + "  ->  " + p2.node + "，扫 " + p2.scanText() + " 行");

        Db.note("6 个值 × 100 行 = 600，加 1 就是 601 —— 范围把「6 段」连成「一整段」扫掉了。");
        Db.note("所以范围查询的代价跟「区间多宽」成正比，跟「命中几行」无关。范围开得越大越像全表。");
    }

    /** C：索引省的不只是扫描，还有排序。 */
    private static void sectionC(Connection c) throws Exception {
        Db.title("C · 排序：索引把「扫全表再排」变成「从头读 10 行」");
        String sql = "SELECT * FROM t ORDER BY uid LIMIT 10";
        Plan p = Db.explain(c, sql);
        Db.note("ix_uid 已存在：" + sql);
        Db.note("  ->  " + p.node + "，扫 " + p.scanText() + " 行，extra=" + p.extra());

        String sql2 = "SELECT * FROM t ORDER BY stat LIMIT 10";
        Plan p2 = Db.explain(c, sql2);
        Db.note("stat 上没有索引：" + sql2);
        Db.note("  ->  " + p2.node + "，扫 " + p2.scanText() + " 行，extra=" + p2.extra());

        Db.note("差别不只是 10 vs 100001：有索引那次的计划里多了一行 `index sorted`，");
        Db.note("意思是引擎按索引顺序直接读，压根没有排序这一步。没有索引就必须全读、再排、再取前 10。");
        Db.note("这就是 `ORDER BY ... LIMIT n` 上建索引收益最大（也是最容易被忽略）的原因。");
    }

    /** D：低选择性 —— 索引用了，但救不了。 */
    private static void sectionD(Connection c) throws Exception {
        Db.title("D · 低选择性：索引被用上了，扫的行数几乎没变");
        Db.index(c, "CREATE INDEX ix_stat ON t(stat)");
        String sql = "SELECT * FROM t WHERE stat = 1";
        Plan p = Db.explain(c, sql);
        int matched = Db.rows(c, sql);
        Db.note(sql + "  ->  " + p.node + "，扫 " + p.scanText() + " 行，命中 " + matched + " 行");

        String full = "SELECT * FROM t WHERE uid = 42";
        Plan fp = Db.explain(c, full);
        Db.note("对照（uid 上选择性高）：扫 " + fp.scanText() + " 行");

        Db.note("stat 只有 3 个取值，任何等值都命中三分之一 —— 索引只能把它从「10 万行」缩到「3.3 万行」。");
        Db.note("结论：索引的收益取决于「选择性」（不同值有多少），不是「有没有建」。");
        Db.note("教科书上说 MySQL 的优化器遇到这种情况会干脆放弃索引去全表扫（回表比顺序扫更贵）——");
        Db.note("这是本周没能验证的一条，先记着：H2 这里仍然走了索引，两边行为不一样，");
        Db.note("等拿到 MySQL 的账号再回头验，别把这条当成本周的实测结论。");
    }

    /** E：优化器自己会挑。 */
    private static void sectionE(Connection c) throws Exception {
        Db.title("E · 两个索引都在时，优化器自己挑选择性好的那个");
        String sql = "SELECT * FROM t WHERE stat = 1 AND uid = 5";
        Plan p = Db.explain(c, sql);
        int matched = Db.rows(c, sql);
        Db.note(sql + "  ->  " + p.node + "，扫 " + p.scanText() + " 行，命中 " + matched + " 行");
        Db.note("条件里同时有 stat（低选择性）和 uid（高选择性），计划选了 uid 那个 ——");
        Db.note("一个查询只会用一条索引（除非走索引合并），所以「哪个索引」本身就是优化器的一次选择。");
    }

    /** F：诚实地说清楚量不出来的那部分。 */
    private static void sectionF(Connection c) throws Exception {
        Db.title("F · 覆盖索引：H2 这一层量不出来（写清楚，别当结论）");
        Plan star = Db.explain(c, "SELECT * FROM t WHERE uid = 42");
        Plan covered = Db.explain(c, "SELECT uid FROM t WHERE uid = 42");
        Db.note("SELECT *   ->  " + star.node + "，扫 " + star.scanText() + " 行");
        Db.note("SELECT uid ->  " + covered.node + "，扫 " + covered.scanText() + " 行");

        Db.note("两次读数完全一样，计划节点也一样 —— 说明 H2 的 scanCount 不区分「有没有回表」。");
        Db.note("覆盖索引省的是一次次回到主表取其余列，那部分代价在 scanCount 里看不见。");
        Db.note("所以这条只能留到 MySQL 上验：看 EXPLAIN 的 Extra 有没有 `Using index`，");
        Db.note("或者对比 Handler_read_rnd_next（回表读）有没有涨。在 H2 上不许下这个结论。");
    }
}
