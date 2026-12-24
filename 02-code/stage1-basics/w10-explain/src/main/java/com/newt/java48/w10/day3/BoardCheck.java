package com.newt.java48.w10.day3;

import com.newt.java48.w10.support.Db;
import com.newt.java48.w10.support.Plan;

import java.lang.reflect.Field;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * W10 Day 3 · 封板自检：把 Day 1 / Day 2 的结论写成 35 条断言。
 *
 * <p>做法照 W05~W09：先写期望值，再让程序指出哪一条不成立。任一条不成立就 {@code exit=1}；
 * 换 H2 小版本时回归是自动的。
 *
 * <p>四段对应七格知识点：
 * <ol>
 *   <li><b>S1 列对号（4 条）</b> —— 8.0 的 12 列、老十列；H2 有对应的 5 列、待验的 7 列；
 *       H2 只接住三样（路径 / 扫描数 / 是否免排序），没有估算的 rows，也没有「候选索引」；</li>
 *   <li><b>S2 10 条案例（11 条）</b> —— C1~C10 的 scanned / matched / 访问路径 + 一条「扫描 = 命中 + 1」对账；</li>
 *   <li><b>S3 四条慢形状（15 条）</b> —— 大范围 / 低选择性 / 函数包列 / 深分页，每条「无索引 → 建索引 → 对症」；</li>
 *   <li><b>S4 边界现象（5 条）</b> —— 严格大于多扫边界一整组（三处各差 100）；OFFSET 系列 = OFFSET + LIMIT（无 +1）。</li>
 * </ol>
 *
 * <p><b>断言里不写会抖的值</b>：{@code PRIMARY_KEY_5} 这个自动索引名不进断言（只打印）；
 * 不钉计划文本里的条件顺序（W09 Day 3 栽过）；不钉毫秒。
 * <b>口径</b>：全部是 H2 2.2.224 实测；MySQL 栏（possible_keys / key_len / ref / filtered / 优化器放弃索引）
 * 一条都不进断言，仍是 {@code [待验]}。
 */
public class BoardCheck {

    private static final int ROWS = 100_000;
    private static final List<String> RESULTS = new ArrayList<>();
    private static int failed;

    public static void main(String[] args) throws Exception {
        System.out.println("W10 封板自检 · H2 2.2.224（lib/ 只有这一个 jar）/ JDK " + System.getProperty("java.version"));
        System.out.println("35 条断言：列对号 4 / 10 条案例 11 / 四条慢形状 15 / 边界现象 5");
        System.out.println("口径：全部是 H2 2.2.224 实测 scanCount / matched；MySQL 的列与优化器行为仍是 [待验]，不进断言");
        System.out.println();

        s1Columns();
        s2Cases();
        s3SlowShapes();
        s4Boundary();
        board();

        if (failed > 0) {
            System.out.println();
            System.out.println("封板失败：" + failed + " 条断言不成立 —— 先别把状态改成 🟩。");
            System.exit(1);
        }
    }

    // ================================================================== S1 列对号（Day 1）

    /** MySQL 8.0 EXPLAIN 的 12 列：列名 / 回答什么问题 / H2 对应读数 / 口径。 */
    private static final String[][] COLUMNS = {
            {"id", "查询块编号：同 id 属同一 SELECT", "无", "待验"},
            {"select_type", "SIMPLE / PRIMARY / SUBQUERY / DERIVED", "无", "待验"},
            {"table", "这一行在访问哪张表 / 派生表", "计划里的表 T", "可对"},
            {"partitions", "命中哪些分区（5.7+ 新增）", "无", "待验"},
            {"type", "怎么找：const/ref/range/index/ALL", "direct lookup / IX_XXX / tableScan", "粗对"},
            {"possible_keys", "哪些索引「可能能用」（候选）", "无", "待验"},
            {"key", "实际用了哪条索引；NULL=没用", "计划里的 IX_XXX", "可对"},
            {"key_len", "用了索引多少字节 -> 联合索引几列", "无", "待验"},
            {"ref", "索引列拿谁等值比：const/列/func", "无", "待验"},
            {"rows", "优化器「估算」要扫多少行", "scanCount（是实测值）", "仅量级"},
            {"filtered", "过滤后剩百分之几（估算）", "matched / scan 粗算", "待验"},
            {"Extra", "Using index/where/filesort/temporary", "index sorted / direct lookup", "部分可对"}
    };

