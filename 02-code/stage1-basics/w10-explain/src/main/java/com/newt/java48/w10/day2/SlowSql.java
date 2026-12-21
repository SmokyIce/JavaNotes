package com.newt.java48.w10.day2;

import com.newt.java48.w10.support.Db;
import com.newt.java48.w10.support.Plan;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * W10 Day 2 · 自己制造慢 SQL + 建索引前后对比。
 *
 * <p>Day 1 是把 EXPLAIN 的列「对号」；今天倒过来用：
 * 亲手造 4 条「慢形状」的 SQL，每条只在一张「只有主键」的表上起步（before），
 * 再加对症的索引（after），看扫描行数到底变了多少 —— SQL 版的前后对照。
 *
 * <p>口径（和 Day 1 / W09 一致）：
 * <ul>
 *   <li>所有读数都是 <b>H2 2.2.224 实测</b>的 scanCount / matched，<b>不拿毫秒当证据</b>；</li>
 *   <li>每条慢形状各开一个独立的内存库（w10slow1..4），底座干净、互不污染；</li>
 *   <li>MySQL 栏只写「该看哪一列 + 预期」，全部标 <b>[待验]</b>；</li>
 *   <li>表与数据分布同 W09 / W10 Day 1（10 万行），读数能和 101 / 601 / 1001 / 1113 / 33335 对账。</li>
 * </ul>
 */
public class SlowSql {

    private static final int ROWS = 100_000;

    public static void main(String[] args) throws Exception {
        Db.note("表 t：" + ROWS + " 行（分布同 W09 / W10 Day 1）；每条慢形状一个独立内存库，从「只有主键」起步");
        Db.note("口径：H2 2.2.224 实测 scanCount / matched，不看毫秒；MySQL 栏写「该看哪一列 + 预期」，全部 [待验]");
        Db.note("说明：大范围那条命中 98900 行（全表 98.9%），H2 在内存里快，这里只认「扫了多少行」这一层读数");

        List<String[]> summary = new ArrayList<>();
        summary.add(s1());
        summary.add(s2());
        summary.add(s3());
        summary.add(s4());

        Db.title("总账 · 四条慢形状：无索引 → 建索引 → 对症处理（H2 实测 scanned / matched）");
        Db.table(new String[]{"#", "慢形状", "before：无索引", "建索引后", "对症后", "MySQL 关键列"},
                summary);
        Db.note("读法：加索引后扫描数「几乎没变 / 变差 / 还得改写法」的三条，才是今天真正想看的；");
        Db.note("      MySQL 的 type / key / key_len / rows / filtered / Extra 该看哪一列，逐条写在每段末尾。");
    }

    // ------------------------------------------------------------------
    // 一条对照读数
    // ------------------------------------------------------------------

    private static final class Step {
        final String stage;
        final String change;
        final String sql;
        final Plan plan;
        final int matched;

        Step(String stage, String change, String sql, Plan plan, int matched) {
            this.stage = stage;
            this.change = change;
            this.sql = sql;
            this.plan = plan;
            this.matched = matched;
        }

        String scan() {
            return plan.scanText();
        }

        String[] cells() {
            return new String[]{stage, change, plan.node, plan.scanText(),
                    String.valueOf(matched), plan.extra()};
        }
    }

    private static Step measure(Connection c, String stage, String change, String sql) throws SQLException {
        Plan p = Db.explain(c, sql);
        int m = Db.rows(c, sql);
        return new Step(stage, change, sql, p, m);
    }

    private static void dumpSteps(List<Step> steps) {
        List<String[]> rows = new ArrayList<>();
        for (Step s : steps) rows.add(s.cells());
        Db.table(new String[]{"step", "change", "H2 access path", "scanned", "matched", "H2 extra"}, rows);
        Db.note("SQL：");
        for (Step s : steps) {
            Db.note("  [" + s.stage + " / " + s.change + "] " + s.sql);
        }
    }

    // ------------------------------------------------------------------
    // S1 · 大范围
    // ------------------------------------------------------------------

