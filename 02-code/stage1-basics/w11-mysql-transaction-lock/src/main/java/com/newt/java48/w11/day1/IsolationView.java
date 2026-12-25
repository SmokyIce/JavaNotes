package com.newt.java48.w11.day1;

import com.newt.java48.w11.support.Db;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * W11 Day 1 · 四个隔离级别 × 三种读现象（W11 角度重做一遍）。
 *
 * <p>W07 Day 2 已经量过一版；这一周换到数据库这一侧，三个现象都回到最原始的问法：
 * <ul>
 *   <li>脏读：写的人还没提交（而且马上回滚），读的人能不能读到那个值？</li>
 *   <li>不可重复读：同一个事务里，别人改了并提交，同一条 SELECT 两次结果一样吗？</li>
 *   <li>幻读：同一个范围，别人插了一行并提交，范围里的行数变不变？</li>
 * </ul>
 *
 * <p>做法：每个「级别 × 现象」一组独立内存库（w11iso_A_RU 这种命名），
 * 写者固定用 RC + autocommit=false，读连接按待测级别打开并关自动提交。
 * 初始数据：account 两行 alice=1000 / bob=1000。
 *
 * <p><b>口径：结果只对 H2 2.2.224 负责。</b>H2 的 RR 与 SER 都是快照实现，
 * 所以连幻读一起挡住；MySQL 8.0 的 RR 靠 Next-Key Lock（间隙锁）挡幻读，
 * 具体到哪种写法挡不挡得住，要等账号在 MySQL 上重跑 [待验]。
 */
public class IsolationView {

    private static final int RU = Connection.TRANSACTION_READ_UNCOMMITTED;
    private static final int RC = Connection.TRANSACTION_READ_COMMITTED;
    private static final int RR = Connection.TRANSACTION_REPEATABLE_READ;
    private static final int SER = Connection.TRANSACTION_SERIALIZABLE;

    private static final int[] LEVELS = {RU, RC, RR, SER};
    private static final String[] NAMES = {"RU", "RC", "RR", "SER"};

    public static void main(String[] args) throws Exception {
        try (Connection meta = Db.open("w11iso_meta")) {
            int def = meta.getTransactionIsolation();
            meta.setTransactionIsolation(RU);
            int ruBack = meta.getTransactionIsolation();

            Db.note("W11 Day 1 · 四个隔离级别 × 脏读 / 不可重复读 / 幻读（H2 "
                    + meta.getMetaData().getDatabaseProductVersion() + " 内存库，每个「级别×现象」一个独立库）");
            Db.note("底座：account 两行 alice=1000 / bob=1000；写者固定 RC + autocommit=false，读连接按待测级别打开");
            Db.note("环境读数：新连接默认级别 = " + def + "（RC）；setTransactionIsolation(RU) 后读回 = " + ruBack
                    + (ruBack == RU ? "（没被降级，脏读才造得出来）" : "（被降级了）"));
            Db.note("口径：H2 2.2.224 实测（SQL 事务这一层，不涉及 Spring）；MySQL 的机制与默认级别不同，全部 [待验]");
        }

        // 三个现象各跑四个级别，结果留着填矩阵（同一组读数，不重跑）
        Result[] dirty = new Result[4];
        Result[] nonRepeat = new Result[4];
        Result[] phantom = new Result[4];
        for (int i = 0; i < 4; i++) {
            dirty[i] = dirtyRead("w11iso_A_" + NAMES[i], LEVELS[i]);
            nonRepeat[i] = nonRepeatableRead("w11iso_B_" + NAMES[i], LEVELS[i]);
            phantom[i] = phantomRead("w11iso_C_" + NAMES[i], LEVELS[i]);
        }

        sectionA(dirty);
        sectionB(nonRepeat);
        sectionC(phantom);
        matrix(dirty, nonRepeat, phantom);
    }

    // ------------------------------------------------------------------
    // A · 脏读
    // ------------------------------------------------------------------

    private static Result dirtyRead(String db, int level) throws SQLException {
        try (Connection setup = Db.open(db)) {
            Db.seedAccount(setup);
        }
        try (Connection writer = Db.open(db, RC); Connection reader = Db.open(db, level)) {
            writer.setAutoCommit(false);
            reader.setAutoCommit(false);
            Db.exec(writer, "UPDATE account SET balance = 999 WHERE id = 1");
            int seen = Db.int1(reader, "SELECT balance FROM account WHERE id = 1");
            writer.rollback();
            int afterRollback = Db.int1(reader, "SELECT balance FROM account WHERE id = 1");
            reader.commit();
            return new Result(seen == 999,
                    "未提交时读到 " + seen,
                    "写者回滚后再读 = " + afterRollback,
                    seen == 999 ? "发生（读到 999，随后又变回 " + afterRollback + "）" : "挡住（读到 1000）");
        }
    }

