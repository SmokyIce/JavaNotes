package com.newt.java48.w09.day2;

import com.newt.java48.w09.support.Db;
import com.newt.java48.w09.support.MvTree;
import com.newt.java48.w09.support.Plan;

import org.h2.mvstore.MVMap;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * W09 Day 2 · 索引怎么存的（B+Tree / 聚簇索引 / 二级索引 / 回表）。
 *
 * <pre>
 *   A 纸笔推算：三层 B+Tree 能装多少行 —— [推算]，不是实测
 *   B H2 实测：把 MVStore 的根页往下逐页数，树有几层、每页几条
 *   C 叶子里存什么：主表 key=主键、value=整行；二级索引 key=索引列+rowid、value=NULL
 *   D 回表：二级索引只给 rowid，要别的列得拿它回主表再查一次（成本按树高 [推算]）
 * </pre>
 *
 * <p>A 的数字（InnoDB 假设）是算出来的，B/C 的数字是 H2 2.2.224 上数出来的；
 * 两边不同源，不能放在同一张表里比 —— 唯一能对照的是一句定性的话：
 * 「层数取决于一页能装多少条」，而 H2 一页只装 24~40 条，所以 10 万行就 4 层了。
 */
public class IndexShape {

    private static final int ROWS = 100_000;

    public static void main(String[] args) throws Exception {
        System.out.println("库：H2 2.2.224 内存库；主表 t 同 Day 1（" + ROWS + " 行，7 列，id INT PRIMARY KEY）");
        partAEstimate();
        partBHeight();
        try (Connection c = Db.open("w09shape")) {
            Db.seed(c, ROWS);
            partCLeaf(c);
            partDBackToTable(c);
        }
    }

    // ------------------------------------------------------------------
    // A · 纸笔推算（标清楚：不是实测）
    // ------------------------------------------------------------------

    private static void partAEstimate() {
        Db.title("A · 纸笔推算：三层 B+Tree 能装多少行（[推算]，不是实测）");

        int page = 16 * 1024;   // InnoDB 页大小
        int key = 8;            // 主键 BIGINT
        int ptr = 6;            // 子页指针
        int rowOverhead = 25;   // 行头 + 事务 id + 回滚指针，粗算
        int fanout = page / (key + ptr);

        Db.note("假设（InnoDB 的常识数字）：页 16KB；主键 BIGINT 8B；子页指针 6B；每行另有约 25B 行头/事务/回滚指针");
        Db.note("非叶一页装的孩子数 fanout = " + page + " / (" + key + "+" + ptr + ") = " + fanout);
        Db.note("叶子一页装的行数 = " + page + " / (行体 + " + rowOverhead + ")");

        int[] bodies = {100, 1024};
        int[] perLeaf = new int[bodies.length];
        for (int i = 0; i < bodies.length; i++) {
            perLeaf[i] = page / (bodies[i] + rowOverhead);
        }
        Db.note("  row=100B -> " + perLeaf[0] + " 行/叶     row=1KB -> " + perLeaf[1] + " 行/叶");

        List<String[]> rows = new ArrayList<>();
        for (int height = 2; height <= 4; height++) {
            long[] caps = new long[bodies.length];
            for (int i = 0; i < bodies.length; i++) {
                long c = perLeaf[i];
                for (int h = 1; h < height; h++) c *= fanout;
                caps[i] = c;
            }
            rows.add(new String[]{String.valueOf(height), cn(caps[0]), cn(caps[1])});
        }
        Db.table(new String[]{"height", "row=100B rows", "row=1KB rows"}, rows);

        Db.note("读法：2 层 = 根直接指叶子（" + fanout + " * 每叶行数）；每多一层就再乘一个 " + fanout + "。");
        Db.note("所以三层就够装几千万行 —— 1 亿行以内的表按主键查一行最多碰 3 个页（根常驻内存，实际 2 个）。");
        Db.note("这是上限（假设每页填满）；叶子按七成满打个折，结论不变。");
        Db.note("[推算] 这些数字是纸笔公式算的，不能和后面的实测 scanCount 放同一张表比。");
    }

    /** 中文习惯的计数：15.3 万 / 1.79 亿 / 2098 亿。 */
    private static String cn(long n) {
        if (n >= 100_000_000L) {
            double v = n / 100_000_000.0;
            if (v >= 1000) return String.format("%.0f 亿", v);
            if (v >= 10) return String.format("%.1f 亿", v);
            return String.format("%.2f 亿", v);
        }
        if (n >= 10_000L) {
            double v = n / 10_000.0;
            if (v >= 1000) return String.format("%.0f 万", v);
            if (v >= 10) return String.format("%.1f 万", v);
            return String.format("%.2f 万", v);
        }
        return String.valueOf(n);
    }

