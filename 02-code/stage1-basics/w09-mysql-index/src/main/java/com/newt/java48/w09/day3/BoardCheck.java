package com.newt.java48.w09.day3;

import com.newt.java48.w09.support.Db;
import com.newt.java48.w09.support.MvTree;
import com.newt.java48.w09.support.Plan;

import org.h2.mvstore.MVMap;
import org.h2.result.SearchRow;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * W09 Day 3 · 封板自检：把 Day 1 / Day 2 的结论写成 34 条断言。
 *
 * <p>做法和 W05~W08 一样：先写期望值，再让程序指出哪条不成立。
 * 任一条不成立就 {@code exit=1}；换 H2 小版本时，回归是自动的。
 *
 * <p>六段对应七格知识点：
 *
 * <ol>
 *   <li><b>S1 扫描数（6 条）</b> —— 索引省的是「摸过多少行」：等值 / 范围 / 排序 / 低选择性 / 优化器选谁；</li>
 *   <li><b>S2 最左前缀（6 条）</b> —— (a,b,cc) 上七种 WHERE，扫描 2 / 101 / 1001 三档；</li>
 *   <li><b>S3 四种失效（5 条）</b> —— 函数 / 运算 / 隐式转换 / 左通配，外加一个「只走了一部分」；</li>
 *   <li><b>S4 树高与每页条数（6 条）</b> —— H2 实测 2 / 3 / 4 / 4 层，每页 24~40 条；对比 InnoDB [推算] 1170；</li>
 *   <li><b>S5 叶子存什么（7 条）</b> —— 主表 key=主键、value=整行；二级索引 key=索引列+rowid、value=NULL；</li>
 *   <li><b>S6 回表与覆盖（4 条）</b> —— 回表 = dataMap.get(rowid)；覆盖的判据；H2 量不出收益，400 是推算。</li>
 * </ol>
 *
 * <p><b>断言里不写会抖的值</b>：{@code map=table.4} / {@code index.7} 这类编号随建库次序变，
 * 一律不写；时刻记住 {@code lib/} 只有 H2 一个 jar，这些结论只在 H2 2.2.224 上成立。
 */
public class BoardCheck {

    private static final int ROWS = 100_000;
    private static final List<String> RESULTS = new ArrayList<>();
    private static int failed;

    public static void main(String[] args) throws Exception {
        System.out.println("W09 封板自检 · H2 2.2.224（lib/ 只有这一个 jar）/ JDK " + System.getProperty("java.version"));
        System.out.println("34 条断言：扫描数 6 / 最左前缀 6 / 四种失效 5 / 树高与每页条数 6 / 叶子存什么 7 / 回表与覆盖 4");
        System.out.println("口径：S1~S5 是 H2 2.2.224 上的实测；S6 的结构实测，回表次数是推算，两者不同表");
        System.out.println();

        s1ScanCost();
        s2LeftPrefix();
        s3Failures();
        s4TreeShape();
        s5LeafContent();
        s6BackToTable();
        board();

        if (failed > 0) {
            System.out.println();
            System.out.println("封板失败：" + failed + " 条断言不成立 —— 先别把状态改成 🟩。");
            System.exit(1);
        }
    }

    // ================================================================== S1 扫描数（Day 1）