    private static String[] s1() throws Exception {
        Db.title("S1 · 慢形状一：大范围（uid > 10，占全表 98.9%）");
        Db.note("为什么慢：条件几乎不筛掉任何数据（命中 98900 / 100000），要定位的区间差不多就是整棵树。");

        try (Connection c = Db.open("w10slow1")) {
            Db.seed(c, ROWS);
            List<Step> steps = new ArrayList<>();

            String wide = "SELECT * FROM t WHERE uid > 10";
            Step before = measure(c, "before", "无二级索引", wide);
            steps.add(before);

            Db.index(c, "CREATE INDEX ix_uid ON t(uid)");
            Step after = measure(c, "after", "+ix_uid", wide);
            steps.add(after);
            Step nextVal = measure(c, "改写法", "+ix_uid", "SELECT * FROM t WHERE uid >= 11");
            steps.add(nextVal);
            Step narrowGt = measure(c, "缩窄", "+ix_uid", "SELECT * FROM t WHERE uid > 990");
            steps.add(narrowGt);
            Step narrowGe = measure(c, "缩窄", "+ix_uid", "SELECT * FROM t WHERE uid >= 991");
            steps.add(narrowGe);

            dumpSteps(steps);

            Db.note("读法：");
            Db.note("  1) 加了 ix_uid，扫描从 " + before.scan() + " 只降到 " + after.scan()
                    + " —— 命中还是 " + after.matched + " 行；区间占 98.9% 时，走索引几乎等于全表。");
            Db.note("  2) 同样是「uid 大于 10」，写成 uid > 10 要扫 " + after.scan()
                    + "，写成 uid >= 11 只扫 " + nextVal.scan() + "（差 " + (Long.parseLong(after.scan()) - Long.parseLong(nextVal.scan()))
                    + " 行 —— 正好是 uid=10 那一整组的 100 行）：读数上等价于严格大于把边界值那组也扫了一遍。");
            Db.note("  3) 缩窄范围才真有用：uid > 990 扫 " + narrowGt.scan() + " 命中 " + narrowGt.matched
                    + "；换成 uid >= 991 扫 " + narrowGe.scan() + " —— 同一个「边界整组」现象再出现一次。");
            Db.note("  4) 对症：这条查询本来就要返回 98900 行，索引救不了；能改的是范围宽度（或加 LIMIT / 分页）。");
            Db.note("MySQL 该看哪一列 [待验]：");
            Db.note("  before：type=ALL、key=NULL、possible_keys=NULL、Extra=Using where；");
            Db.note("  after ：type=range、key=ix_uid、possible_keys=ix_uid、rows≈98900、filtered≈100；");
            Db.note("  看点：范围占 98.9% 时，MySQL 优化器可能嫌成本高回全表 —— possible_keys 有 ix_uid 但 key=NULL、type=ALL；");
            Db.note("        H2 一律走索引（实测走了），MySQL 会不会放弃只能实测。");

            return new String[]{"S1", "大范围 uid > 10",
                    before.scan() + " / " + before.matched,
                    "ix_uid " + after.scan() + " / " + after.matched + "（几乎没省）",
                    "缩窄 uid >= 991 " + narrowGe.scan() + " / " + narrowGe.matched,
                    "type / key / possible_keys"};
        }
    }

    // ------------------------------------------------------------------
    // S2 · 低选择性
    // ------------------------------------------------------------------

    private static String[] s2() throws Exception {
        Db.title("S2 · 慢形状二：低选择性（stat = 1，三分之一的行都命中）");
        Db.note("为什么慢：stat 只有 0/1/2 三个值，每一档约 1/3 的表；索引定位到的是一大片，不是一行。");

        try (Connection c = Db.open("w10slow2")) {
            Db.seed(c, ROWS);
            List<Step> steps = new ArrayList<>();

            String one = "SELECT * FROM t WHERE stat = 1";
            String combo = "SELECT * FROM t WHERE stat = 1 AND uid = 42";

            Step beforeOne = measure(c, "before", "无二级索引", one);
            steps.add(beforeOne);
            Step beforeCombo = measure(c, "before", "无二级索引", combo);
            steps.add(beforeCombo);

            Db.index(c, "CREATE INDEX ix_stat ON t(stat)");
            Step afterOne = measure(c, "after", "+ix_stat", one);
            steps.add(afterOne);
            Step afterCombo = measure(c, "after", "+ix_stat", combo);
            steps.add(afterCombo);

            Db.index(c, "CREATE INDEX ix_uid ON t(uid)");
            Step both = measure(c, "再挑索引", "+ix_stat +ix_uid", combo);
            steps.add(both);

            dumpSteps(steps);

            Db.note("读法：");
            Db.note("  1) 单列 ix_stat 把扫描从 " + beforeOne.scan() + " 压到 " + afterOne.scan()
                    + "（约 1/3）—— 命中 " + afterOne.matched + " 行，本来就要返回 3.3 万行；索引只能缩到这片，救不了。");
            Db.note("  2) 两个索引都在时，stat = 1 AND uid = 42 引擎选的是 ix_uid：扫 " + both.scan()
                    + " 命中 " + both.matched + "（只有 ix_stat 时是 " + afterCombo.scan() + " / " + afterCombo.matched
                    + "）—— 两个条件里有一个高选择性的，引擎会去用它。");
            Db.note("  3) 对症：低选择性列别单独做索引；查询本来就要 1/3 的表就分页 / 限流，或配一个高选择性条件。");
            Db.note("MySQL 该看哪一列 [待验]：");
            Db.note("  before：type=ALL、key=NULL、rows 估算≈33333；");
            Db.note("  after ：type=ref、key=ix_stat、rows 估算≈33333（用了索引、估算行数照样很大 = 低选择性的典型信号）；");
            Db.note("          filtered：单条件 stat=1 约 33%；组合条件时 possible_keys=ix_stat,ix_uid，key 选谁看成本；");
            Db.note("          看点：MySQL 可能直接 type=ALL / key=NULL 放弃 ix_stat（优化器成本决策）—— 待验。");

            return new String[]{"S2", "低选择性 stat = 1",
                    beforeOne.scan() + " / " + beforeOne.matched,
                    "ix_stat " + afterOne.scan() + " / " + afterOne.matched + "（只缩到 1/3）",
                    "配 uid = 42 走 ix_uid " + both.scan() + " / " + both.matched,
                    "key_len / rows / filtered"};
        }
    }

