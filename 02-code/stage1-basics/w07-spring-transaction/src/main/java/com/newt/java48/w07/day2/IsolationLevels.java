package com.newt.java48.w07.day2;

import com.newt.java48.w07.day1.support.Db;
import com.newt.java48.w07.day2.support.Iso;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * 一个事务改到一半，另一个事务能看见多少？
 *
 * <p>Day 1 回答的是「一次调用有没有事务、滚不滚」。今天换一个方向：
 * <b>两个事务同时在跑的时候，彼此看得见对方多少东西。</b>
 * 四种隔离级别不是四档「安全程度」，而是四组不同的取舍 ——
 * 挡掉的现象越多，付的代价往往在别处（写冲突、重试、吞吐）。
 *
 * <pre>
 *   A  脏读        读到一个最终会被回滚的值
 *   B  不可重复读  同一个事务里，同一条 SQL 两次结果不一样
 *   C  幻读        同一个事务里，同一个范围前后多出了行
 *   D  丢失更新    我按旧值算出来的结果，把别人刚提交的值盖掉了
 *   E  写偏斜      两个事务各改一行，各自都合法，合起来不合法
 *   F  矩阵        四个级别 × 五种现象，全部来自上面五段的同一套探针
 * </pre>
 *
 * <p><b>结论只对 H2 2.2.224 负责。</b>同一个级别在 MySQL、PostgreSQL 上的实现机制不同
 * （锁 vs 快照），表现也会有差别 —— 比如这里 REPEATABLE_READ 能把幻读一起挡掉，
 * 那是快照的功劳，不是「可重复读」这个名字的功劳。
 */
public class IsolationLevels {

    public static void main(String[] args) throws Exception {
        banner();

        sectionA();
        sectionB();
        sectionC();
        sectionD();
        sectionE();
        sectionF();

        System.out.println();
        System.out.println("一句话：隔离级别管的不是「数据对不对」，是「你在事务里能看到多少别人正在做的事」。");
        System.out.println("档位越高，看到的东西越少，但写冲突会从「悄悄覆盖」变成「当场报错」。");
    }

    // ---------------------------------------------------------------- 开场：三个环境事实

    private static void banner() throws SQLException {
        System.out.println("IsolationLevels · 隔离级别实测（H2 内存库，两条连接模拟两个会话）");
        try (Connection c = DriverManager.getConnection(Db.URL, "sa", "")) {
            int def = c.getTransactionIsolation();
            System.out.println("  H2 版本        = " + c.getMetaData().getDatabaseProductVersion());
            System.out.println("  新连接默认级别 = " + def + " " + Iso.fullName(def)
                    + "    <- H2 默认是读已提交，和 MySQL 的默认不一样");
            c.setTransactionIsolation(Iso.RU);
            int afterSet = c.getTransactionIsolation();
            System.out.println("  设成 RU 之后读回 = " + afterSet
                    + (afterSet == Iso.RU ? "    <- 没有悄悄降级成 RC，所以下面真能造出脏读"
                                          : "    <- 被降级了，脏读造不出来"));
        }
        System.out.println("  每段的初始数据：account 两行，alice / bob 各 1000（除了写偏斜那段改成各 100）");
        System.out.println();
    }

    // ---------------------------------------------------------------- A 脏读

    private static void sectionA() throws SQLException {
        System.out.println("== A 脏读：读到别人「还没提交、而且马上要回滚」的值 ==");
        for (int level : new int[]{Iso.RU, Iso.RC}) {
            Result r = dirtyRead(level);
            System.out.println("  " + Iso.pad(Iso.shortName(level), 4) + r.detail);
        }
        System.out.println("  -> RU 读到的是 999，一个 c1 马上就用 rollback 抹掉的值。");
        System.out.println("     注意后半句：c1 回滚之后，c2 再读一次又变回 1000 ——");
        System.out.println("     脏读最坑的地方不是「读错了」，是「同一份数据在你手里自己变了」。");
        System.out.println();
    }

    /** 返回「这一次是否真的发生了脏读」，detail 是用来打印的现场。 */
    private static Result dirtyRead(int level) throws SQLException {
        Iso.reset();
        try (Connection c1 = Iso.open(Iso.RC); Connection c2 = Iso.open(level)) {
            Iso.exec(c1, "UPDATE account SET balance = 999 WHERE id = 1");
            int seen = Iso.balance(c2, 1);
            c1.rollback();
            int afterRollback = Iso.balance(c2, 1);
            return new Result(seen == 999,
                    "c1 改 999 未提交，c2 读到 " + seen
                            + "；c1 回滚后 c2 再读 = " + afterRollback
                            + (seen == 999 ? "   ← 脏读" : "   ← 读不到，安全"));
        }
    }