    static void s1ScanCost() throws Exception {
        head("S1 索引到底省了什么 · 看扫了多少行，不看毫秒");
        try (Connection c = Db.open("w09board_s1")) {
            Db.seed(c, ROWS);

            String eq = "SELECT * FROM t WHERE uid = 42";
            Plan before = Db.explain(c, eq);
            int matched = Db.rows(c, eq);
            Db.index(c, "CREATE INDEX ix_uid ON t(uid)");
            Plan after = Db.explain(c, eq);

            check("S1-1 无索引等值：T.tableScan 扫 100001，命中 100",
                    before.isTableScan() && before.scan == 100001 && matched == 100,
                    "node=" + before.node + " scan=" + before.scan + " matched=" + matched);
            check("S1-2 有 ix_uid：走 IX_UID 扫 101，命中 100，扫描 = 命中 + 1",
                    after.node.startsWith("IX_UID") && after.scan == 101 && Db.rows(c, eq) == 100
                            && after.scan == matched + 1,
                    "node=" + after.node + " scan=" + after.scan + " matched=" + matched);

            String range = "SELECT * FROM t WHERE uid BETWEEN 40 AND 45";
            Plan rp = Db.explain(c, range);
            check("S1-3 范围查询：BETWEEN 40 AND 45 扫 601、命中 600（6 个值 × 100 行 + 1）",
                    rp.node.startsWith("IX_UID") && rp.scan == 601 && Db.rows(c, range) == 600,
                    "node=" + rp.node + " scan=" + rp.scan + " matched=" + Db.rows(c, range));

            Plan sortIdx = Db.explain(c, "SELECT * FROM t ORDER BY uid LIMIT 10");
            Plan sortAll = Db.explain(c, "SELECT * FROM t ORDER BY stat LIMIT 10");
            check("S1-4 排序：ORDER BY uid 扫 10 且 index sorted；ORDER BY stat 全表 100001 且无",
                    sortIdx.node.startsWith("IX_UID") && sortIdx.scan == 10 && sortIdx.indexSorted
                            && sortAll.isTableScan() && sortAll.scan == 100001 && !sortAll.indexSorted,
                    "uid=" + sortIdx.scan + "/" + sortIdx.extra() + " stat=" + sortAll.scan + "/" + sortAll.extra());

            Db.index(c, "CREATE INDEX ix_stat ON t(stat)");
            String lowSql = "SELECT * FROM t WHERE stat = 1";
            Plan low = Db.explain(c, lowSql);
            check("S1-5 低选择性 stat=1：仍走 IX_STAT，但扫 33335、命中 33334（只缩到三分之一）",
                    low.node.startsWith("IX_STAT") && low.scan == 33335 && Db.rows(c, lowSql) == 33334,
                    "node=" + low.node + " scan=" + low.scan + " matched=" + Db.rows(c, lowSql));

            String bothSql = "SELECT * FROM t WHERE stat = 1 AND uid = 5";
            Plan pick = Db.explain(c, bothSql);
            check("S1-6 两个索引都在：优化器选 IX_UID（扫 101），不选低选择性的 IX_STAT",
                    pick.node.startsWith("IX_UID") && pick.scan == 101,
                    "node=" + pick.node + " scan=" + pick.scan);
        }
    }

    // ================================================================== S2 最左前缀（Day 1）

    static void s2LeftPrefix() throws Exception {
        head("S2 最左前缀 · 能定位的是「从最左列起、连续相等的那一段」");
        try (Connection c = Db.open("w09board_s2")) {
            Db.seed(c, ROWS);
            Db.index(c, "CREATE INDEX ix_abc ON t(a,b,cc)");

            String all = "SELECT * FROM t WHERE a = 1 AND b = 1 AND cc = 1";
            String ab = "SELECT * FROM t WHERE a = 1 AND b = 1";
            String aOnly = "SELECT * FROM t WHERE a = 1";
            String skipB = "SELECT * FROM t WHERE a = 1 AND cc = 1";
            String bOnly = "SELECT * FROM t WHERE b = 1";
            String ccOnly = "SELECT * FROM t WHERE cc = 1";
            String rev = "SELECT * FROM t WHERE b = 1 AND a = 1";

            Plan pAll = Db.explain(c, all);
            Plan pAb = Db.explain(c, ab);
            Plan pA = Db.explain(c, aOnly);
            Plan pSkip = Db.explain(c, skipB);
            Plan pB = Db.explain(c, bOnly);
            Plan pCc = Db.explain(c, ccOnly);
            Plan pRev = Db.explain(c, rev);

            check("S2-1 a+b+cc 三列全用：走 IX_ABC 扫 2、命中 1",
                    pAll.node.startsWith("IX_ABC") && pAll.scan == 2 && Db.rows(c, all) == 1,
                    "scan=" + pAll.scan + " matched=" + Db.rows(c, all));

            check("S2-2 a+b：走 IX_ABC 扫 101、命中 100",
                    pAb.node.startsWith("IX_ABC") && pAb.scan == 101 && Db.rows(c, ab) == 100,
                    "scan=" + pAb.scan + " matched=" + Db.rows(c, ab));

            check("S2-3 只用 a：走 IX_ABC 扫 1001、命中 1000",
                    pA.node.startsWith("IX_ABC") && pA.scan == 1001 && Db.rows(c, aOnly) == 1000,
                    "scan=" + pA.scan + " matched=" + Db.rows(c, aOnly));

            check("S2-4 跳过 b 写 a+cc：扫 1001（和只用 a 一样），但命中 10 —— 过滤了、没减少扫描",
                    pSkip.node.startsWith("IX_ABC") && pSkip.scan == pA.scan && pSkip.scan == 1001
                            && Db.rows(c, skipB) == 10,
                    "scan=" + pSkip.scan + " matched=" + Db.rows(c, skipB));

            check("S2-5 起点缺失：只用 b 或只用 cc 都是 tableScan 扫 100001",
                    pB.isTableScan() && pB.scan == 100001 && pCc.isTableScan() && pCc.scan == 100001,
                    "b=" + pB.node + "/" + pB.scan + " cc=" + pCc.node + "/" + pCc.scan);

            check("S2-6 倒着写 b=? AND a=?：同样走 IX_ABC 扫 101、命中 100 —— WHERE 书写顺序无关",
                    pRev.node.startsWith("IX_ABC") && pRev.scan == 101 && Db.rows(c, rev) == 100,
                    "node=" + pRev.node + " scan=" + pRev.scan + " matched=" + Db.rows(c, rev));
        }
    }