    // ------------------------------------------------------------------
    // S3 · 函数包住列
    // ------------------------------------------------------------------

    private static String[] s3() throws Exception {
        Db.title("S3 · 慢形状三：函数包住列（WHERE UPPER(code) = '42'）");
        Db.note("为什么慢：索引叶子存的是 code 原值；套了 UPPER() 之后条件值和索引项对不上，只能逐行算。");

        try (Connection c = Db.open("w10slow3")) {
            Db.seed(c, ROWS);
            List<Step> steps = new ArrayList<>();

            String wrapped = "SELECT * FROM t WHERE UPPER(code) = '42'";
            Step before = measure(c, "before", "无二级索引", wrapped);
            steps.add(before);

            Db.index(c, "CREATE INDEX ix_code ON t(code)");
            Step afterIdx = measure(c, "after", "+ix_code", wrapped);
            steps.add(afterIdx);
            Step rewrite = measure(c, "对症：改写", "+ix_code", "SELECT * FROM t WHERE code = '42'");
            steps.add(rewrite);

            String exprErr = null;
            try {
                Db.index(c, "CREATE INDEX ix_upper ON t(UPPER(code))");
            } catch (SQLException e) {
                exprErr = e.getMessage() == null ? e.toString() : e.getMessage().split("\\R")[0];
            }

            Db.index(c, "ALTER TABLE t ADD COLUMN code_u VARCHAR(20) GENERATED ALWAYS AS (UPPER(code))");
            Db.index(c, "CREATE INDEX ix_code_u ON t(code_u)");
            Step genStill = measure(c, "对症：生成列", "+ix_code_u，原 SQL 不改", wrapped);
            steps.add(genStill);
            Step genHit = measure(c, "对症：生成列", "+ix_code_u，改查 code_u", "SELECT * FROM t WHERE code_u = '42'");
            steps.add(genHit);

            dumpSteps(steps);

            Db.note("读法：");
            Db.note("  1) 建了 ix_code 之后，UPPER(code) = '42' 还是全表 " + afterIdx.scan() + " 命中 " + afterIdx.matched
                    + " —— 索引在，但值对不上，等于没建。");
            Db.note("  2) 对症一：改写 SQL 去掉函数（code = '42'）→ 扫 " + rewrite.scan() + " 命中 " + rewrite.matched
                    + "（前缀边界，和 W09 Day 1 的 2 / 1 对上）。前提是语义等价（code 全是数字串，UPPER 改不了结果）。");
            Db.note("  3) 对症二（MySQL 8.0.13+）：函数索引 CREATE INDEX ix_upper_code ON t ((UPPER(code)))，");
            Db.note("     原 SQL 不用改、命中 key=ix_upper_code —— [待验]，已写进 mysql-verify.sql 第 11 段。");
            Db.note("  4) H2 试建表达式索引：" + (exprErr == null ? "居然成功了" : "语法报错 -> " + exprErr));
            Db.note("     H2 2.2.224 只能改用生成列模拟：code_u = UPPER(code) 上建 ix_code_u。");
            Db.note("     后两行：原 SQL 不改，就算有 ix_code_u 也照样全表 " + genStill.scan()
                    + "；改写成 code_u = '42' 才扫 " + genHit.scan() + " 命中 " + genHit.matched + "。");
            Db.note("MySQL 该看哪一列 [待验]：");
            Db.note("  原 SQL：type=ALL、possible_keys=NULL、key=NULL、Extra=Using where（和 Day 1 的 C6 同款）；");
            Db.note("  改写后：type=ref、key=ix_code、key_len=83（utf8mb4：20×4+2+1）、Extra=Using where 或 Using index condition；");
            Db.note("  函数索引后：key=ix_upper_code、type=ref、key_len 按函数返回类型算。");

            return new String[]{"S3", "函数包列 UPPER(code)='42'",
                    before.scan() + " / " + before.matched,
                    "ix_code " + afterIdx.scan() + " / " + afterIdx.matched + "（失效）",
                    "改写成 code='42' " + rewrite.scan() + " / " + rewrite.matched,
                    "possible_keys / key / key_len"};
        }
    }

