package com.newt.java48.w09.day1;

import com.newt.java48.w09.support.Db;
import com.newt.java48.w09.support.Plan;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;

/**
 * 索引为什么没用上：三种最常见的写法，每种配一个「改对了就命中」的对照。
 *
 * <p>共同点只有一个 —— <b>索引记的是「列里原本的值」</b>。
 * 只要 WHERE 里比较的东西不是列里原本的那个值（被函数改过、被运算改过、被类型转换改过），
 * 索引里的顺序就对不上，只能退回全表扫。
 */
public class IndexFail {

    public static void main(String[] args) throws Exception {
        try (Connection c = Db.open("w09fail")) {
            Db.seed(c, 100_000);
            Db.index(c, "CREATE INDEX ix_uid ON t(uid)");
            Db.index(c, "CREATE INDEX ix_code ON t(code)");
            System.out.println("表 t：100000 行，uid / code 上都有索引");

            sectionFunc(c);
            sectionArith(c);
            sectionImplicit(c);
            sectionLike(c);
            sectionMixed(c);
            summary();
        }
    }

    /** 失效一：列被函数包住。 */
    private static void sectionFunc(Connection c) throws Exception {
        Db.title("失效一 · 列被函数包住：UPPER(code)");
        String bad = "SELECT * FROM t WHERE UPPER(code) = '42'";
        String good = "SELECT * FROM t WHERE code = '42'";

        List<String[]> rows = new ArrayList<>();
        for (String[] pair : new String[][]{{"UPPER(code)='42'", bad}, {"code='42'", good}}) {
            Plan p = Db.explain(c, pair[1]);
            rows.add(new String[]{pair[0], p.node, p.scanText(), String.valueOf(Db.rows(c, pair[1])), ""});
        }
        Db.table(rows);

        Db.note("索引里存的是 code 的原值 '42'，不是 UPPER 之后的 '42'。函数一包，引擎就没法用索引定位。");
        Db.note("能挪到右边的只有「作用在常量上」的函数：`code = UPPER(?)` 这种写法右边算一次就行。");
        Db.note("作用在列上的函数挪不走 —— 要么写入时就把值统一大写存好，要么建函数索引（MySQL 8 才有）。");
    }

    /** 失效二：列参与运算。 */
    private static void sectionArith(Connection c) throws Exception {
        Db.title("失效二 · 列参与运算：uid + 1 = 43");
        String bad = "SELECT * FROM t WHERE uid + 1 = 43";
        String good = "SELECT * FROM t WHERE uid = 42";

        List<String[]> rows = new ArrayList<>();
        for (String[] pair : new String[][]{{"uid+1=43", bad}, {"uid=42", good}}) {
            Plan p = Db.explain(c, pair[1]);
            rows.add(new String[]{pair[0], p.node, p.scanText(), String.valueOf(Db.rows(c, pair[1])), ""});
        }
        Db.table(rows);

        Db.note("`uid + 1 = 43` 和 `uid = 42` 结果一样，但前者对索引来说是「一列未知的新值」。");
        Db.note("改法永远是「把运算挪到常量那边」：uid = 43 - 1。");
    }

    /** 失效三：隐式类型转换（最容易在线上悄悄发生的一种）。 */
    private static void sectionImplicit(Connection c) throws Exception {
        Db.title("失效三 · 隐式类型转换：varchar 列和数字比");
        String bad = "SELECT * FROM t WHERE code = 42";
        String good = "SELECT * FROM t WHERE code = '42'";

        List<String[]> rows = new ArrayList<>();
        for (String[] pair : new String[][]{{"code=42 (数字)", bad}, {"code='42' (字符串)", good}}) {
            Plan p = Db.explain(c, pair[1]);
            rows.add(new String[]{pair[0], p.node, p.scanText(), String.valueOf(Db.rows(c, pair[1])), ""});
        }
        Db.table(rows);

        Db.note("code 是 VARCHAR，右边写了个不带引号的 42。引擎必须把列转成数字才能比，");
        Db.note("于是索引失效 —— 而且不报错、结果还是对的，所以线上很难发现。");
        Db.note("这条最阴的地方：MyBatis 里 `#{id}` 传 Integer 给 varchar 字段就是这个形状。");
        Db.note("H2 上和 MySQL 上表现一致（都是 tableScan），这条可以当通用结论用。");
    }

    /** 失效四：LIKE 的左边通配。 */
    private static void sectionLike(Connection c) throws Exception {
        Db.title("失效四 · LIKE：前缀能用索引，前面带 % 就不行");
        String prefix = "SELECT * FROM t WHERE code LIKE '42%'";
        String anywhere = "SELECT * FROM t WHERE code LIKE '%42'";

        List<String[]> rows = new ArrayList<>();
        Plan p1 = Db.explain(c, prefix);
        rows.add(new String[]{"LIKE '42%'", p1.node, p1.scanText(), String.valueOf(Db.rows(c, prefix)), ""});
        Plan p2 = Db.explain(c, anywhere);
        rows.add(new String[]{"LIKE '%42'", p2.node, p2.scanText(), String.valueOf(Db.rows(c, anywhere)), ""});
        Db.table(rows);

        Db.note("前缀匹配的计划里能看到引擎把 LIKE 改写成范围：`CODE >= '42' AND CODE < '43'`。");
        Db.note("这一改很关键 —— 扫 " + p1.scanText() + " 行命中 " + Db.rows(c, prefix)
                + " 行，基本是 1:1，没有白扫。");
        Db.note("它的成本来自「以 42 开头的值本来就有 1111 个」，不是索引在浪费：");
        Db.note("'42'、'420'~'429'、'4200'~'4299'…… 都落在这段区间里。");
        Db.note("而 `%42` 没有左边界，只能全表扫 " + p2.scanText() + " 行才拿到 "
                + Db.rows(c, anywhere) + " 行 —— 差了两个数量级。");
    }

    /** 混合：同一个 WHERE 里，能用索引的部分只有一段。 */
    private static void sectionMixed(Connection c) throws Exception {
        Db.title("混合 · 同一个 WHERE 里，只有一部分能用上索引");
        String sql = "SELECT * FROM t WHERE uid BETWEEN 1 AND 5 AND UPPER(code) = '3'";
        Plan p = Db.explain(c, sql);
        Db.note(sql);
        Db.note("  ->  " + p.node + "，扫 " + p.scanText() + " 行，命中 " + Db.rows(c, sql) + " 行");
        Db.note("uid 那一段（5 个值 × 100 行 = 500）把范围缩下来了，");
        Db.note("UPPER(code) 那一段完全没帮上忙 —— 它是在扫出来的 500 行上逐行算的（也就是「回表过滤」）。");
        Db.note("所以「索引失效」很少是「整个查询都不走索引」，多数是「只走了一部分」。");
    }

    private static void summary() {
        Db.title("小结");
        Db.note("四种失效背后是同一句话：索引按「列的原始值」排序，");
        Db.note("WHERE 里一旦对列做了加工（函数 / 运算 / 类型转换 / 左边通配），顺序就对不上。");
        Db.note("排查顺序：看计划里是不是 tableScan → 再看 WHERE 里有没有对这列动手 → 最后才怀疑索引没建。");
    }
}