    // ------------------------------------------------------------------
    // B · H2 实测：树有几层
    // ------------------------------------------------------------------

    private static void partBHeight() throws SQLException {
        Db.title("B · H2 实测：树有几层（从 MVStore 的根页往下逐页数）");
        Db.note("表 t 换着行数建四遍：每遍直接读 MVMap.getRootPage()，把非叶页的孩子递归走完");
        Db.note("height = 层数（根算第 1 层）；entries/leaf = 最稀 / 最密那一页的条数");

        List<String[]> rows = new ArrayList<>();
        int[] sizes = {1_000, 10_000, ROWS, 300_000};
        for (int n : sizes) {
            try (Connection c = Db.open("w09shape_b" + n)) {
                Db.seed(c, n);
                MvTree.Shape sh = MvTree.shape(MvTree.dataMap(c, "T"));
                rows.add(new String[]{
                        String.valueOf(n),
                        String.valueOf(sh.height),
                        String.valueOf(sh.nodes),
                        String.valueOf(sh.leaves),
                        sh.minLeaf + ".." + sh.maxLeaf,
                        String.valueOf(sh.leafEntries),
                        String.valueOf(sh.size),
                        String.format("%.1f", sh.fanout())
                });
            }
        }
        Db.table(new String[]{"rows", "height", "nodes", "leaves", "entries/leaf", "leafEntries", "size", "fanout"},
                rows);

        Db.note("行数 ×10，树高 +1：1 千 -> 2 层，1 万 -> 3 层，10 万 -> 4 层；到 30 万还是 4 层，只是叶子变多。");
        Db.note("leafEntries 恰好等于 size：每一行都在叶子里，非叶页只放路标（key + 孩子指针），不存整行。");
        Db.note("每页只装 24~40 条（30 万行时到 48），非叶页平均扇出几十 —— 和 A 段推算的 1170 差两个数量级，");
        Db.note("所以 H2 10 万行就 4 层了。层数由「一页装多少」决定，不是背下来的 3 层。");
    }

    // ------------------------------------------------------------------
    // C · 叶子里存了什么（实测）
    // ------------------------------------------------------------------

    private static void partCLeaf(Connection c) throws SQLException {
        Db.title("C · 叶子里到底存了什么（实测：把最左叶子的第一条 key / value 打出来）");
        Db.index(c, "CREATE INDEX ix_uid ON t(uid)");
        Db.index(c, "CREATE INDEX ix_abc ON t(a,b,cc)");

        String[] cols = MvTree.columnNames(c, "t");
        Db.note("1) 主表 t（id INT PRIMARY KEY，" + ROWS + " 行）+ 两个二级索引，逐棵树看最左叶子：");
        for (MvTree.Tree tr : MvTree.trees(c, "t")) {
            if ("delegate".equals(tr.kind)) {
                Db.note("   [" + tr.name + "] 主键（别名） -> 指向主表，不另占一棵 B 树（MVDelegateIndex）");
                continue;
            }
            MvTree.Shape sh = MvTree.shape(tr.map);
            String kind = "data".equals(tr.kind) ? "主表（数据本体）" : "二级索引（" + String.join(",", tr.columns) + "）";
            Db.note("   [" + tr.name + "] " + kind + "  map=" + sh.mapName + " size=" + sh.size
                    + " height=" + sh.height + " leaves=" + sh.leaves
                    + " entries/leaf=" + sh.minLeaf + ".." + sh.maxLeaf);
            Db.note("      key   = " + MvTree.keyText(sh.firstKey, cols));
            Db.note("      value = " + MvTree.valueText(sh.firstValue));
        }
        Db.note("   -> 主表：key 就是主键值（mainIndexColumn=" + MvTree.table(c, "t").getMainIndexColumn()
                + "，指的是第 1 列 id 被拿来当存储键），value 是整行 7 列 —— 按主键排，这就是聚簇。");
        Db.note("   -> 二级索引：key 只有「索引列 + rowid」，value 是 NULL，其他列一个都不存。");

        Db.note("");
        Db.note("2) 主表的 key 不是碰巧等于 1：另建一张主键写死不连续的表");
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
        MvTree.Shape intData = MvTree.shape(MvTree.dataMap(c, "t_int"));
        String[] intCols = MvTree.columnNames(c, "t_int");
        List<String> intKeys = new ArrayList<>();
        for (Object k : MvTree.headKeys(MvTree.dataMap(c, "t_int"), 3)) {
            intKeys.add(MvTree.keyText(k, intCols));
        }
        Db.note("   t_int 主表 map=" + intData.mapName + " 最左叶子前三条 key = " + String.join(" / ", intKeys));
        Db.note("   -> key 跟着主键走（1000000、1000007、1000014…），不是自增 rowid。");

        Db.note("");
        Db.note("3) 换成 VARCHAR 主键，对照看「按主键聚簇」是不是自带的");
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
        String[] strCols = MvTree.columnNames(c, "t_str");
        for (MvTree.Tree tr : MvTree.trees(c, "t_str")) {
            if ("delegate".equals(tr.kind)) continue;
            MvTree.Shape sh = MvTree.shape(tr.map);
            String kind = "data".equals(tr.kind) ? "主表" : "独立的主键索引（" + String.join(",", tr.columns) + "）";
            Db.note("   [" + tr.name + "] " + kind + " key=" + MvTree.keyText(sh.firstKey, strCols)
                    + "  value=" + MvTree.valueText(sh.firstValue));
        }
        Db.note("   -> VARCHAR 主键时主表 key 退回自增 rowid（1,2,3…），主键另占一棵 B 树。");
        Db.note("      「聚簇」不是表自带的，要看引擎拿什么当存储键：H2 只在单列整型主键时把主键当存储键");
        Db.note("      （今天测了两种：INT 可以、VARCHAR 不行）；InnoDB 则永远按主键聚簇 —— 所以建表必须有主键，没写也会补一个隐藏的。");
    }

