package com.newt.java48.w09.day1;

import com.newt.java48.w09.support.Db;
import com.newt.java48.w09.support.Plan;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;

/**
 * 最左前缀：复合索引 (a,b,cc) 到底能用上几列。
 *
 * <p>教科书的说法是「必须从最左开始、不能跳」。实测更准确的说法是：
 * <b>能用到「从最左开始、连续的那一段」</b>。跳过的列不报错，只是它和它之后的列
 * 都退化成「扫出来之后逐行过滤」，扫的行数不会因为多写一个条件而变少。
 *
 * <p>数据设计：a 每个值 1000 行、b 与 a 无关、cc 与 a/b 都无关，
 * 所以 a → a+b → a+b+cc 三档的扫描数应当各差一个数量级。
 */
public class LeftPrefix {

    public static void main(String[] args) throws Exception {
        try (Connection c = Db.open("w09prefix")) {
            Db.seed(c, 100_000);
            Db.index(c, "CREATE INDEX ix_abc ON t(a,b,cc)");
            System.out.println("表 t：100000 行，复合索引 ix_abc(a,b,cc)");

            String[][] cases = {
                    {"a=? b=? cc=?", "SELECT * FROM t WHERE a = 1 AND b = 1 AND cc = 1"},
                    {"a=? b=?", "SELECT * FROM t WHERE a = 1 AND b = 1"},
                    {"a=? only", "SELECT * FROM t WHERE a = 1"},
                    {"a=? cc=? (skip b)", "SELECT * FROM t WHERE a = 1 AND cc = 1"},
                    {"b=? only", "SELECT * FROM t WHERE b = 1"},
                    {"cc=? only", "SELECT * FROM t WHERE cc = 1"},
                    {"b=? a=? (倒着写)", "SELECT * FROM t WHERE b = 1 AND a = 1"},
            };

            List<String[]> rows = new ArrayList<>();
            for (String[] cs : cases) {
                Plan p = Db.explain(c, cs[1]);
                rows.add(new String[]{cs[0], p.node, p.scanText(), String.valueOf(Db.rows(c, cs[1])), ""});
            }

            Db.title("(a,b,cc) 上的七种 WHERE");
            Db.table(rows);

            Db.title("怎么读这张表");
            Db.note("1) 全三列：扫 2 行 —— 三列都参与了定位，一步到位（2 = 命中 1 行 + 末尾探一下）。");
            Db.note("2) a+b：扫约 100 行 —— 比只用 a 少一个数量级，比三列多一个数量级。");
            Db.note("3) 只用 a：扫 1001 行 —— 索引能用，但只能定位到「a=1 那一整段」。");
            Db.note("4) 跳过 b 只写 a 和 cc：扫描数跟「只用 a」一模一样 —— 这就是最左前缀的真相。");
            Db.note("   cc 不是「失效」，是「没帮上忙」：它只能在 a 那 1000 行扫出来之后逐行比。");
            Db.note("5) 只用 b 或只用 cc：tableScan —— 起点不在最左，索引顺序完全对不上，用不了。");
            Db.note("6) 把 b 写在 a 前面：结果和 a+b 完全一样 —— WHERE 里的书写顺序无关，");
            Db.note("   起作用的是索引定义的列顺序，不是 SQL 里谁先写。");

            Db.title("所以「最左前缀」该怎么说");
            Db.note("不是「必须从第一列开始、按顺序一个不落」，而是：");
            Db.note("索引能定位的范围 = 从最左列起、连续相等的那一段；");
            Db.note("这段之后的所有列（包括被跳过的列）都只能事后过滤，不会减少扫描行数。");
            Db.note("这也解释了为什么 `(a,b,cc)` 建了索引、`WHERE b=?` 还是全表 —— 索引是「按 a 排序，");
            Db.note("a 相同再按 b」的，起点都找不到，后面那套顺序自然无从谈起。");
        }
    }
}