    static void s1Columns() throws Exception {
        head("S1 列对号 · 8.0 的 EXPLAIN 是 12 列，H2 只接得住其中三样的读数");

        // S1-1 列名与顺序
        String[] names = new String[COLUMNS.length];
        for (int i = 0; i < COLUMNS.length; i++) names[i] = COLUMNS[i][0];
        List<String> old10 = new ArrayList<>();
        for (String n : names) {
            if (!n.equals("partitions") && !n.equals("filtered")) old10.add(n);
        }
        String expected12 = "id,select_type,table,partitions,type,possible_keys,key,key_len,ref,rows,filtered,Extra";
        String expected10 = "id,select_type,table,type,possible_keys,key,key_len,ref,rows,Extra";
        check("S1-1 12 列按 MySQL 8.0 的输出顺序；老十列 = 去掉 partitions / filtered 剩 10 列",
                String.join(",", names).equals(expected12)
                        && String.join(",", old10).equals(expected10)
                        && old10.size() == 10,
                "共 " + names.length + " 列，老十列 " + old10.size() + " 列");

        // S1-2 口径分布：H2 有对应 5 列、待验 7 列
        Set<String> mapped = new TreeSet<>();
        Set<String> pending = new TreeSet<>();
        Set<String> exact = new TreeSet<>();
        for (String[] col : COLUMNS) {
            if (col[3].equals("待验")) pending.add(col[0]); else {
                mapped.add(col[0]);
                if (col[3].equals("可对")) exact.add(col[0]);
            }
        }
        check("S1-2 H2 有对应的只有 5 列（table / key 可对，type 粗对，rows 仅量级，Extra 部分可对）；其余 7 列待验",
                mapped.equals(new TreeSet<>(List.of("table", "type", "key", "rows", "Extra")))
                        && exact.equals(new TreeSet<>(List.of("table", "key")))
                        && pending.equals(new TreeSet<>(List.of("id", "select_type", "partitions",
                        "possible_keys", "key_len", "ref", "filtered")))
                        && mapped.size() == 5 && pending.size() == 7,
                "有对应=" + mapped + " 待验=" + pending);

        // S1-3 H2 只接住三样：Plan 的字段里没有估算类
        Set<String> fields = new LinkedHashSet<>();
        boolean hasEstimateField = false;
        for (Field f : Plan.class.getDeclaredFields()) {
            fields.add(f.getName());
            if (f.getName().toLowerCase().matches(".*(rows|estimate|cost|filtered|keylen).*")) {
                hasEstimateField = true;
            }
        }
        try (Connection c = Db.open("w10board_s1")) {
            Db.seed(c, ROWS);
            Db.index(c, "CREATE INDEX ix_uid ON t(uid)");
            Db.index(c, "CREATE INDEX ix_stat ON t(stat)");

            Plan uid42 = Db.explain(c, "SELECT * FROM t WHERE uid = 42");
            boolean rawHasScanCount = uid42.raw.contains("scanCount: 101");
            boolean rawHasRows = uid42.raw.toLowerCase().contains("rows");
            check("S1-3 H2 只接住三样读数（node 路径 / scan 扫描数 / indexSorted 免排序），Plan 里没有任何估算字段；计划原文只有 scanCount: 101，没有 rows",
                    fields.equals(new LinkedHashSet<>(List.of("node", "scan", "indexSorted", "directLookup", "raw")))
                            && !hasEstimateField && rawHasScanCount && !rawHasRows,
                    "Plan 字段=" + fields + " 原文含 scanCount:101=" + rawHasScanCount + " 含 rows=" + rawHasRows);

            // S1-4 H2 没有「候选索引」：两个索引都在时，计划原文只出现被选中的那条
            Plan both = Db.explain(c, "SELECT * FROM t WHERE stat = 1 AND uid = 42");
            String raw = both.raw.toUpperCase();
            check("S1-4 H2 没有「候选索引」这个概念：stat = 1 AND uid = 42 两个索引都在，计划原文只出现 IX_UID、不出现 IX_STAT（possible_keys 只能等 MySQL）",
                    both.node.startsWith("IX_UID") && both.scan == 101
                            && raw.contains("IX_UID") && !raw.contains("IX_STAT"),
                    "node=" + both.node + " scan=" + both.scan + " 原文含IX_STAT=" + raw.contains("IX_STAT"));
        }
    }