    // ------------------------------------------------------------------
    // D · 回表（逻辑演示 + 推算）
    // ------------------------------------------------------------------

    private static void partDBackToTable(Connection c) throws SQLException {
        Db.title("D · 回表：二级索引只有 rowid，要别的列就得回主表再查一次");
        String[] cols = MvTree.columnNames(c, "t");
        MVMap<?, ?> data = MvTree.dataMap(c, "t");
        MVMap<?, ?> ixUid = null;
        for (MvTree.Tree tr : MvTree.trees(c, "t")) {
            if ("IX_UID".equals(tr.name)) ixUid = tr.map;
        }
        MvTree.Shape idx = MvTree.shape(ixUid);

        Object key = idx.firstKey;
        long rowid = MvTree.rowidOf(key);
        Object row = data.get(rowid);

        Db.note("1) 走 IX_UID 的最左叶子，读到一条：key = " + MvTree.keyText(key, cols));
        Db.note("2) 这条 key 只给了 rowid=" + rowid + "；拿它去主表 map 再查一次：");
        Db.note("      dataMap.get(" + rowid + "L) -> " + MvTree.valueText(row));
        Db.note("   —— 这一次查找就是「回表」：二级索引叶子不存行，只存 rowid，剩下的列得回主表拿。");
        Db.note("3) 如果 SELECT 的列全在二级索引的 key 里（比如只查 uid），逻辑上就不用回表 —— 覆盖索引。");

        // 对照读数：Day 1 的实测（scanCount 只算索引那 101 行，不含回表）
        Plan plan = Db.explain(c, "SELECT * FROM t WHERE uid = 42");
        int matched = Db.rows(c, "SELECT id FROM t WHERE uid = 42");
        long pages = (long) matched * idx.height;

        Db.note("");
        Db.note("[推算] 把回表的代价按树高摊开（树高 " + idx.height + " 是 B 段实测，下面的页访问次数是算的）：");
        Db.note("   uid = 42：" + plan.node + " 扫 " + plan.scan + " 行（实测 scanCount）、命中 " + matched + " 行（实测）");
        Db.note("   不覆盖：命中 " + matched + " 行，每行回表 1 次，每次最多碰树高 " + idx.height + " 个页 -> "
                + matched + " × " + idx.height + " = " + pages + " 次页访问（推算）");
        Db.note("   覆盖：   0 次回表（推算）");
        Db.note("⚠️ H2 的 scanCount 不统计回表（Day 1 F 段：SELECT * 与 SELECT uid 都是 101 行）。");
        Db.note("   所以 " + pages + " 这个数是推算值，只回答「量级」，不能和实测的 " + plan.scan + " 放同一张表比。");
        Db.note("   真要看回表次数，得等 MySQL 账号：Handler_read_rnd_next 的增量、EXPLAIN 的 Using index。");
    }
}
