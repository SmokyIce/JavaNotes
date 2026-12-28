package com.newt.java48.w11.day2;

import com.newt.java48.w11.support.Db;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * W11 Day 2 · 行锁 / 间隙锁：H2 2.2.224 上能验到哪一层。
 *
 * <p>Day 1 已经知道「写不阻塞快照读、只挡写同一行与当前读」。今天把「锁住的范围」拆细：
 * <pre>
 *   A  行锁锁的是行，不是列：同一行改另一个字段也要排队
 *   B  有没有间隙锁：范围当前读 / 范围写未提交时，别人往范围里 INSERT 新行能不能过
 *   C  同一个主键的 INSERT 并发：等锁还是唯一冲突？前一个回滚 / 提交两条路
 *   D  真正的互等死锁：40001 Deadlock detected 与 Day 1 的「假死锁」怎么区分
 * </pre>
 *
 * <p><b>口径：H2 2.2.224 内存库实测；</b>InnoDB 的行锁挂在索引记录上、RR 下范围当前读加 next-key lock（记录锁 + 间隙锁）、
 * 死锁报 1213 —— 这些全部 [待验]，写进 w11 的 mysql-verify.sql，不拿 H2 的锁文案往 MySQL 推。
 */
public class LockScope {

    private static final int RC = Connection.TRANSACTION_READ_COMMITTED;

    public static void main(String[] args) throws Exception {
        try (Connection meta = Db.open("w11lock_meta")) {
            Db.note("W11 Day 2 · 行锁 / 间隙锁：H2 上到底能验到哪一层（H2 "
                    + meta.getMetaData().getDatabaseProductVersion() + " 内存库；每段一个独立库）");
            Db.note("底座：account(id 主键, owner, balance, CHECK balance >= 0)，alice=1000 / bob=1000；等锁超时统一 SET LOCK_TIMEOUT 500");
            Db.note("口径：H2 2.2.224 实测；InnoDB 的行锁 / 间隙锁 / Next-Key Lock / 1213 —— 全部 [待验]");
        }

        rowNotColumn();
        noGapLock();
        insertSameKey();
        realDeadlock();
        summary();
    }

    // ------------------------------------------------------------------
    // A · 行锁锁行，不锁列
    // ------------------------------------------------------------------