    // ---------------------------------------------------------------- B 不可重复读

    private static void sectionB() throws SQLException {
        System.out.println("== B 不可重复读：同一个事务里，同一条 SQL 两次结果不同 ==");
        for (int level : new int[]{Iso.RC, Iso.RR}) {
            Result r = nonRepeatableRead(level);
            System.out.println("  " + Iso.pad(Iso.shortName(level), 4) + r.detail);
        }
        System.out.println("  -> RC 下第二次读到 555：c2 只是 update 了一行并提交，c1 的事务还没结束，");
        System.out.println("     它的「读」就被换掉了。RR 下两次都是 1000，因为第一次读就定下了快照。");
        System.out.println();
    }

    private static Result nonRepeatableRead(int level) throws SQLException {
        Iso.reset();
        try (Connection c1 = Iso.open(level); Connection c2 = Iso.open(Iso.RC)) {
            int first = Iso.balance(c1, 1);
            Iso.exec(c2, "UPDATE account SET balance = 555 WHERE id = 1");
            c2.commit();
            int second = Iso.balance(c1, 1);
            return new Result(first != second,
                    "c1 第一次读 = " + first + "，c2 改成 555 并提交，c1 再读 = " + second
                            + (first != second ? "   ← 变了" : "   ← 没变"));
        }
    }

    // ---------------------------------------------------------------- C 幻读

    private static void sectionC() throws SQLException {
        System.out.println("== C 幻读：同一个范围，前后多出了行 ==");
        System.out.println("  （查的是 WHERE balance >= 100 的行数，不是 COUNT(*)：幻读是「范围里凭空多一行」，");
        System.out.println("    用全表行数也能测，但用条件范围更贴近真实业务里的列表查询）");
        for (int level : new int[]{Iso.RC, Iso.RR}) {
            Result r = phantomRead(level);
            System.out.println("  " + Iso.pad(Iso.shortName(level), 4) + r.detail);
        }
        System.out.println("  -> RC 下 2 行变 3 行；RR 下还是 2 行。");
        System.out.println("     教科书里「RR 挡不住幻读」是 MySQL 用行锁实现时的说法；");
        System.out.println("     H2 的 RR 是快照隔离，整个事务看的是同一份快照，幻读顺带一起挡了。");
        System.out.println();
    }

    private static Result phantomRead(int level) throws SQLException {
        Iso.reset();
        try (Connection c1 = Iso.open(level); Connection c2 = Iso.open(Iso.RC)) {
            int first = Iso.countPoor(c1);
            Iso.exec(c2, "INSERT INTO account VALUES (3, 'carol', 500)");
            c2.commit();
            int second = Iso.countPoor(c1);
            return new Result(first != second,
                    "c1 第一次数到 " + first + " 行，c2 插一行 id=3 并提交，c1 再数 = " + second + " 行"
                            + (first != second ? "   ← 多了" : "   ← 没多"));
        }
    }

    // ---------------------------------------------------------------- D 丢失更新

    private static void sectionD() throws SQLException {
        System.out.println("== D 丢失更新：我按旧值算出来的结果，把别人刚提交的值盖掉 ==");
        System.out.println("  （c1 先读 1000，c2 改成 555 提交，c1 用「1000 + 100」写回）");
        for (int level : new int[]{Iso.RC, Iso.RR, Iso.SER}) {
            Result r = lostUpdate(level);
            System.out.println("  " + Iso.pad(Iso.shortName(level), 4) + r.detail);
        }
        System.out.println("  -> RC 下写入成功，终点是 1100：555 这个值从来没被人看见就没了，这就是丢失更新。");
        System.out.println("     RR / SER 下 H2 当场抛 40001（Deadlock detected，事务已被回滚）——");
        System.out.println("     它挡住的代价是「你的写要能被重试」，业务代码里不加重试就是一条 500。");
        System.out.println();
    }

    private static Result lostUpdate(int level) throws SQLException {
        Iso.reset();
        String outcome;
        boolean overwritten;
        int read;
        try (Connection c1 = Iso.open(level); Connection c2 = Iso.open(Iso.RC)) {
            read = Iso.balance(c1, 1);
            Iso.exec(c2, "UPDATE account SET balance = 555 WHERE id = 1");
            c2.commit();
            try {
                Iso.exec(c1, "UPDATE account SET balance = " + (read + 100) + " WHERE id = 1");
                c1.commit();
                overwritten = true;
                outcome = "写入成功";
            } catch (SQLException e) {
                c1.rollback();
                overwritten = false;
                outcome = "写入失败 " + e.getErrorCode() + " " + oneLine(e.getMessage());
            }
        }
        int finalValue = committedBalance(1);
        return new Result(overwritten,
                "c1 读到 " + read + " → c2 提交 555 → c1 写 " + (read + 100) + "：" + outcome
                        + "；库里最终 = " + finalValue
                        + (overwritten ? "   ← 555 被覆盖" : "   ← 冲突被挡"));
    }