    // ------------------------------------------------------------------
    // S4 · 深分页
    // ------------------------------------------------------------------

    private static String[] s4() throws Exception {
        Db.title("S4 · 慢形状四：深分页（ORDER BY uid LIMIT 10 OFFSET 90000）");
        Db.note("为什么慢：OFFSET 不是「直接跳过去」而是「先数过去」—— 有索引也得从第 1 行数到第 90001 行。");

        try (Connection c = Db.open("w10slow4")) {
            Db.seed(c, ROWS);
            List<Step> steps = new ArrayList<>();

            String deep = "SELECT * FROM t ORDER BY uid LIMIT 10 OFFSET 90000";
            Step before = measure(c, "before", "无二级索引", deep);
            steps.add(before);

            Db.index(c, "CREATE INDEX ix_uid ON t(uid)");
            Step after = measure(c, "after", "+ix_uid", deep);
            steps.add(after);

            int[] offsets = {0, 10000, 50000};
            List<Step> depth = new ArrayList<>();
            for (int off : offsets) {
                depth.add(measure(c, "深度", "+ix_uid",
                        "SELECT * FROM t ORDER BY uid LIMIT 10 OFFSET " + off));
            }
            depth.add(after);

            Step keyset = measure(c, "对症：游标", "+ix_uid",
                    "SELECT * FROM t WHERE uid >= 900 ORDER BY uid LIMIT 10");
            steps.add(keyset);
            Step keysetGt = measure(c, "对照：严格大于", "+ix_uid",
                    "SELECT * FROM t WHERE uid > 900 ORDER BY uid LIMIT 10");
            steps.add(keysetGt);

            dumpSteps(steps);

            Db.note("找规律：同一个索引，只改 OFFSET ——");
            List<String[]> rows = new ArrayList<>();
            for (Step s : depth) {
                String off = s.sql.substring(s.sql.lastIndexOf("OFFSET ") + 7);
                rows.add(new String[]{"OFFSET " + off, s.plan.node, s.scan(), String.valueOf(s.matched), s.plan.extra()});
            }
            Db.table(new String[]{"offset", "H2 access path", "scanned", "matched", "H2 extra"}, rows);

            Db.note("读法：");
            Db.note("  1) 无索引：全表 " + before.scan() + "（还要内存排 10 万行）；加 ix_uid 后是免排序了（index sorted），");
            Db.note("     但仍扫 " + after.scan() + " 行 = OFFSET 90000 + LIMIT 10。索引省的是排序，不是 OFFSET。");
            Db.note("  2) OFFSET 0 / 10000 / 50000 / 90000 → 扫描 10 / 10010 / 50010 / 90010，OFFSET 加多少就多扫多少。");
            Db.note("  3) 对症：用上一页的边界值做游标 —— WHERE uid >= 900 ORDER BY uid LIMIT 10，扫 " + keyset.scan()
                    + " 命中 " + keyset.matched + "。");
            Db.note("     OFFSET 90000 正好落在 uid=900 那一组的开头（uid 0..899 各 100 行，共 90000 行），所以边界取 900；");
            Db.note("     真实项目里取「上一页最后一条的排序键」，这里用等价的 >= 900 演示。");
            Db.note("  4) 顺手再证一次边界现象：WHERE uid > 900 要扫 " + keysetGt.scan()
                    + " —— 比 >= 900 多 " + (Long.parseLong(keysetGt.scan()) - Long.parseLong(keyset.scan()))
                    + " 行（uid=900 那 100 行白扫）。");
            Db.note("MySQL 该看哪一列 [待验]：");
            Db.note("  Extra：有索引后应没有 Using filesort（对照无索引时有）；游标写法同；");
            Db.note("  type：OFFSET 写法通常是 index（扫整棵索引），游标写法是 range；key=ix_uid；");
            Db.note("  rows：估算值可能看不出 OFFSET 的成本 —— 要看真实扫了多少，用 EXPLAIN ANALYZE 的 actual rows");
            Db.note("       或 Handler_read_next 的增量（[待验]）。");

            return new String[]{"S4", "深分页 OFFSET 90000",
                    before.scan() + " / " + before.matched,
                    "ix_uid " + after.scan() + " / " + after.matched + " + index sorted",
                    "游标 uid >= 900 " + keyset.scan() + " / " + keyset.matched,
                    "Extra / EXPLAIN ANALYZE"};
        }
    }
}