    // ================================================================== S3 四种失效（Day 1）

    static void s3Failures() throws Exception {
        head("S3 四种失效 · 索引按「列的原始值」排序，列一被加工顺序就对不上");
        try (Connection c = Db.open("w09board_s3")) {
            Db.seed(c, ROWS);
            Db.index(c, "CREATE INDEX ix_uid ON t(uid)");
            Db.index(c, "CREATE INDEX ix_code ON t(code)");

            Plan fn = Db.explain(c, "SELECT * FROM t WHERE UPPER(code) = '42'");
            Plan fnGood = Db.explain(c, "SELECT * FROM t WHERE code = '42'");
            check("S3-1 函数包列：UPPER(code)='42' 全表 100001；改回 code='42' 走 IX_CODE 扫 2",
                    fn.isTableScan() && fn.scan == 100001 && fnGood.node.startsWith("IX_CODE") && fnGood.scan == 2,
                    "bad=" + fn.node + "/" + fn.scan + " good=" + fnGood.node + "/" + fnGood.scan);

            Plan ar = Db.explain(c, "SELECT * FROM t WHERE uid + 1 = 43");
            Plan arGood = Db.explain(c, "SELECT * FROM t WHERE uid = 42");
            check("S3-2 列参与运算：uid+1=43 全表 100001；改回 uid=42 走 IX_UID 扫 101",
                    ar.isTableScan() && ar.scan == 100001 && arGood.node.startsWith("IX_UID") && arGood.scan == 101,
                    "bad=" + ar.node + "/" + ar.scan + " good=" + arGood.node + "/" + arGood.scan);

            String implicitBad = "SELECT * FROM t WHERE code = 42";
            String implicitGood = "SELECT * FROM t WHERE code = '42'";
            Plan im = Db.explain(c, implicitBad);
            Plan imGood = Db.explain(c, implicitGood);
            check("S3-3 隐式转换：code=42（数字）全表 100001 但结果照样命中 1 行；code='42' 走 IX_CODE 扫 2",
                    im.isTableScan() && im.scan == 100001 && Db.rows(c, implicitBad) == 1
                            && imGood.node.startsWith("IX_CODE") && imGood.scan == 2,
                    "bad=" + im.node + "/" + im.scan + " matched=" + Db.rows(c, implicitBad)
                            + " good=" + imGood.node + "/" + imGood.scan);

            String likePrefix = "SELECT * FROM t WHERE code LIKE '42%'";
            String likeAny = "SELECT * FROM t WHERE code LIKE '%42'";
            Plan lp = Db.explain(c, likePrefix);
            Plan lw = Db.explain(c, likeAny);
            check("S3-4 左通配：'%42' 全表 100001 命中 1000；'42%' 走 IX_CODE 扫 1113 命中 1111（基本 1:1）",
                    lw.isTableScan() && lw.scan == 100001 && Db.rows(c, likeAny) == 1000
                            && lp.node.startsWith("IX_CODE") && lp.scan == 1113 && Db.rows(c, likePrefix) == 1111,
                    "bad=" + lw.node + "/" + lw.scan + "/" + Db.rows(c, likeAny)
                            + " good=" + lp.node + "/" + lp.scan + "/" + Db.rows(c, likePrefix));

            String mix = "SELECT * FROM t WHERE uid BETWEEN 1 AND 5 AND UPPER(code) = '3'";
            Plan mp = Db.explain(c, mix);
            check("S3-5 混合条件：走 IX_UID 扫 501 命中 1，UPPER(code) 只在扫出来的行上过滤 —— 不是没走，是只走了一部分",
                    mp.node.startsWith("IX_UID") && mp.scan == 501 && Db.rows(c, mix) == 1,
                    "node=" + mp.node + " scan=" + mp.scan + " matched=" + Db.rows(c, mix));
        }
    }