    // ---------------------------------------------------------------- E 写偏斜

    private static void sectionE() throws SQLException {
        System.out.println("== E 写偏斜：各改一行，各自都合法，合起来不合法 ==");
        System.out.println("  规则：账户总余额不许小于 0。两行各 100（总 200），两个事务各自读到 200，");
        System.out.println("  各自判断「扣 150 之后还剩 50，合法」，然后各扣一行 —— 最终总额 -100。");
        for (int level : Iso.ALL) {
            Result r = writeSkew(level);
            System.out.println("  " + Iso.pad(Iso.shortName(level), 4) + r.detail);
        }
        System.out.println("  -> 四个级别全都没挡住，包括 SERIALIZABLE。");
        System.out.println("     H2 2.2.224 的 SERIALIZABLE 是「快照 + 写写冲突检测」：两个事务写的是不同行，");
        System.out.println("     检测不到冲突，就都放行。写偏斜只能靠 SELECT ... FOR UPDATE 或应用层加锁，");
        System.out.println("     所以「把隔离级别调到最高就万事大吉」这句话是错的。");
        System.out.println();
    }

    private static Result writeSkew(int level) throws SQLException {
        Iso.resetTo(100, 100);
        try (Connection c1 = Iso.open(level); Connection c2 = Iso.open(level)) {
            int s1 = Iso.sumBalance(c1);
            int s2 = Iso.sumBalance(c2);
            Iso.exec(c1, "UPDATE account SET balance = balance - 150 WHERE id = 1");
            c1.commit();
            Iso.exec(c2, "UPDATE account SET balance = balance - 150 WHERE id = 2");
            c2.commit();
            int finalSum = committedSum();
            return new Result(finalSum < 0,
                    "c1 读到总额 " + s1 + "、c2 读到总额 " + s2 + "，各扣 150，最终总额 = " + finalSum
                            + (finalSum < 0 ? "   ← 约束被破坏，没人报错" : "   ← 被挡住了"));
        } catch (SQLException e) {
            return new Result(false,
                    "有事务被拒绝 " + e.getErrorCode() + " " + oneLine(e.getMessage()) + "，最终总额 = " + committedSum());
        }
    }

    // ---------------------------------------------------------------- F 矩阵

    private static void sectionF() throws SQLException {
        System.out.println("== F 矩阵：四个级别 × 五种现象（同一套探针，跑一遍填一格）==");
        String[] names = {"脏读", "不可重复读", "幻读", "丢失更新", "写偏斜"};
        System.out.println("  " + Iso.pad("现象", 14) + Iso.pad("RU", 8) + Iso.pad("RC", 8) + Iso.pad("RR", 8) + "SER");
        for (int row = 0; row < names.length; row++) {
            StringBuilder line = new StringBuilder("  " + Iso.pad(names[row], 14));
            for (int level : Iso.ALL) {
                line.append(Iso.pad(probe(row, level) ? "发生" : "挡住", 8));
            }
            System.out.println(line);
        }
        System.out.println("  -> 这张表是跑出来的，不是查文档抄的；换一个库、换一个版本，");
        System.out.println("     至少 REPEATABLE_READ 那一列会变（MySQL 的 RR 靠间隙锁，H2 靠快照）。");
    }

    private static boolean probe(int row, int level) throws SQLException {
        return switch (row) {
            case 0 -> dirtyRead(level).happened();
            case 1 -> nonRepeatableRead(level).happened();
            case 2 -> phantomRead(level).happened();
            case 3 -> lostUpdate(level).happened();
            case 4 -> writeSkew(level).happened();
            default -> throw new IllegalArgumentException("row=" + row);
        };
    }

    // ---------------------------------------------------------------- 工具

    private record Result(boolean happened, String detail) {
    }

    /** 旁观者视角：新开一条 autocommit 的连接，只看得到已提交的值。 */
    private static int committedBalance(int id) {
        try (Connection c = DriverManager.getConnection(Db.URL, "sa", "");
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT balance FROM account WHERE id = " + id)) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    private static int committedSum() {
        try (Connection c = DriverManager.getConnection(Db.URL, "sa", "");
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT SUM(balance) FROM account")) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String oneLine(String s) {
        if (s == null) {
            return "";
        }
        String out = s.replace('\n', ' ').replace('\r', ' ');
        int cut = out.indexOf(" Details:");
        return cut > 0 ? out.substring(0, cut) : out;
    }
}
