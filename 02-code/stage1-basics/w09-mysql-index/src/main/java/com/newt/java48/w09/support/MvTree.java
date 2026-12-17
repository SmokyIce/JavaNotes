package com.newt.java48.w09.support;

import org.h2.engine.SessionLocal;
import org.h2.index.Index;
import org.h2.jdbc.JdbcConnection;
import org.h2.mvstore.MVMap;
import org.h2.mvstore.Page;
import org.h2.mvstore.db.MVDelegateIndex;
import org.h2.mvstore.db.MVIndex;
import org.h2.mvstore.db.MVSecondaryIndex;
import org.h2.mvstore.db.MVTable;
import org.h2.result.SearchRow;
import org.h2.schema.Schema;
import org.h2.table.Column;
import org.h2.value.ValueNull;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 把 H2 的索引树扒开看。
 *
 * <p>Day 1 的 {@code EXPLAIN ANALYZE} 只告诉我们「扫了多少行」。这一天要看的是「怎么存的」：
 * H2 2.2 的存储引擎是 MVStore，表和索引各是一棵 {@link MVMap}（B 树）。{@code MVMap.getRootPage()}
 * 是公开方法，于是可以真的从根页往下逐页数：树有几层、几片叶子、每页装几条、
 * 叶子里的 key / value 到底是什么。
 *
 * <p>全部数字都是数出来的（实测），不是估的。唯一要注意的是：这是 <b>H2 的 B 树</b>，
 * 不是 InnoDB 的 B+Tree —— 页装多少、扇出多大完全不同，别把两边数字放一张表比。
 */
public final class MvTree {

    private MvTree() {
    }

    /** 一棵 B 树的形状：从根页往下逐页数出来的。 */
    public static final class Shape {
        public final String mapName;
        public final long size;
        /** 层数：只有根一页时 = 1；根不算叶子时 = 根到叶的页数。 */
        public final int height;
        public final int nodes;
        public final int leaves;
        public final long leafEntries;
        public final int minLeaf;
        public final int maxLeaf;
        public final int rootKeys;
        public final int rootChildren;
        public final Object firstKey;
        public final Object firstValue;

        Shape(String mapName, long size, int height, int nodes, int leaves, long leafEntries,
              int minLeaf, int maxLeaf, int rootKeys, int rootChildren, Object firstKey, Object firstValue) {
            this.mapName = mapName;
            this.size = size;
            this.height = height;
            this.nodes = nodes;
            this.leaves = leaves;
            this.leafEntries = leafEntries;
            this.minLeaf = minLeaf;
            this.maxLeaf = maxLeaf;
            this.rootKeys = rootKeys;
            this.rootChildren = rootChildren;
            this.firstKey = firstKey;
            this.firstValue = firstValue;
        }

        /** 非叶页的平均孩子数（扇出）：总边数 = 总页数 - 1，摊到每个非叶页上。 */
        public double fanout() {
            if (nodes == 0) return 0;
            return (double) (leaves + nodes - 1) / nodes;
        }
    }

    /** 表上的一棵 B 树：名字 + 种类 + 对应的 MVMap（delegate 没有自己的 map，为 null）。 */
    public static final class Tree {
        /** 索引名，如 IX_UID / T_DATA / PRIMARY_KEY_5。 */
        public final String name;
        /** "data" 主表本体 / "delegate" 主键别名（不另占树） / "index" 二级索引。 */
        public final String kind;
        public final MVMap<?, ?> map;
        /** 索引列名（小写）；主表为 null。 */
        public final String[] columns;

        Tree(String name, String kind, MVMap<?, ?> map, String[] columns) {
            this.name = name;
            this.kind = kind;
            this.map = map;
            this.columns = columns;
        }
    }

    // ---------------- 拿到 MVMap ----------------

    public static SessionLocal session(Connection c) {
        return (SessionLocal) ((JdbcConnection) c).getSession();
    }

    public static MVTable table(Connection c, String tableName) {
        SessionLocal s = session(c);
        Schema schema = s.getDatabase().getSchema("PUBLIC");
        // H2 把没加引号的标识符存成大写：表名这里统一转大写再找
        MVTable t = (MVTable) schema.findTableOrView(s, tableName.toUpperCase());
        if (t == null) throw new IllegalArgumentException("找不到表: " + tableName);
        return t;
    }

    /** 主表（数据本体）的 MVMap：key = 存储键，value = 整行。 */
    public static MVMap<?, ?> dataMap(Connection c, String tableName) {
        return ((MVIndex<?, ?>) table(c, tableName).getScanIndex(session(c))).getMVMap();
    }

    /** 表上的全部 B 树：主表 + 二级索引（主键若只是别名则单列一条，没有 map）。 */
    public static List<Tree> trees(Connection c, String tableName) {
        List<Tree> out = new ArrayList<>();
        for (Index ix : table(c, tableName).getIndexes()) {
            if (ix instanceof MVDelegateIndex) {
                out.add(new Tree(ix.getName(), "delegate", null, null));
            } else if (ix instanceof MVSecondaryIndex sec) {
                out.add(new Tree(ix.getName(), "index", sec.getMVMap(), columnNames(ix)));
            } else if (ix instanceof MVIndex<?, ?> mi) {
                out.add(new Tree(ix.getName(), "data", mi.getMVMap(), null));
            }
        }
        return out;
    }