    // ================================================================== S4 树高与每页条数（Day 2）

    static void s4TreeShape() throws Exception {
        head("S4 树高与每页条数 · H2 实测：从 MVMap.getRootPage() 逐页数");
        int[] sizes = {1_000, 10_000, 100_000, 300_000};
        MvTree.Shape[] sh = new MvTree.Shape[sizes.length];
        for (int i = 0; i < sizes.length; i++) {
            try (Connection c = Db.open("w09board_s4_" + sizes[i])) {
                Db.seed(c, sizes[i]);
                sh[i] = MvTree.shape(MvTree.dataMap(c, "T"));
            }
        }

        check("S4-1 1 千行：树高 2，每页 24..40 条，leafEntries = 1000 = size",
                sh[0].height == 2 && sh[0].minLeaf == 24 && sh[0].maxLeaf == 40
                        && sh[0].leafEntries == 1000 && sh[0].size == 1000,
                fmt(sh[0]));

        check("S4-2 1 万行：树高 3，每页 24..40 条，leafEntries = 10000 = size",
                sh[1].height == 3 && sh[1].minLeaf == 24 && sh[1].maxLeaf == 40
                        && sh[1].leafEntries == 10_000 && sh[1].size == 10_000,
                fmt(sh[1]));

        check("S4-3 10 万行：树高 4，每页 24..40 条，leafEntries = 100000 = size",
                sh[2].height == 4 && sh[2].minLeaf == 24 && sh[2].maxLeaf == 40
                        && sh[2].leafEntries == 100_000 && sh[2].size == 100_000,
                fmt(sh[2]));

        check("S4-4 30 万行：树高仍是 4（行数 ×10 不再 +1），只是叶子更多",
                sh[3].height == 4 && sh[3].leaves > sh[2].leaves && sh[3].leafEntries == 300_000
                        && sh[3].size == 300_000,
                fmt(sh[3]));

        double h2Fanout = sh[2].fanout();
        check("S4-5 扇出：H2 10 万行实测 20~30（实际 25 上下），不是 1170",
                h2Fanout > 20 && h2Fanout < 30,
                String.format("fanout=%.1f", h2Fanout));

        // [推算]：InnoDB 常识假设下的纸笔公式，不是 H2 实测
        int page = 16 * 1024;
        int keyBytes = 8;
        int ptrBytes = 6;
        int rowOverhead = 25;
        int innodbFanout = page / (keyBytes + ptrBytes);
        int perLeaf100 = page / (100 + rowOverhead);
        int perLeaf1k = page / (1024 + rowOverhead);
        long cap3 = (long) innodbFanout * innodbFanout * perLeaf100;
        check("S4-6 [推算] InnoDB 假设：扇出 1170、100B 行 131 行/叶 → 三层 1.79 亿；与 H2 实测 25 差两个数量级，不能同表比",
                innodbFanout == 1170 && perLeaf100 == 131 && perLeaf1k == 15 && cap3 == 179_325_900
                        && innodbFanout / h2Fanout > 20,
                "fanout=" + innodbFanout + " perLeaf=131/15 3层=" + cap3 + " H2fanout=" + String.format("%.1f", h2Fanout));
    }

