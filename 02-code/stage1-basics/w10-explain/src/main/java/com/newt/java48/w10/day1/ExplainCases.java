package com.newt.java48.w10.day1;

import com.newt.java48.w10.support.Db;
import com.newt.java48.w10.support.Plan;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;

/**
 * W10 Day 1 · EXPLAIN 先对号：每一列在回答什么问题，H2 能对上哪几列。
 *
 * <p>口径先写清楚（免得把预期当实测）：
 * <ul>
 *   <li>本机 MySQL 8.0 仍连不上（root 未知，1045），今天所有读数都是 <b>H2 2.2.224 实测</b>；</li>
 *   <li>「MySQL 该看哪一列 / 预期值」全部是 <b>[待验]</b>，等账号到位逐条对；</li>
 *   <li>H2 给的是：访问路径 node、scanCount（真扫了几行）、matched（命中几行）、index sorted；</li>
 *   <li>H2 不给的：possible_keys、key_len、ref、filtered、partitions，以及 MySQL 那个「估算」的 rows。</li>
 * </ul>
 *
 * <p>表与数据分布和 W09 完全一样，所以 C3/C4/C5/C7/C9 的读数能直接和 W09 Day 1 对账
 * （101 / 601 / 1001 / 1113 / 33335）。
 */
public class ExplainCases {

    private static final int ROWS = 100_000;

    public static void main(String[] args) throws Exception {
        try (Connection c = Db.open("w10explain")) {
            Db.seed(c, ROWS);
            Db.index(c, "CREATE INDEX ix_uid ON t(uid)");
            Db.index(c, "CREATE INDEX ix_code ON t(code)");
            Db.index(c, "CREATE INDEX ix_abc ON t(a,b,cc)");
            Db.index(c, "CREATE INDEX ix_stat ON t(stat)");

            Db.note("表 t：" + ROWS + " 行（分布同 W09）；索引：PRIMARY(id) / ix_uid(uid) / ix_code(code) / ix_abc(a,b,cc) / ix_stat(stat)");
            Db.note("口径：H2 2.2.224 上实测；MySQL 栏是「该看哪一列 + 预期值」，全部 [待验]");

            columns();
            cases(c);
            onlyMySql();
        }
    }

    // ------------------------------------------------------------------
    // A · 列对号：每列回答什么问题
    // ------------------------------------------------------------------