    // ================================================================== S2 10 条案例（Day 1）

    static void s2Cases() throws Exception {
        head("S2 10 条案例 · C1~C10 的 H2 实测读数（与 W09 Day 1 同一批数字）");
        try (Connection c = Db.open("w10board_s2")) {
            Db.seed(c, ROWS);
            Db.index(c, "CREATE INDEX ix_uid ON t(uid)");
            Db.index(c, "CREATE INDEX ix_code ON t(code)");
            Db.index(c, "CREATE INDEX ix_abc ON t(a,b,cc)");
            Db.index(c, "CREATE INDEX ix_stat ON t(stat)");

            int[][] reads = new int[10][2];   // [i][0]=scan, [i][1]=matched，留给 S2-11 对账

            String sql1 = "SELECT * FROM t WHERE cc = 7";
            Plan p1 = Db.explain(c, sql1);
            reads[0] = new int[]{(int) p1.scan, Db.rows(c, sql1)};
            check("S2-1  C1 全表 cc = 7：tableScan 扫 100001、命中 1000",
                    p1.isTableScan() && p1.scan == 100001 && reads[0][1] == 1000,
                    "node=" + p1.node + " scan=" + p1.scan + " matched=" + reads[0][1]);

            String sql2 = "SELECT * FROM t WHERE id = 42";
            Plan p2 = Db.explain(c, sql2);
            reads[1] = new int[]{(int) p2.scan, Db.rows(c, sql2)};
            check("S2-2  C2 主键等值 id = 42：不走全表、扫描 2、命中 1（主键索引也守「扫描 = 命中 + 1」；自动索引名只打印不进断言）",
                    !p2.isTableScan() && p2.scan == 2 && reads[1][1] == 1,
                    "node=" + p2.node + " scan=" + p2.scan + " matched=" + reads[1][1]);

            String sql3 = "SELECT * FROM t WHERE uid = 42";
            Plan p3 = Db.explain(c, sql3);
            reads[2] = new int[]{(int) p3.scan, Db.rows(c, sql3)};
            check("S2-3  C3 二级等值 uid = 42：走 IX_UID 扫 101、命中 100",
                    p3.node.startsWith("IX_UID") && p3.scan == 101 && reads[2][1] == 100,
                    "node=" + p3.node + " scan=" + p3.scan + " matched=" + reads[2][1]);

            String sql4 = "SELECT * FROM t WHERE uid BETWEEN 40 AND 45";
            Plan p4 = Db.explain(c, sql4);
            reads[3] = new int[]{(int) p4.scan, Db.rows(c, sql4)};
            check("S2-4  C4 范围 BETWEEN 40 AND 45：走 IX_UID 扫 601、命中 600",
                    p4.node.startsWith("IX_UID") && p4.scan == 601 && reads[3][1] == 600,
                    "node=" + p4.node + " scan=" + p4.scan + " matched=" + reads[3][1]);

            String sql5 = "SELECT * FROM t WHERE a = 1 AND cc = 1";
            Plan p5 = Db.explain(c, sql5);
            reads[4] = new int[]{(int) p5.scan, Db.rows(c, sql5)};
            check("S2-5  C5 跳列 a = 1 AND cc = 1：走 IX_ABC 扫 1001（与只用 a 一样）、命中 10（cc 只过滤不定位）",
                    p5.node.startsWith("IX_ABC") && p5.scan == 1001 && reads[4][1] == 10,
                    "node=" + p5.node + " scan=" + p5.scan + " matched=" + reads[4][1]);

            String sql6 = "SELECT * FROM t WHERE UPPER(code) = '42'";
            Plan p6 = Db.explain(c, sql6);
            reads[5] = new int[]{(int) p6.scan, Db.rows(c, sql6)};
            check("S2-6  C6 函数包列 UPPER(code) = '42'：tableScan 扫 100001、命中 1",
                    p6.isTableScan() && p6.scan == 100001 && reads[5][1] == 1,
                    "node=" + p6.node + " scan=" + p6.scan + " matched=" + reads[5][1]);

            String sql7 = "SELECT * FROM t WHERE code LIKE '42%'";
            Plan p7 = Db.explain(c, sql7);
            reads[6] = new int[]{(int) p7.scan, Db.rows(c, sql7)};
            check("S2-7  C7 前缀 LIKE code LIKE '42%'：走 IX_CODE 扫 1113、命中 1111（基本 1:1）",
                    p7.node.startsWith("IX_CODE") && p7.scan == 1113 && reads[6][1] == 1111,
                    "node=" + p7.node + " scan=" + p7.scan + " matched=" + reads[6][1]);

            String sql8 = "SELECT * FROM t ORDER BY uid LIMIT 10";
            Plan p8 = Db.explain(c, sql8);
            reads[7] = new int[]{(int) p8.scan, Db.rows(c, sql8)};
            check("S2-8  C8 排序 + LIMIT：ORDER BY uid LIMIT 10 走 IX_UID 扫 10、命中 10，计划里 index sorted",
                    p8.node.startsWith("IX_UID") && p8.scan == 10 && reads[7][1] == 10 && p8.indexSorted,
                    "node=" + p8.node + " scan=" + p8.scan + " matched=" + reads[7][1] + " extra=" + p8.extra());

            String sql9 = "SELECT * FROM t WHERE stat = 1";
            Plan p9 = Db.explain(c, sql9);
            reads[8] = new int[]{(int) p9.scan, Db.rows(c, sql9)};
            check("S2-9  C9 低选择性 stat = 1：走 IX_STAT 扫 33335、命中 33334（只缩到三分之一）",
                    p9.node.startsWith("IX_STAT") && p9.scan == 33335 && reads[8][1] == 33334,
                    "node=" + p9.node + " scan=" + p9.scan + " matched=" + reads[8][1]);

            String sql10 = "SELECT uid FROM t WHERE uid = 42";
            Plan p10 = Db.explain(c, sql10);
            reads[9] = new int[]{(int) p10.scan, Db.rows(c, sql10)};
            check("S2-10 C10 覆盖 SELECT uid WHERE uid = 42：走 IX_UID 扫 101、命中 100（与 C3 的 SELECT * 读数完全一样 —— H2 不数回表）",
                    p10.node.startsWith("IX_UID") && p10.scan == 101 && reads[9][1] == 100,
                    "node=" + p10.node + " scan=" + p10.scan + " matched=" + reads[9][1]);

            boolean eqRule = reads[1][0] == reads[1][1] + 1      // C2 2 = 1 + 1
                    && reads[2][0] == reads[2][1] + 1              // C3 101 = 100 + 1
                    && reads[3][0] == reads[3][1] + 1              // C4 601 = 600 + 1
                    && reads[9][0] == reads[9][1] + 1;             // C10 101 = 100 + 1
            boolean fullRule = reads[0][0] == ROWS + 1 && reads[5][0] == ROWS + 1;   // 全表 100001 = 10 万 + 1
            check("S2-11 对账：四条等值/范围都是「扫描 = 命中 + 1」（2/1、101/100、601/600、101/100）；两条全表都是 100001 = 10 万 + 1",
                    eqRule && fullRule,
                    "C2=" + reads[1][0] + "/" + reads[1][1] + " C3=" + reads[2][0] + "/" + reads[2][1]
                            + " C4=" + reads[3][0] + "/" + reads[3][1] + " C10=" + reads[9][0] + "/" + reads[9][1]
                            + " C1=" + reads[0][0] + " C6=" + reads[5][0]);
        }
    }