    static String fmt(MvTree.Shape s) {
        return "rows=" + s.size + " height=" + s.height + " nodes=" + s.nodes + " leaves=" + s.leaves
                + " entries/leaf=" + s.minLeaf + ".." + s.maxLeaf + " leafEntries=" + s.leafEntries
                + String.format(" fanout=%.1f", s.fanout());
    }

    // ================================================================== S5 叶子存什么（Day 2）

    static void s5LeafContent() throws Exception {
        head("S5 叶子里存了什么 · 实测：主表按主键聚簇，二级索引只有「索引列 + rowid」");
        try (Connection c = Db.open("w09board_s5")) {
            Db.seed(c, ROWS);
            Db.index(c, "CREATE INDEX ix_uid ON t(uid)");
            Db.index(c, "CREATE INDEX ix_abc ON t(a,b,cc)");

            String[] cols = MvTree.columnNames(c, "t");
            MVMap<?, ?> data = MvTree.dataMap(c, "t");
            MvTree.Shape ds = MvTree.shape(data);

            check("S5-1 主表叶子 key 是主键值（Long=1）、value 是整行 7 列，mainIndexColumn=0",
                    Long.valueOf(1L).equals(ds.firstKey)
                            && ds.firstValue instanceof SearchRow r && r.getColumnCount() == 7
                            && "整行[1, 1, 1, '1', 1, 0, 0]".equals(MvTree.valueText(ds.firstValue))
                            && MvTree.table(c, "t").getMainIndexColumn() == 0,
                    "key=" + MvTree.keyText(ds.firstKey, cols) + " value=" + MvTree.valueText(ds.firstValue)
                            + " mainIndexColumn=" + MvTree.table(c, "t").getMainIndexColumn());

            check("S5-2 整行只在叶子里：leafEntries = 100000 = size（非叶页只放路标）",
                    ds.leafEntries == ROWS && ds.size == ROWS && ds.leaves > 0 && ds.nodes > 0,
                    fmt(ds));

            MvTree.Tree delegate = null;
            MvTree.Tree ixUid = null;
            MvTree.Tree ixAbc = null;
            int dataTrees = 0;
            for (MvTree.Tree t : MvTree.trees(c, "t")) {
                if ("delegate".equals(t.kind)) {
                    delegate = t;
                } else if ("data".equals(t.kind)) {
                    dataTrees++;
                }
                if ("IX_UID".equals(t.name)) ixUid = t;
                if ("IX_ABC".equals(t.name)) ixAbc = t;
            }
            check("S5-3 整型主键只是主表的别名（MVDelegateIndex）：map=null，不另占一棵 B 树",
                    delegate != null && delegate.map == null && dataTrees == 1,
                    "delegate=" + (delegate == null ? "无" : delegate.name + " map=null") + " dataTrees=" + dataTrees);

            // 主表的 key 不是碰巧等于 1：另建一张主键写死不连续的表
            try (Statement s = c.createStatement()) {
                s.execute("CREATE TABLE t_int(id INT PRIMARY KEY, v INT)");
                try (PreparedStatement ps = c.prepareStatement("INSERT INTO t_int VALUES(?,?)")) {
                    for (int i = 0; i < 50; i++) {
                        ps.setInt(1, 1_000_000 + i * 7);
                        ps.setInt(2, i);
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }
                s.execute("ANALYZE");
            }
            List<Object> intKeys = MvTree.headKeys(MvTree.dataMap(c, "t_int"), 3);
            check("S5-4 主表 key 跟着主键走：t_int 前三条 key = 1000000 / 1000007 / 1000014（不是自增 rowid）",
                    intKeys.size() == 3 && Long.valueOf(1_000_000L).equals(intKeys.get(0))
                            && Long.valueOf(1_000_007L).equals(intKeys.get(1))
                            && Long.valueOf(1_000_014L).equals(intKeys.get(2)),
                    "keys=" + intKeys);

            // 换成 VARCHAR 主键：主表 key 退回自增 rowid，主键另占一棵 B 树
            try (Statement s = c.createStatement()) {
                s.execute("CREATE TABLE t_str(code VARCHAR(10) PRIMARY KEY, v INT)");
                try (PreparedStatement ps = c.prepareStatement("INSERT INTO t_str VALUES(?,?)")) {
                    for (int i = 0; i < 50; i++) {
                        ps.setString(1, "k" + i);
                        ps.setInt(2, i);
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }
                s.execute("ANALYZE");
            }
            MvTree.Shape strData = MvTree.shape(MvTree.dataMap(c, "t_str"));
            String[] strCols = MvTree.columnNames(c, "t_str");
            MvTree.Tree pkTree = null;
            for (MvTree.Tree t : MvTree.trees(c, "t_str")) {
                if ("index".equals(t.kind)) pkTree = t;
            }
            MvTree.Shape pkShape = pkTree == null ? null : MvTree.shape(pkTree.map);
            check("S5-5 VARCHAR 主键：主表 key 退回自增 rowid=1、value=整行['k0', 0]；主键另占一棵树（code + rowid）",
                    Long.valueOf(1L).equals(strData.firstKey)
                            && "整行['k0', 0]".equals(MvTree.valueText(strData.firstValue))
                            && pkTree != null && pkShape != null
                            && Arrays.equals(new String[]{"code"}, pkTree.columns)
                            && "rowid=1 {code='k0'}".equals(MvTree.keyText(pkShape.firstKey, strCols))
                            && "NULL".equals(MvTree.valueText(pkShape.firstValue)),
                    "dataKey=" + MvTree.keyText(strData.firstKey, strCols)
                            + " dataValue=" + MvTree.valueText(strData.firstValue)
                            + (pkShape == null ? " pk=无" : " pkKey=" + MvTree.keyText(pkShape.firstKey, strCols)
                            + " pkValue=" + MvTree.valueText(pkShape.firstValue)));

            MvTree.Shape uidShape = MvTree.shape(ixUid.map);
            check("S5-6 二级索引 IX_UID：列只有 uid，叶子 key = rowid=1000 {uid=0}，value = NULL",
                    Arrays.equals(new String[]{"uid"}, ixUid.columns)
                            && "rowid=1000 {uid=0}".equals(MvTree.keyText(uidShape.firstKey, cols))
                            && "NULL".equals(MvTree.valueText(uidShape.firstValue)),
                    "cols=" + Arrays.toString(ixUid.columns)
                            + " key=" + MvTree.keyText(uidShape.firstKey, cols)
                            + " value=" + MvTree.valueText(uidShape.firstValue));

            MvTree.Shape abcShape = MvTree.shape(ixAbc.map);
            check("S5-7 二级索引 IX_ABC：列 a,b,cc，叶子 key = rowid=100000 {a=0, b=0, cc=0}，value = NULL",
                    Arrays.equals(new String[]{"a", "b", "cc"}, ixAbc.columns)
                            && "rowid=100000 {a=0, b=0, cc=0}".equals(MvTree.keyText(abcShape.firstKey, cols))
                            && "NULL".equals(MvTree.valueText(abcShape.firstValue)),
                    "cols=" + Arrays.toString(ixAbc.columns)
                            + " key=" + MvTree.keyText(abcShape.firstKey, cols)
                            + " value=" + MvTree.valueText(abcShape.firstValue));
        }
    }

    // ================================================================== S6 回表与覆盖（Day 2 + Day 3）

    static void s6BackToTable() throws Exception {
        head("S6 回表与覆盖索引 · 结构实测；回表次数是推算，不与实测 scanCount 同表");
        try (Connection c = Db.open("w09board_s6")) {
            Db.seed(c, ROWS);
            Db.index(c, "CREATE INDEX ix_uid ON t(uid)");

            String[] cols = MvTree.columnNames(c, "t");
            MVMap<?, ?> data = MvTree.dataMap(c, "t");
            MvTree.Tree ixUid = null;
            for (MvTree.Tree t : MvTree.trees(c, "t")) {
                if ("IX_UID".equals(t.name)) ixUid = t;
            }
            MvTree.Shape idx = MvTree.shape(ixUid.map);

            // 1) 回表那一步：二级索引叶子只给 rowid，回主表 map 再查一次
            long rowid = MvTree.rowidOf(idx.firstKey);
            Object row = data.get(rowid);
            check("S6-1 回表就是 dataMap.get(rowid)：IX_UID 叶子给 rowid=1000，回主表取回整行[1000, 0, 1, '1000', 0, 0, 1]",
                    rowid == 1000 && "整行[1000, 0, 1, '1000', 0, 0, 1]".equals(MvTree.valueText(row)),
                    "rowid=" + rowid + " row=" + MvTree.valueText(row));

            // 2) 覆盖的判据：SELECT 要的列，能不能从索引叶子里拿全（索引列 + rowid）
            String[] indexCols = ixUid.columns;
            boolean uidCovered = containsAll(indexCols, new String[]{"uid"});
            boolean starCovered = containsAll(indexCols, cols);
            check("S6-2 覆盖判据：IX_UID 叶子只有 uid → 只查 uid 能覆盖；SELECT * 的 7 列不在里面，必须回表",
                    uidCovered && !starCovered && indexCols.length == 1,
                    "indexCols=" + Arrays.toString(indexCols) + " SELECT uid covered=" + uidCovered
                            + " SELECT * covered=" + starCovered);

            // 3) 实测：H2 的 scanCount 不区分有没有回表
            Plan star = Db.explain(c, "SELECT * FROM t WHERE uid = 42");
            Plan cover = Db.explain(c, "SELECT uid FROM t WHERE uid = 42");
            int matched = Db.rows(c, "SELECT id FROM t WHERE uid = 42");
            check("S6-3 实测：H2 的 scanCount 不区分回表 —— SELECT * 与 SELECT uid 都走 IX_UID、都扫 101、都命中 100",
                    star.node.startsWith("IX_UID") && cover.node.startsWith("IX_UID")
                            && star.scan == 101 && cover.scan == 101 && matched == 100,
                    "star=" + star.node + "/" + star.scan + " cover=" + cover.node + "/" + cover.scan
                            + " matched=" + matched);

            // 4) [推算]：命中 100 × 树高 4 = 400 次页访问；覆盖 0 次。只回答量级，不和实测 101 同表
            long lookups = matched;
            long pages = lookups * idx.height;
            List<String[]> rows = new ArrayList<>();
            rows.add(new String[]{"SELECT *", String.valueOf(lookups), String.valueOf(pages),
                    "EST: matched(measured) x height(measured)"});
            rows.add(new String[]{"SELECT uid", "0", "0", "MECHANISM: leaf already has uid"});
            Db.note("覆盖 vs 回表（口径：结构 = 实测；次数 = 推算）");
            Db.table(new String[]{"case", "lookups", "page access", "basis"}, rows);
            check("S6-4 [推算] 回表代价：命中 100 × 树高 4 = 400 次页访问，覆盖 0 次；400 是推算，不能和实测 101 同表",
                    idx.height == 4 && matched == 100 && pages == 400 && pages != star.scan,
                    "height=" + idx.height + " matched=" + matched + " pages=" + pages + " scanCount=" + star.scan);
        }
    }

    static boolean containsAll(String[] haystack, String[] needles) {
        for (String n : needles) {
            boolean found = false;
            for (String h : haystack) {
                if (h.equals(n)) {
                    found = true;
                    break;
                }
            }
            if (!found) return false;
        }
        return true;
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
        System.out.println("  六段读下来其实只有一句话：");
        System.out.println("  索引省的是「扫了多少行」，不是「查得更准」；它按列的原始值排好序，");
        System.out.println("  所以列一被加工就失效；主表的叶子放整行，二级索引的叶子只放「索引列 + rowid」，");
        System.out.println("  要其他列就得回表 —— 覆盖索引省的就是这一步。");
        System.out.println("  最后一条口径别忘：结构是 H2 上数出来的，回表少碰几次页是推算，等 MySQL 账号再验。");
    }
}