    private static void columns() {
        Db.title("A · MySQL EXPLAIN 列对号（经典十列 + 8.0 新增两列）");
        Db.note("「十列」指老版 EXPLAIN：id / select_type / table / type / possible_keys / key / key_len / ref / rows / Extra");
        Db.note("MySQL 5.7 起多了 partitions 和 filtered，8.0 实际输出 12 列 —— 一起列在这里");

        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"id", "查询块编号：同 id 属同一 SELECT", "无（单条 SQL）", "待验"});
        rows.add(new String[]{"select_type", "SIMPLE / PRIMARY / SUBQUERY / DERIVED", "无", "待验"});
        rows.add(new String[]{"table", "这一行在访问哪张表 / 派生表", "计划里的表 T", "可对"});
        rows.add(new String[]{"partitions", "命中哪些分区（5.7+ 新增）", "无", "待验"});
        rows.add(new String[]{"type", "怎么找：const/ref/range/index/ALL", "direct lookup / IX_XXX / tableScan", "粗对"});
        rows.add(new String[]{"possible_keys", "哪些索引「可能能用」（候选）", "无", "待验"});
        rows.add(new String[]{"key", "实际用了哪条索引；NULL=没用", "计划里的 IX_XXX", "可对"});
        rows.add(new String[]{"key_len", "用了索引多少字节 -> 联合索引几列", "无", "待验"});
        rows.add(new String[]{"ref", "索引列拿谁等值比：const/列/func", "无", "待验"});
        rows.add(new String[]{"rows", "优化器「估算」要扫多少行", "scanCount（是实测值）", "仅数值可比"});
        rows.add(new String[]{"filtered", "过滤后剩百分之几（估算）", "matched / scan 粗算", "待验"});
        rows.add(new String[]{"Extra", "Using index/where/filesort/temporary", "index sorted / direct lookup", "部分可对"});

        Db.table(new String[]{"MySQL 列", "回答什么问题", "H2 对应读数", "今天口径"}, rows);
        Db.note("三句要紧的话：");
        Db.note("  1) rows 不是「扫了多少行」的实测值，是优化器的统计估算；要看实测得用 EXPLAIN ANALYZE（8.0.18+）或 Handler 计数。");
        Db.note("     所以它和 H2 的 scanCount 只能比量级，不能当同一个数。");
        Db.note("  2) possible_keys 只是候选，key 才是结果；两个都为 NULL 才是「这表上没有能用的索引」。");
        Db.note("  3) H2 能接住的只有三样：访问路径（对 type/key）、scanCount（对 rows 的量级）、index sorted（对 Extra 的免排序）。");
    }

    // ------------------------------------------------------------------
    // B · 10 条案例：H2 读数 + MySQL 该看哪一列
    // ------------------------------------------------------------------

    private static final class Case {
        final String id;
        final String title;
        final String sql;
        final String mysqlCols;
        final String mysqlExpect;
        final String read;

        Case(String id, String title, String sql, String mysqlCols, String mysqlExpect, String read) {
            this.id = id;
            this.title = title;
            this.sql = sql;
            this.mysqlCols = mysqlCols;
            this.mysqlExpect = mysqlExpect;
            this.read = read;
        }
    }

    private static List<Case> cases() {
        List<Case> list = new ArrayList<>();

        list.add(new Case("C1", "全表扫描：WHERE 列没有可用索引",
                "SELECT * FROM t WHERE cc = 7",
                "type / key / rows / Extra",
                "type=ALL，key=NULL，possible_keys=NULL，Extra=Using where",
                "cc 只是 ix_abc 的第三列，缺 a、b 起点，定位不了 -> 扫 10 万行（命中 1000 行）。"));

        list.add(new Case("C2", "主键等值：一查就中",
                "SELECT * FROM t WHERE id = 42",
                "type / key / key_len / ref / rows",
                "type=const，key=PRIMARY，key_len=4，ref=const，rows=1",
                "H2 主键索引自动命名 PRIMARY_KEY_5；扫描 2 = 命中 1 再探 1 下（同样是「命中 + 1」）。const 表示「最多一行」。"));
        // 注：扫描 2 的读数是 H2 实测，PRIMARY_KEY_5 是 H2 自己起的索引名。

        list.add(new Case("C3", "二级索引等值：最常用的一种",
                "SELECT * FROM t WHERE uid = 42",
                "type / possible_keys / key / key_len / ref / Extra",
                "type=ref，possible_keys=ix_uid，key=ix_uid，key_len=5（INT 可空 = 4+1），ref=const",
                "H2 只给 IX_UID 与 scanCount 101；possible_keys / key_len 要等 MySQL。SELECT * 还要拿主键回表取其余列。"));

        list.add(new Case("C4", "范围查询：范围越宽扫得越多",
                "SELECT * FROM t WHERE uid BETWEEN 40 AND 45",
                "type / key / key_len / rows / Extra",
                "type=range，key=ix_uid，key_len=5，rows 估算约 600",
                "H2 扫描 601 = 区间里 600 行 + 1（末尾探测）；把 6 个等值点连成一整段扫，代价跟区间宽度成正比。"));

        list.add(new Case("C5", "最左前缀跳列：a 定位、cc 只能过滤",
                "SELECT * FROM t WHERE a = 1 AND cc = 1",
                "key / key_len / Extra",
                "key=ix_abc，key_len=5（只算 a，b/cc 没算），Extra=Using index condition",
                "H2 扫描 1001（与「只用 a」一样），命中 10（cc 事后过滤掉了）。MySQL 用 key_len 一眼看出只吃到第一列。"));

        list.add(new Case("C6", "函数包住列：排序值对不上，索引失效",
                "SELECT * FROM t WHERE UPPER(code) = '42'",
                "type / possible_keys / key / rows / Extra",
                "type=ALL，possible_keys=NULL，key=NULL，Extra=Using where",
                "对列加工后索引里存的 '42' 对不上 UPPER 之后的值 -> 全表 100001。对照 code='42' 只扫 2 行（W09 实测）。"));

        list.add(new Case("C7", "前缀 LIKE：被改写成范围",
                "SELECT * FROM t WHERE code LIKE '42%'",
                "type / key / key_len / rows / Extra",
                "type=range，key=ix_code，key_len 是整列长度（utf8mb4：20*4+2+1=83）",
                "H2 计划把 LIKE 改写成 CODE >= '42' AND CODE < '43'：扫 1113 命中 1111（1:1）。对照 '%42' 是全表 100001。"));

        list.add(new Case("C8", "排序 + LIMIT：索引免掉排序",
                "SELECT * FROM t ORDER BY uid LIMIT 10",
                "type / key / rows / Extra",
                "type=index，key=ix_uid，rows 约 10，Extra 不出现 Using filesort",
                "H2 计划里多一行 index sorted，扫 10 行就停；没索引时是 tableScan 100001 再排。看 Extra 有没有 filesort 最直接。"));

        list.add(new Case("C9", "低选择性：用了索引也救不了（优化器可能放弃）",
                "SELECT * FROM t WHERE stat = 1",
                "type / possible_keys / key / rows / Extra",
                "两种可能：type=ref、key=ix_stat；或 type=ALL、key=NULL（optimizer 放弃索引，possible_keys 仍列 ix_stat）",
                "H2 走了 IX_STAT，扫 33335 只缩到三分之一。MySQL 会不会嫌弃它、改回全表扫是成本决策，H2 模拟不了。"));

        list.add(new Case("C10", "覆盖索引：Extra 里有没有 Using index",
                "SELECT uid FROM t WHERE uid = 42",
                "type / key / key_len / Extra",
                "type=ref，key=ix_uid，Extra 出现 Using index（覆盖）；对照 SELECT * 没有 Using index",
                "H2 两条 SQL 都是 IX_UID 扫 101（scanCount 不数回表），看不出差别；差异只在 MySQL 的 Extra 上。"));

        return list;
    }

    private static void cases(Connection c) throws Exception {
        List<Case> list = cases();

        Db.title("B · 10 条案例：H2 实测读数（MySQL 栏全部 [待验]）");
        List<String[]> table = new ArrayList<>();
        for (Case k : list) {
            Plan p = Db.explain(c, k.sql);
            int matched = Db.rows(c, k.sql);
            table.add(new String[]{k.id, p.node, p.scanText(), String.valueOf(matched), p.extra()});
        }
        Db.table(new String[]{"#", "H2 access path", "scanned", "matched", "H2 extra"}, table);

        Db.note("逐条看「MySQL 这行该看哪一列」（预期值都基于 MySQL 8.0 文档与常见输出，未实测）");
        for (Case k : list) {
            System.out.println();
            System.out.println("   " + k.id + " · " + k.title);
            System.out.println("      SQL    : " + k.sql);
            System.out.println("      MySQL  : 该看 " + k.mysqlCols + "   [待验]");
            System.out.println("               预期 " + k.mysqlExpect);
            System.out.println("      读法   : " + k.read);
        }
    }

    // ------------------------------------------------------------------
    // C · 只能等 MySQL 的清单
    // ------------------------------------------------------------------

    private static void onlyMySql() {
        Db.title("C · 只能等 MySQL 的清单（H2 量不出来）");
        Db.note("1) possible_keys：候选索引列表 —— H2 计划只打印最终选中的路径，没有「候选」这个概念。");
        Db.note("2) key_len：用了几字节、联合索引吃到第几列 —— H2 没有字节数，「最左前缀」只能靠 scanCount 间接看。");
        Db.note("3) ref / filtered：等值比较对象与过滤百分比 —— H2 只有 scanCount 与 matched，百分比得自己除。");
        Db.note("4) 优化器会不会放弃索引（C9）：H2 一律用上 ix_stat；MySQL 是成本决策，必须实测。");
        Db.note("5) Extra 全套：Using index（覆盖）/ Using filesort / Using temporary / Using index condition —— ");
        Db.note("   H2 只有 index sorted 和 direct lookup 两个标记，不能和 MySQL 的 Extra 画等号。");
        Db.note("6) rows 是统计估算，scanCount 是实际扫了多少行 —— 要看 MySQL 的实测值用 EXPLAIN ANALYZE（8.0.18+）。");
        Db.note("下一步：拿到 MySQL 账号后，把这 10 条 SQL 按顺序贴进 w09 的 mysql-verify.sql 新开一段，逐条对上面的预期。");
    }
}