    // ================================================================== S3 四条慢形状（Day 2）

    static void s3SlowShapes() throws Exception {
        head("S3 四条慢形状 · 每条一个独立内存库，从「只有主键」起步：无索引 before → 建索引 after → 对症");

        // ---------------- S1 大范围 ----------------
        try (Connection c = Db.open("w10board_s3_1")) {
            Db.seed(c, ROWS);
            String wide = "SELECT * FROM t WHERE uid > 10";

            Plan before = Db.explain(c, wide);
            int mBefore = Db.rows(c, wide);
            check("S3-1  大范围 before（无二级索引）：tableScan 扫 100001、命中 98900（占 98.9%）",
                    before.isTableScan() && before.scan == 100001 && mBefore == 98900,
                    "node=" + before.node + " scan=" + before.scan + " matched=" + mBefore);

            Db.index(c, "CREATE INDEX ix_uid ON t(uid)");
            Plan after = Db.explain(c, wide);
            int mAfter = Db.rows(c, wide);
            check("S3-2  大范围 after（+ix_uid）：走 IX_UID 扫 99001、命中 98900 —— 只省 1000 行，几乎等于全表",
                    after.node.startsWith("IX_UID") && after.scan == 99001 && mAfter == 98900,
                    "node=" + after.node + " scan=" + after.scan + " matched=" + mAfter);

            String narrow = "SELECT * FROM t WHERE uid >= 991";
            Plan fix = Db.explain(c, narrow);
            int mFix = Db.rows(c, narrow);
            check("S3-3  大范围 对症（缩窄到 uid >= 991）：走 IX_UID 扫 901、命中 900",
                    fix.node.startsWith("IX_UID") && fix.scan == 901 && mFix == 900,
                    "node=" + fix.node + " scan=" + fix.scan + " matched=" + mFix);
        }

        // ---------------- S2 低选择性 ----------------
        try (Connection c = Db.open("w10board_s3_2")) {
            Db.seed(c, ROWS);
            String one = "SELECT * FROM t WHERE stat = 1";
            String combo = "SELECT * FROM t WHERE stat = 1 AND uid = 42";

            Plan before = Db.explain(c, one);
            int mBefore = Db.rows(c, one);
            check("S3-4  低选择性 before（无二级索引）：tableScan 扫 100001、命中 33334",
                    before.isTableScan() && before.scan == 100001 && mBefore == 33334,
                    "node=" + before.node + " scan=" + before.scan + " matched=" + mBefore);

            Db.index(c, "CREATE INDEX ix_stat ON t(stat)");
            Plan after = Db.explain(c, one);
            int mAfter = Db.rows(c, one);
            check("S3-5  低选择性 after（+ix_stat）：走 IX_STAT 扫 33335、命中 33334 —— 只缩到 1/3，救不了",
                    after.node.startsWith("IX_STAT") && after.scan == 33335 && mAfter == 33334,
                    "node=" + after.node + " scan=" + after.scan + " matched=" + mAfter);

            Db.index(c, "CREATE INDEX ix_uid ON t(uid)");
            Plan both = Db.explain(c, combo);
            int mBoth = Db.rows(c, combo);
            check("S3-6  低选择性 对症（配高选择性条件，两个索引都在）：引擎选 IX_UID 扫 101、命中 33",
                    both.node.startsWith("IX_UID") && both.scan == 101 && mBoth == 33,
                    "node=" + both.node + " scan=" + both.scan + " matched=" + mBoth);
        }

        // ---------------- S3 函数包列 ----------------
        try (Connection c = Db.open("w10board_s3_3")) {
            Db.seed(c, ROWS);
            String wrapped = "SELECT * FROM t WHERE UPPER(code) = '42'";

            Plan before = Db.explain(c, wrapped);
            int mBefore = Db.rows(c, wrapped);
            check("S3-7  函数包列 before（无二级索引）：tableScan 扫 100001、命中 1",
                    before.isTableScan() && before.scan == 100001 && mBefore == 1,
                    "node=" + before.node + " scan=" + before.scan + " matched=" + mBefore);

            Db.index(c, "CREATE INDEX ix_code ON t(code)");
            Plan after = Db.explain(c, wrapped);
            int mAfter = Db.rows(c, wrapped);
            check("S3-8  函数包列 after（+ix_code）：仍是 tableScan 100001 / 1 —— 索引在，但值对不上，等于没建",
                    after.isTableScan() && after.scan == 100001 && mAfter == 1,
                    "node=" + after.node + " scan=" + after.scan + " matched=" + mAfter);

            String rewrite = "SELECT * FROM t WHERE code = '42'";
            Plan rw = Db.explain(c, rewrite);
            int mRw = Db.rows(c, rewrite);
            check("S3-9  函数包列 对症一（改写 SQL，去掉函数）：code = '42' 走 IX_CODE 扫 2、命中 1（与 W09 的 2 / 1 对上）",
                    rw.node.startsWith("IX_CODE") && rw.scan == 2 && mRw == 1,
                    "node=" + rw.node + " scan=" + rw.scan + " matched=" + mRw);

            String exprErr = null;
            try {
                Db.index(c, "CREATE INDEX ix_upper ON t(UPPER(code))");
            } catch (SQLException e) {
                exprErr = e.getMessage() == null ? e.toString() : e.getMessage().split("\\R")[0];
            }
            check("S3-10 口径：H2 2.2.224 没有函数索引 —— CREATE INDEX ... ON t(UPPER(code)) 直接抛 SQLException（MySQL 8.0.13+ 的 ((UPPER(code))) 仍 [待验]，不进断言）",
                    exprErr != null,
                    exprErr == null ? "居然建成功了" : "报错 -> " + exprErr);

            Db.index(c, "ALTER TABLE t ADD COLUMN code_u VARCHAR(20) GENERATED ALWAYS AS (UPPER(code))");
            Db.index(c, "CREATE INDEX ix_code_u ON t(code_u)");

            Plan genStill = Db.explain(c, wrapped);
            int mStill = Db.rows(c, wrapped);
            check("S3-11 生成列 + ix_code_u，原 SQL 不改：仍 tableScan 100001 / 1 —— H2 不会把 UPPER(code) 自动对到生成列上",
                    genStill.isTableScan() && genStill.scan == 100001 && mStill == 1,
                    "node=" + genStill.node + " scan=" + genStill.scan + " matched=" + mStill);

            String genSql = "SELECT * FROM t WHERE code_u = '42'";
            Plan genHit = Db.explain(c, genSql);
            int mHit = Db.rows(c, genSql);
            check("S3-12 生成列 对症（改查 code_u = '42'）：走 IX_CODE_U 扫 2、命中 1",
                    genHit.node.startsWith("IX_CODE_U") && genHit.scan == 2 && mHit == 1,
                    "node=" + genHit.node + " scan=" + genHit.scan + " matched=" + mHit);
        }

        // ---------------- S4 深分页 ----------------
        try (Connection c = Db.open("w10board_s3_4")) {
            Db.seed(c, ROWS);
            String deep = "SELECT * FROM t ORDER BY uid LIMIT 10 OFFSET 90000";

            Plan before = Db.explain(c, deep);
            int mBefore = Db.rows(c, deep);
            check("S3-13 深分页 before（无二级索引）：tableScan 扫 100001、命中 10",
                    before.isTableScan() && before.scan == 100001 && mBefore == 10,
                    "node=" + before.node + " scan=" + before.scan + " matched=" + mBefore);

            Db.index(c, "CREATE INDEX ix_uid ON t(uid)");
            Plan after = Db.explain(c, deep);
            int mAfter = Db.rows(c, deep);
            check("S3-14 深分页 after（+ix_uid）：走 IX_UID、index sorted 免排序了，但仍扫 90010 = OFFSET 90000 + LIMIT 10、命中 10",
                    after.node.startsWith("IX_UID") && after.indexSorted && after.scan == 90010 && mAfter == 10,
                    "node=" + after.node + " scan=" + after.scan + " matched=" + mAfter + " extra=" + after.extra());

            String keyset = "SELECT * FROM t WHERE uid >= 900 ORDER BY uid LIMIT 10";
            Plan ks = Db.explain(c, keyset);
            int mKs = Db.rows(c, keyset);
            check("S3-15 深分页 对症（游标 WHERE uid >= 900 ORDER BY uid LIMIT 10）：走 IX_UID + index sorted 扫 10、命中 10",
                    ks.node.startsWith("IX_UID") && ks.indexSorted && ks.scan == 10 && mKs == 10,
                    "node=" + ks.node + " scan=" + ks.scan + " matched=" + mKs + " extra=" + ks.extra());
        }
    }