    private static void rowNotColumn() throws SQLException {
        Db.title("A 行锁锁的是「行」不是「列」：c1 改 id1 的 balance，c2 改 id1 的 owner 也要等");
        String db = "w11lock_a";
        try (Connection setup = Db.open(db)) {
            Db.seedAccount(setup);
        }

        String otherColumn;
        String otherRow;
        int id1AfterRollback;
        String ownerAfterRollback;
        try (Connection c1 = Db.open(db, RC)) {
            c1.setAutoCommit(false);
            Db.exec(c1, "UPDATE account SET balance = 777 WHERE id = 1");

            otherColumn = attempt(db, "UPDATE account SET owner = 'alice2' WHERE id = 1");
            otherRow = attempt(db, "UPDATE account SET balance = 666 WHERE id = 2");

            c1.rollback();
            try (Connection watch = Db.open(db, RC)) {
                id1AfterRollback = Db.int1(watch, "SELECT balance FROM account WHERE id = 1");
                ownerAfterRollback = str(watch, "SELECT owner FROM account WHERE id = 1");
            }
        }

        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"c1 改 id1.balance=777，未提交", "-"});
        rows.add(new String[]{"c2 改 id1.owner（同一行、另一列）", otherColumn});
        rows.add(new String[]{"c2 改 id2.balance=666（另一行）", otherRow});
        rows.add(new String[]{"c1 回滚后读 id1", "balance=" + id1AfterRollback + "，owner=" + ownerAfterRollback});
        Db.table(new String[]{"动作", "结果"}, rows);

        Db.note("读法：锁跟着「行」走，不跟着列走 —— 同一行改哪个字段都排队（50200 等锁超时）；另一行照常改。");
        Db.note("      H2 的锁是挂在行上的；InnoDB 的行锁是加在索引记录上的（同一行不同索引的锁情况更细）[待验]。");
    }

    // ------------------------------------------------------------------
    // B · 没有间隙锁
    // ------------------------------------------------------------------

    private static void noGapLock() throws SQLException {
        Db.title("B 间隙锁？H2 的范围锁只锁「当时命中的现有行」，别人往同一范围 INSERT 新行没人挡");
        String[] forUpdate = rangeProbe("w11lock_b1", true);
        String[] rangeUpdate = rangeProbe("w11lock_b2", false);

        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"范围当前读 WHERE balance >= 100 FOR UPDATE", forUpdate[0], forUpdate[1]});
        rows.add(new String[]{"范围写 UPDATE balance = balance + 10（全部行）", rangeUpdate[0], rangeUpdate[1]});
        Db.table(new String[]{"c1 的范围锁写法（未提交）", "c2 INSERT id=3（balance=500，落在范围内）", "c2 改范围内已有的 id2"}, rows);

        Db.note("读法：");
        Db.note("  1) 两种范围锁都把「当时命中的已有两行」锁住（改 id2 报 50200），但新插的 id=3=500 落在同一范围里却没人挡 —— H2 没有间隙锁。");
        Db.note("  2) 没有锁挡住的新行，对 c1 来说只在本事务里看不见（快照），不会报错；c2 提交后 c1 的快照也仍看不到它。");
        Db.note("  3) MySQL InnoDB 的 RR 下，范围当前读 / 范围写会给区间加 next-key lock（记录锁 + 间隙锁），");
        Db.note("     别的事务往这个间隙里 INSERT 会被挡住等锁；RC 下基本不加间隙锁 —— 这两条都 [待验]。");
    }

    /**
     * 在一套新库上跑一种范围锁：c1 锁住 balance >= 100 的范围，c2 试插新行、另开连接试改已有行。
     * 返回 [INSERT 结果, 改 id2 结果]。
     */
    private static String[] rangeProbe(String db, boolean forUpdate) throws SQLException {
        try (Connection setup = Db.open(db)) {
            Db.seedAccount(setup);
        }
        String insert;
        String update;
        try (Connection c1 = Db.open(db, RC)) {
            c1.setAutoCommit(false);
            if (forUpdate) {
                // 用 count 把结果集读完，确保每一条命中行都真的上了锁
                Db.count(c1, "SELECT * FROM account WHERE balance >= 100 FOR UPDATE");
            } else {
                Db.exec(c1, "UPDATE account SET balance = balance + 10");
            }
            insert = attempt(db, "INSERT INTO account VALUES (3, 'carol', 500)");
            update = attempt(db, "UPDATE account SET balance = 666 WHERE id = 2");
            c1.rollback();
        }
        return new String[]{insert, update};
    }

    // ------------------------------------------------------------------
    // C · 同主键 INSERT
    // ------------------------------------------------------------------

    private static void insertSameKey() throws SQLException {
        Db.title("C 同一个主键的 INSERT 并发：等锁，不是唯一冲突；前一个回滚就过，前一个提交才 23505");
        String waiting;
        String otherKey;
        String afterRollback;
        String ownerAfterRollback;

        // 场景一：前一个未提交 → 后一个等锁；前一个回滚 → 后一个成功
        String db = "w11lock_c1";
        try (Connection setup = Db.open(db)) {
            Db.seedAccount(setup);
        }
        try (Connection c1 = Db.open(db, RC)) {
            c1.setAutoCommit(false);
            Db.exec(c1, "INSERT INTO account VALUES (5, 'eve', 500)");
            waiting = attempt(db, "INSERT INTO account VALUES (5, 'eve2', 600)");
            otherKey = attempt(db, "INSERT INTO account VALUES (6, 'frank', 600)");
            c1.rollback();
            afterRollback = attempt(db, "INSERT INTO account VALUES (5, 'eve2', 600)");
            try (Connection watch = Db.open(db, RC)) {
                ownerAfterRollback = str(watch, "SELECT owner FROM account WHERE id = 5");
            }
        }

        // 场景二：前一个已提交 → 后一个才撞唯一冲突
        String afterCommit;
        String db2 = "w11lock_c2";
        try (Connection setup = Db.open(db2)) {
            Db.seedAccount(setup);
        }
        try (Connection c1 = Db.open(db2, RC)) {
            c1.setAutoCommit(false);
            Db.exec(c1, "INSERT INTO account VALUES (5, 'eve', 500)");
            c1.commit();
            afterCommit = attempt(db2, "INSERT INTO account VALUES (5, 'eve2', 600)");
        }

        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"c1 INSERT id=5 未提交；c2 INSERT id=5（同主键）", waiting});
        rows.add(new String[]{"c2 INSERT id=6（另一主键）", otherKey});
        rows.add(new String[]{"c1 ROLLBACK 后 c4 再 INSERT id=5", afterRollback + "，owner=" + ownerAfterRollback});
        rows.add(new String[]{"另一组：c1 INSERT id=5 并提交；c2 INSERT id=5", afterCommit});
        Db.table(new String[]{"动作", "结果"}, rows);

        Db.note("读法：");
        Db.note("  1) 前一个同主键的插入还没提交时，第二个 INSERT 是排队等锁（50200），不是 23505 —— 数据库还不知道 5 号最后留不留。");
        Db.note("  2) 前一个回滚 → 第二个直接成功（id=5 落库、owner=eve2）；前一个提交了 → 第二个才撞 23505 唯一冲突。");
        Db.note("  3) H2 的等锁文案里 {0} 是占位符没填表名（不是读数），只按错误码 50200 记。");
        Db.note("     MySQL InnoDB 上并发插同主键会撞「重复键等待」的锁（S 锁），前一个提交后报 1062 [待验]。");
    }

    // ------------------------------------------------------------------
    // D · 真正的互等死锁
    // ------------------------------------------------------------------

    private static void realDeadlock() throws Exception {
        Db.title("D 真互等才 Deadlock：c1 持 id1 要 id2、c2 持 id2 要 id1；对照 Day 1 D 的单写者 40001");
        String db = "w11lock_d";
        try (Connection setup = Db.open(db)) {
            Db.seedAccount(setup);
        }

        String firstResult;
        String secondResult;
        int finalId1;
        int finalId2;
        try (Connection c1 = Db.open(db, RC); Connection c2 = Db.open(db, RC)) {
            c1.setAutoCommit(false);
            c2.setAutoCommit(false);
            Db.exec(c1, "SET LOCK_TIMEOUT 3000");
            Db.exec(c2, "SET LOCK_TIMEOUT 3000");
            Db.exec(c1, "UPDATE account SET balance = 700 WHERE id = 1");
            Db.exec(c2, "UPDATE account SET balance = 800 WHERE id = 2");

            String[] out = new String[2];
            Thread t1 = new Thread(() -> out[0] = attemptOn(c1, "UPDATE account SET balance = 701 WHERE id = 2"));
            Thread t2 = new Thread(() -> out[1] = attemptOn(c2, "UPDATE account SET balance = 801 WHERE id = 1"));
            t1.start();
            Thread.sleep(200);      // 让 t1 先排上队；后发起的 t2 撞上环 → 被判死锁回滚
            t2.start();
            t1.join(8000);
            t2.join(8000);
            firstResult = out[0];
            secondResult = out[1];

            c1.commit();
            try {
                c2.rollback();
            } catch (SQLException ignore) {
                // t2 已被 H2 整体回滚，这里再 rollback 只是兜底
            }
            try (Connection watch = Db.open(db, RC)) {
                finalId1 = Db.int1(watch, "SELECT balance FROM account WHERE id = 1");
                finalId2 = Db.int1(watch, "SELECT balance FROM account WHERE id = 2");
            }
        }

        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"c1 改 id1=700（未提交） / c2 改 id2=800（未提交）", "各锁一行，互不相干"});
        rows.add(new String[]{"c1 线程再改 id2=701（先发起，排在 c2 后面等锁）", firstResult});
        rows.add(new String[]{"c2 线程再改 id1=801（后发起，撞上环）", secondResult});
        rows.add(new String[]{"c1 提交后读 id1 / id2", finalId1 + " / " + finalId2 + "（c2 先改的 800 跟着它整笔回滚没了）"});
        Db.table(new String[]{"步骤", "结果"}, rows);

        Db.note("读法：");
        Db.note("  1) 这是真正的互等死锁：c1 等 c2 手里的 id2 锁，c2 等 c1 手里的 id1 锁 —— 环一出现，H2 把后发起的那条判死锁，");
        Db.note("     整笔事务回滚（它先前写的 id2=800 也一起撤销），另一个的等待随即放行。");
        Db.note("  2) 对照 Day 1 D：那里只有一个写者、没有互等，40001 + Deadlock detected 是快照写冲突复用了同一套码和文案。");
        Db.note("     同样两个词，两种意思 —— 看有几个写者、谁在等谁，别只看码。");
        Db.note("  3) 本次被回滚的是后发起的 c2，这是 H2 的判法，不是通用规律；MySQL 报 1213 Deadlock found，");
        Db.note("     回滚的是 undo 量小的那条事务，还会在 SHOW ENGINE INNODB STATUS 的 LATEST DETECTED DEADLOCK 留记录 [待验]。");
    }

    // ------------------------------------------------------------------
    // 总账
    // ------------------------------------------------------------------

    private static void summary() {
        Db.title("总账 · 行锁 / 间隙锁在 H2 上能验到哪一层");
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"行锁粒度", "行级：同一行改另一个字段也挡（50200）；另一行照常改", "索引记录上的行锁 [待验]"});
        rows.add(new String[]{"间隙锁", "没有：范围当前读 / 范围写都挡不住 INSERT 新行（新行只在本事务快照外）", "RR 范围当前读加 next-key lock 挡插入 [待验]"});
        rows.add(new String[]{"同主键 INSERT", "前一个未提交 → 等锁 50200；前一个回滚 → 成功；前一个提交 → 23505", "重复键检查等 S 锁；提交后 1062 [待验]"});
        rows.add(new String[]{"互等死锁", "40001 Deadlock detected，整笔回滚一条；单写者的 40001 是快照写冲突（Day 1 D）", "1213，回滚 undo 量小的一条；INNODB STATUS 有记录 [待验]"});
        Db.table(new String[]{"问题", "H2 2.2.224 实测", "MySQL InnoDB [待验]"}, rows);
        Db.note("口径：H2 只验到「行级锁 + 等锁超时 + 互等检测」这一层；没有间隙锁、报错文案和 40001 的复用都别往 MySQL 推。");
        Db.note("InnoDB 的行锁 / 间隙锁 / 死锁选择规则全部写进 w11 的 mysql-verify.sql（两会话步骤 + 预期），等账号到位补跑。");
    }

    // ------------------------------------------------------------------
    // 小工具
    // ------------------------------------------------------------------

    /** 用一条新连接试一条写：成功提交返回「成功」，失败回滚返回错误码 + 首行文案；统一 LOCK_TIMEOUT 500ms。 */
    private static String attempt(String db, String sql) throws SQLException {
        try (Connection c = Db.open(db, RC)) {
            c.setAutoCommit(false);
            Db.exec(c, "SET LOCK_TIMEOUT 500");
            return attemptOn(c, sql);
        }
    }

    /** 在已有连接上执行一条写，成功提交、失败回滚（连接由调用方管）。 */
    private static String attemptOn(Connection c, String sql) {
        try {
            Db.exec(c, sql);
            c.commit();
            return "成功";
        } catch (SQLException e) {
            try {
                c.rollback();
            } catch (SQLException ignore) {
                // 已被数据库整体回滚的情况
            }
            return "失败 " + e.getErrorCode() + " " + shortMsg(e);
        }
    }

    private static String str(Connection c, String sql) throws SQLException {
        try (var s = c.createStatement(); var r = s.executeQuery(sql)) {
            return r.next() ? r.getString(1) : null;
        }
    }

    /** 把异常压成一小段：截在 Details / SQL statement 之前。 */
    private static String shortMsg(SQLException e) {
        String m = e.getMessage() == null ? "" : e.getMessage();
        int cut = m.indexOf(" Details:");
        if (cut > 0) {
            m = m.substring(0, cut);
        }
        int cut2 = m.indexOf("; SQL statement:");
        if (cut2 > 0) {
            m = m.substring(0, cut2);
        }
        return m.replace('\n', ' ').replace('\r', ' ').trim();
    }
}