    private static void sectionA(Result[] results) {
        Db.title("A 脏读：写者改 999 未提交、马上 ROLLBACK，读的人能读到 999 吗？");
        List<String[]> rows = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            rows.add(new String[]{NAMES[i], results[i].detail1(), results[i].detail2(), results[i].verdict()});
        }
        Db.table(new String[]{"级别", "写者未提交时读 id1", "写者回滚后再读 id1", "结论"}, rows);
        Db.note("读法：RU 读到 999 —— 一个写者马上要抹掉的值；写者一 rollback，同一个读者再读又变回 1000。");
        Db.note("     RC 起都只读到 1000：未提交的写入对别人不可见。脏读挡不挡，是 RC 与 RU 的分界线。");
    }

    // ------------------------------------------------------------------
    // B · 不可重复读
    // ------------------------------------------------------------------

    private static Result nonRepeatableRead(String db, int level) throws SQLException {
        try (Connection setup = Db.open(db)) {
            Db.seedAccount(setup);
        }
        try (Connection reader = Db.open(db, level); Connection writer = Db.open(db, RC)) {
            reader.setAutoCommit(false);
            int first = Db.int1(reader, "SELECT balance FROM account WHERE id = 1");
            Db.exec(writer, "UPDATE account SET balance = 555 WHERE id = 1");
            int second = Db.int1(reader, "SELECT balance FROM account WHERE id = 1");
            reader.commit();
            return new Result(first != second,
                    "第一次读 = " + first,
                    "写者改 555 提交后再读 = " + second,
                    first != second ? "发生（" + first + " → " + second + "）" : "挡住（两次都是 " + first + "）");
        }
    }

    private static void sectionB(Result[] results) {
        Db.title("B 不可重复读：同一个事务里，别人改 555 并提交，同一条 SELECT 两次一样吗？");
        List<String[]> rows = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            rows.add(new String[]{NAMES[i], results[i].detail1(), results[i].detail2(), results[i].verdict()});
        }
        Db.table(new String[]{"级别", "第一次 SELECT id1", "别人提交 555 后第二次", "结论"}, rows);
        Db.note("读法：RU 和 RC 第二次读到 555 —— 同一个事务里，同一条 SQL 给了两个答案；");
        Db.note("     RR 与 SER 两次都是 1000：事务一开始（第一条读）就把快照定住了，后面别人怎么提交都不变。");
    }

    // ------------------------------------------------------------------
    // C · 幻读
    // ------------------------------------------------------------------

    private static Result phantomRead(String db, int level) throws SQLException {
        try (Connection setup = Db.open(db)) {
            Db.seedAccount(setup);
        }
        try (Connection reader = Db.open(db, level); Connection writer = Db.open(db, RC)) {
            reader.setAutoCommit(false);
            int first = Db.count(reader, "SELECT id FROM account WHERE balance >= 100");
            Db.exec(writer, "INSERT INTO account VALUES (3, 'carol', 500)");
            int second = Db.count(reader, "SELECT id FROM account WHERE balance >= 100");
            reader.commit();
            return new Result(first != second,
                    "第一次数到 " + first + " 行",
                    "别人插入 id=3（500）提交后再数 = " + second + " 行",
                    first != second ? "发生（" + first + " 行 → " + second + " 行）" : "挡住（两次都是 " + first + " 行）");
        }
    }

    private static void sectionC(Result[] results) {
        Db.title("C 幻读：同一个范围 balance >= 100，别人插一行并提交，行数变不变？");
        List<String[]> rows = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            rows.add(new String[]{NAMES[i], results[i].detail1(), results[i].detail2(), results[i].verdict()});
        }
        Db.table(new String[]{"级别", "第一次 count(范围)", "别人插入并提交后再数", "结论"}, rows);
        Db.note("读法：RU 与 RC 数到 2 → 3 行；RR 与 SER 两次都是 2 行。");
        Db.note("     H2 的 RR 是快照实现，整个事务看同一份数据，幻读顺带一起挡了；");
        Db.note("     MySQL 的 RR 靠间隙锁（Next-Key Lock）挡幻读，机制完全不同，H2 这张表不能搬去 MySQL [待验]。");
    }

    // ------------------------------------------------------------------
    // D · 汇总矩阵
    // ------------------------------------------------------------------

    private static void matrix(Result[] dirty, Result[] nonRepeat, Result[] phantom) {
        Db.title("D 汇总矩阵：4 个级别 × 3 种现象（由上面同一组探针填出）");
        List<String[]> rows = new ArrayList<>();
        rows.add(row("脏读", dirty));
        rows.add(row("不可重复读", nonRepeat));
        rows.add(row("幻读", phantom));
        Db.table(new String[]{"现象", "RU", "RC", "RR", "SER"}, rows);
        Db.note("这张表是跑出来的，不是查文档抄的：每格「发生 / 挡住」都来自上面 A/B/C 的实测读数。");
        Db.note("H2 2.2.224：RC 挡脏读、不挡不可重复读与幻读；RR / SER 三样全挡（快照实现）。");
        Db.note("对照：MySQL 8.0 InnoDB 默认 RR，RR 下拉事务快照 + 间隙锁，表现与 H2 不同 —— 换库、换版本都要重新出数 [待验]。");
    }

    private static String[] row(String name, Result[] results) {
        String[] cells = new String[5];
        cells[0] = name;
        for (int i = 0; i < 4; i++) {
            cells[i + 1] = results[i].happened() ? "发生" : "挡住";
        }
        return cells;
    }

    private record Result(boolean happened, String detail1, String detail2, String verdict) {
    }
}