    private static String[] columnNames(Index ix) {
        Column[] cols = ix.getColumns();
        String[] names = new String[cols.length];
        for (int i = 0; i < cols.length; i++) names[i] = cols[i].getName().toLowerCase();
        return names;
    }

    /** 表的列名（小写，按位置）：拿来做 key 的可读输出。 */
    public static String[] columnNames(Connection c, String tableName) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT * FROM " + tableName + " WHERE 1=0");
             ResultSet rs = ps.executeQuery()) {
            ResultSetMetaData md = rs.getMetaData();
            String[] out = new String[md.getColumnCount()];
            for (int i = 0; i < out.length; i++) out[i] = md.getColumnLabel(i + 1).toLowerCase();
            return out;
        }
    }

    // ---------------- 数树 ----------------

    public static Shape shape(MVMap<?, ?> map) {
        Page<?, ?> root = map.getRootPage();
        Counter c = new Counter();
        walk(root, 1, c);

        Page<?, ?> leaf = root;
        while (!leaf.isLeaf()) leaf = leaf.getChildPage(0);

        return new Shape(map.getName(), map.size(), c.maxDepth, c.nodes, c.leaves, c.entries,
                c.minLeaf, c.maxLeaf, root.getKeyCount(), root.isLeaf() ? 0 : childCount(root),
                leaf.getKey(0), leaf.getValue(0));
    }

    private static final class Counter {
        int maxDepth;
        int nodes;
        int leaves;
        long entries;
        int minLeaf = Integer.MAX_VALUE;
        int maxLeaf;
    }

    private static void walk(Page<?, ?> p, int depth, Counter c) {
        if (p.isLeaf()) {
            c.leaves++;
            c.maxDepth = Math.max(c.maxDepth, depth);
            int k = p.getKeyCount();
            c.entries += k;
            c.minLeaf = Math.min(c.minLeaf, k);
            c.maxLeaf = Math.max(c.maxLeaf, k);
        } else {
            c.nodes++;
            int n = childCount(p);
            for (int i = 0; i < n; i++) walk(p.getChildPage(i), depth + 1, c);
        }
    }

    /**
     * 非叶页的孩子数。实测节点页的 {@code getKeyCount()} 比孩子数少 1
     * （rootKeys=5 时孩子是 6 个），多出来的那个只能试着取，越界就说明到头了。
     */
    private static int childCount(Page<?, ?> p) {
        int n = p.getKeyCount();
        while (true) {
            try {
                Page<?, ?> ch = p.getChildPage(n);
                if (ch == null) return n;
                n++;
            } catch (RuntimeException e) {
                return n;
            }
        }
    }

    /** 最左叶子的前 n 条 key（不够就有几条给几条）。 */
    public static List<Object> headKeys(MVMap<?, ?> map, int n) {
        Page<?, ?> leaf = map.getRootPage();
        while (!leaf.isLeaf()) leaf = leaf.getChildPage(0);
        List<Object> out = new ArrayList<>();
        for (int i = 0; i < Math.min(n, leaf.getKeyCount()); i++) out.add(leaf.getKey(i));
        return out;
    }

    // ---------------- 把 key / value 写成一行字 ----------------

    /**
     * key 的可读形式：
     * <ul>
     *   <li>主表：{@code Long=1}（key 就是一个值）</li>
     *   <li>二级索引：{@code rowid=1000 {uid=0}}（SearchRow：rowid 在 key 字段里，索引列在值里）</li>
     * </ul>
     */
    public static String keyText(Object key, String[] tableCols) {
        if (key instanceof SearchRow r) {
            StringBuilder sb = new StringBuilder("rowid=").append(r.getKey());
            List<String> parts = new ArrayList<>();
            for (int i = 0; i < r.getColumnCount(); i++) {
                Object v = r.getValue(i);
                if (v == null || v instanceof ValueNull) continue;
                String name = (tableCols != null && i < tableCols.length) ? tableCols[i] : ("col" + i);
                parts.add(name + "=" + v);
            }
            if (!parts.isEmpty()) sb.append(" {").append(String.join(", ", parts)).append("}");
            return sb.toString();
        }
        return key.getClass().getSimpleName() + "=" + key;
    }

    /** value 的可读形式：整行（SearchRow）就逐列列出；ValueNull 写 NULL。 */
    public static String valueText(Object v) {
        if (v == null || v instanceof ValueNull) return "NULL";
        if (v instanceof SearchRow r) {
            List<String> cols = new ArrayList<>();
            for (int i = 0; i < r.getColumnCount(); i++) cols.add(String.valueOf(r.getValue(i)));
            return "整行[" + String.join(", ", cols) + "]";
        }
        return String.valueOf(v);
    }

    /** 从一条 key 里取出 rowid：二级索引的 SearchRow 用 getKey()，主表就是 Long 本身。 */
    public static long rowidOf(Object key) {
        if (key instanceof SearchRow r) return r.getKey();
        if (key instanceof Number n) return n.longValue();
        throw new IllegalArgumentException("取不出 rowid: " + key);
    }
}