    // ================================================================== S4 边界现象（Day 2）

    static void s4Boundary() throws Exception {
        head("S4 边界现象 · 严格大于多扫边界一整组；OFFSET 系列 = OFFSET + LIMIT（没有 +1）");
        try (Connection c = Db.open("w10board_s4")) {
            Db.seed(c, ROWS);
            Db.index(c, "CREATE INDEX ix_uid ON t(uid)");

            int perGroup = ROWS / 1000;   // uid = i % 1000 -> 每个值 100 行

            Plan gt10 = Db.explain(c, "SELECT * FROM t WHERE uid > 10");
            Plan ge11 = Db.explain(c, "SELECT * FROM t WHERE uid >= 11");
            int m10 = Db.rows(c, "SELECT * FROM t WHERE uid > 10");
            check("S4-1  uid > 10 扫 99001 vs uid >= 11 扫 98901：差 " + perGroup + " = uid=10 那一整组；两者命中都是 98900",
                    gt10.scan == 99001 && ge11.scan == 98901 && gt10.scan - ge11.scan == perGroup
                            && m10 == 98900 && Db.rows(c, "SELECT * FROM t WHERE uid >= 11") == 98900,
                    "gt=" + gt10.scan + " ge=" + ge11.scan + " diff=" + (gt10.scan - ge11.scan) + " matched=" + m10);

            Plan gt990 = Db.explain(c, "SELECT * FROM t WHERE uid > 990");
            Plan ge991 = Db.explain(c, "SELECT * FROM t WHERE uid >= 991");
            check("S4-2  缩窄那组再来一次：uid > 990 扫 1001 vs uid >= 991 扫 901，差 100；命中都是 900",
                    gt990.scan == 1001 && ge991.scan == 901 && gt990.scan - ge991.scan == perGroup
                            && Db.rows(c, "SELECT * FROM t WHERE uid > 990") == 900
                            && Db.rows(c, "SELECT * FROM t WHERE uid >= 991") == 900,
                    "gt=" + gt990.scan + " ge=" + ge991.scan + " diff=" + (gt990.scan - ge991.scan));

            String ksGt = "SELECT * FROM t WHERE uid > 900 ORDER BY uid LIMIT 10";
            String ksGe = "SELECT * FROM t WHERE uid >= 900 ORDER BY uid LIMIT 10";
            Plan pGt = Db.explain(c, ksGt);
            Plan pGe = Db.explain(c, ksGe);
            check("S4-3  带 LIMIT 的边界：游标 uid > 900 扫 110 vs uid >= 900 扫 10，差 100；命中都是 10",
                    pGt.scan == 110 && pGe.scan == 10 && pGt.scan - pGe.scan == perGroup
                            && pGt.indexSorted && pGe.indexSorted
                            && Db.rows(c, ksGt) == 10 && Db.rows(c, ksGe) == 10,
                    "gt=" + pGt.scan + " ge=" + pGe.scan + " diff=" + (pGt.scan - pGe.scan));

            int[] offsets = {0, 10_000, 50_000, 90_000};
            long[] want = {10, 10_010, 50_010, 90_010};
            List<String> got = new ArrayList<>();
            boolean offsetOk = true;
            for (int i = 0; i < offsets.length; i++) {
                String sql = "SELECT * FROM t ORDER BY uid LIMIT 10 OFFSET " + offsets[i];
                Plan p = Db.explain(c, sql);
                got.add(offsets[i] + "->" + p.scan);
                boolean ok = p.node.startsWith("IX_UID") && p.indexSorted && p.scan == want[i]
                        && p.scan == offsets[i] + 10L && Db.rows(c, sql) == 10;
                if (!ok) offsetOk = false;
            }
            check("S4-4  OFFSET 0 / 10000 / 50000 / 90000 + LIMIT 10 → 扫描 10 / 10010 / 50010 / 90010：每档 = OFFSET + LIMIT，没有 +1；全程 IX_UID + index sorted",
                    offsetOk, String.join(" ", got));

            Plan lim1 = Db.explain(c, "SELECT * FROM t ORDER BY uid LIMIT 1 OFFSET 0");
            Plan lim20 = Db.explain(c, "SELECT * FROM t ORDER BY uid LIMIT 20 OFFSET 90000");
            check("S4-5  规律换 LIMIT 也成立：LIMIT 1 OFFSET 0 扫 1；LIMIT 20 OFFSET 90000 扫 90020（都是 OFFSET + LIMIT，凑够就停）",
                    lim1.scan == 1 && lim20.scan == 90020 && lim1.indexSorted && lim20.indexSorted
                            && Db.rows(c, "SELECT * FROM t ORDER BY uid LIMIT 20 OFFSET 90000") == 20,
                    "limit1=" + lim1.scan + " limit20=" + lim20.scan);
        }
    }

    // ================================================================== 工具

    static void head(String s) {
        System.out.println("=== " + s + " ===");
    }

    static void check(String name, boolean ok, String detail) {
        RESULTS.add((ok ? "[PASS] " : "[FAIL] ") + name
                + (detail == null || detail.isEmpty() ? "" : "   (" + detail + ")"));
        if (!ok) {
            failed++;
        }
        System.out.println("    " + (ok ? "✓ " : "✗ ") + name
                + (detail == null || detail.isEmpty() ? "" : "   " + detail));
    }

    static void board() {
        System.out.println();
        System.out.println("──────── 封板清单 ────────");
        for (String line : RESULTS) {
            System.out.println("  " + line.replace("[PASS] ", "通过  ").replace("[FAIL] ", "不成立  "));
        }
        System.out.println();
        System.out.println("  " + (RESULTS.size() - failed) + " / " + RESULTS.size() + " 条通过");
        System.out.println();
        System.out.println("  四段读下来其实只有三句话：");
        System.out.println("  1) EXPLAIN 的 12 列里，H2 只有三样读数能对上（路径 / 扫描数 / 是否免排序），");
        System.out.println("     rows 是估算、possible_keys 是候选、key_len 是字节数 —— 这七列只能等 MySQL。");
        System.out.println("  2) 加索引只对「等值 / 窄范围 / 排序 + LIMIT」管用；大范围只省 1000 行、低选择性只缩到 1/3、");
        System.out.println("     函数包列直接失效、深分页免了排序却仍要数到 OFFSET + LIMIT。");
        System.out.println("  3) 两个边界：严格大于总比 >= 多扫边界值一整组（差 100）；OFFSET 的扫描数是 OFFSET + LIMIT，没有 +1。");
        System.out.println("  最后一条口径别忘：以上全部是 H2 2.2.224 实测；MySQL 的列与优化器行为仍是 [待验]，等账号再对。");
    }
}
