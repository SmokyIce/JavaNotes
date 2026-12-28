package com.newt.java48.w11.day3;

import com.newt.java48.w11.support.Db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * W11 Day 3 · 封板自检：把 Day 1 / Day 2 的结论写成 22 条断言。
 *
 * <p>做法照 W05~W10：先写期望值，再让程序指出哪一条不成立。任一条不成立就 {@code exit=1}；
 * 换 H2 小版本时回归是自动的。
 *
 * <p>五段：
 * <ol>
 *   <li><b>S1 ACID 四个读数（4 条）</b> —— 回滚 2 写→0 留 / 约束 23513·23505 / 未提交不可见 / 换连接仍在；</li>
 *   <li><b>S2 四级别 × 三现象（5 条）</b> —— 默认级别 RC、RU 不被降级；脏读 / 不可重复读 / 幻读逐级；汇总矩阵；</li>
 *   <li><b>S3 MVCC 四追问（4 条）</b> —— 两版本并存 / 写不阻塞读只挡写与当前读 / 首读定快照 / 丢失更新；</li>
 *   <li><b>S4 MVCC 再深一层（5 条）</b> —— 三个视角 / RR 当前读撞快照 40001 / RC 对照 / 写冲突按行 / 第一条 SQL 定快照；</li>
 *   <li><b>S5 H2 锁口径（4 条）</b> —— 锁行不锁列 / 没有间隙锁 / 同主键插入先等锁后判唯一 / 真互等死锁。</li>
 * </ol>
 *
 * <p><b>断言里不写会抖的值</b>：不钉异常 message 全文（H2 文案带 {@code {0}} 占位符与自动约束名），
 * 只钉错误码；死锁段不钉「谁被回滚」，只断言一条成功、一条 40001。
 * <b>口径</b>：全部是 H2 2.2.224 实测；InnoDB 的行锁 / 间隙锁 / 1213 / 1062 / 1205 一条都不进断言，仍是 {@code [待验]}。
 */
public class BoardCheck {

    private static final int RU = Connection.TRANSACTION_READ_UNCOMMITTED;
    private static final int RC = Connection.TRANSACTION_READ_COMMITTED;
    private static final int RR = Connection.TRANSACTION_REPEATABLE_READ;
    private static final int SER = Connection.TRANSACTION_SERIALIZABLE;

    private static final String[] NAMES = {"RU", "RC", "RR", "SER"};
    private static final int[] LEVELS = {RU, RC, RR, SER};

    private static final List<String> RESULTS = new ArrayList<>();
    private static int failed;

    public static void main(String[] args) throws Exception {
        System.out.println("W11 封板自检 · H2 2.2.224（lib/ 只有这一个 jar）/ JDK " + System.getProperty("java.version"));
        System.out.println("22 条断言：ACID 4 / 四级别 × 三现象 5 / MVCC 四追问 4 / MVCC 再深一层 5 / H2 锁口径 4");
        System.out.println("口径：全部是 H2 2.2.224 内存库实测；行锁 / 间隙锁 / InnoDB 的 1213 / 1062 / 1205 仍是 [待验]，不进断言");
        System.out.println();

        s1Acid();
        s2Isolation();
        s3MvccDay1();
        s4MvccDeeper();
        s5LockScope();
        board();

        if (failed > 0) {
            System.out.println();
            System.out.println("封板失败：" + failed + " 条断言不成立 —— 先别把状态改成 🟩。");
            System.exit(1);
        }
    }

    // ================================================================== S1 ACID（Day 1）

    static void s1Acid() throws Exception {
        head("S1 ACID 四个读数 · 回滚 2 写→0 留 / 约束 23513·23505 / 未提交不可见 / 换连接仍在");

        // S1-1 原子性
        String db = "w11board_s1a";
        seed(db);
        int ownA, ownB, wA, wB, rbA, rbB, wrbA, wrbB;
        try (Connection c1 = Db.open(db, RC); Connection w = Db.open(db, RC)) {
            c1.setAutoCommit(false);
            Db.exec(c1, "UPDATE account SET balance = 700 WHERE id = 1");
            Db.exec(c1, "UPDATE account SET balance = 900 WHERE id = 2");
            ownA = bal(c1, 1);
            ownB = bal(c1, 2);
            wA = bal(w, 1);
            wB = bal(w, 2);
            c1.rollback();
            rbA = bal(c1, 1);
            rbB = bal(c1, 2);
            wrbA = bal(w, 1);
            wrbB = bal(w, 2);
        }
        int cmA, cmB, wcmA, wcmB;
        try (Connection c2 = Db.open(db, RC); Connection w = Db.open(db, RC)) {
            c2.setAutoCommit(false);
            Db.exec(c2, "UPDATE account SET balance = 700 WHERE id = 1");
            Db.exec(c2, "UPDATE account SET balance = 900 WHERE id = 2");
            c2.commit();
            cmA = bal(c2, 1);
            cmB = bal(c2, 2);
            wcmA = bal(w, 1);
            wcmB = bal(w, 2);
        }
        check("S1-1 原子性：事务内自己读 700/900、旁观 1000/1000；ROLLBACK 后 0 条留下（两边都 1000/1000）；同组写改成 COMMIT 才是 700/900",
                ownA == 700 && ownB == 900 && wA == 1000 && wB == 1000
                        && rbA == 1000 && rbB == 1000 && wrbA == 1000 && wrbB == 1000
                        && cmA == 700 && cmB == 900 && wcmA == 700 && wcmB == 900,
                "事务内 " + ownA + "/" + ownB + " 旁观 " + wA + "/" + wB
                        + "；回滚后 " + rbA + "/" + rbB + "，" + wrbA + "/" + wrbB
                        + "；提交后 " + cmA + "/" + cmB + "，" + wcmA + "/" + wcmB);

        // S1-2 一致性
        db = "w11board_s1c";
        seed(db);
        int beforeSum, insideSum, afterSum, tailSum, ckCode, pkCode;
        String insidePair, afterPair;
        try (Connection c = Db.open(db, RC); Connection w = Db.open(db, RC)) {
            c.setAutoCommit(false);
            beforeSum = Db.int1(c, "SELECT SUM(balance) FROM account");
            Db.exec(c, "UPDATE account SET balance = balance - 100 WHERE id = 1");
            Db.exec(c, "UPDATE account SET balance = balance + 100 WHERE id = 2");
            insideSum = Db.int1(c, "SELECT SUM(balance) FROM account");
            insidePair = bal(c, 1) + "/" + bal(c, 2);
            c.commit();
            afterSum = Db.int1(w, "SELECT SUM(balance) FROM account");
            afterPair = bal(w, 1) + "/" + bal(w, 2);

            ckCode = run(c, "UPDATE account SET balance = -1 WHERE id = 1");
            if (ckCode != 0) {
                c.rollback();
            }
            pkCode = run(c, "INSERT INTO account VALUES (1, 'dup', 100)");
            if (pkCode != 0) {
                c.rollback();
            }
            tailSum = Db.int1(w, "SELECT SUM(balance) FROM account");
        }
        check("S1-2 一致性：合法转账后 900/1100、总额 2000 不变；balance=-1 拒 23513、重复主键拒 23505，两次违规后总额仍 2000",
                beforeSum == 2000 && insideSum == 2000 && afterSum == 2000 && tailSum == 2000
                        && insidePair.equals("900/1100") && afterPair.equals("900/1100")
                        && ckCode == 23513 && pkCode == 23505,
                "inside=" + insidePair + " after=" + afterPair + " sum=" + afterSum + "/" + tailSum
                        + " CHECK=" + ckCode + " PK=" + pkCode);

        // S1-3 隔离性
        db = "w11board_s1i";
        seed(db);
        int c1Own, c2WhileOpen, c2AfterCommit, wFinal1, wFinal2, wId2;
        try (Connection c1 = Db.open(db, RC); Connection c2 = Db.open(db, RC); Connection w = Db.open(db, RC)) {
            c1.setAutoCommit(false);
            c2.setAutoCommit(false);
            Db.exec(c1, "UPDATE account SET balance = 800 WHERE id = 1");
            c1Own = bal(c1, 1);
            c2WhileOpen = bal(c2, 1);
            Db.exec(c2, "UPDATE account SET balance = 1200 WHERE id = 2");
            c2.commit();
            wId2 = bal(w, 2);
            c1.commit();
            c2AfterCommit = bal(c2, 1);
            wFinal1 = bal(w, 1);
            wFinal2 = bal(w, 2);
        }
        check("S1-3 隔离性：c1 改 id1=800 未提交时自己读 800、c2 读 1000；c1 提交后 c2 读到 800，两笔都在（800/1200）",
                c1Own == 800 && c2WhileOpen == 1000 && wId2 == 1200
                        && c2AfterCommit == 800 && wFinal1 == 800 && wFinal2 == 1200,
                "own=" + c1Own + " c2open=" + c2WhileOpen + " c2after=" + c2AfterCommit
                        + " final=" + wFinal1 + "/" + wFinal2);

        // S1-4 持久性
        db = "w11board_s1d";
        seed(db);
        int afterCommit, afterRollback, afterAuto;
        try (Connection c1 = Db.open(db, RC)) {
            c1.setAutoCommit(false);
            Db.exec(c1, "UPDATE account SET balance = 888 WHERE id = 1");
            c1.commit();
        }
        try (Connection fresh = Db.open(db, RC)) {
            afterCommit = bal(fresh, 1);
        }
        try (Connection c3 = Db.open(db, RC)) {
            c3.setAutoCommit(false);
            Db.exec(c3, "UPDATE account SET balance = 111 WHERE id = 1");
            c3.rollback();
        }
        try (Connection fresh = Db.open(db, RC)) {
            afterRollback = bal(fresh, 1);
        }
        try (Connection c2 = Db.open(db, RC)) {
            Db.exec(c2, "UPDATE account SET balance = 222 WHERE id = 2");
        }
        try (Connection fresh = Db.open(db, RC)) {
            afterAuto = bal(fresh, 2);
        }
        check("S1-4 持久性：提交 888 关连接后新连接仍读到 888；回滚的 111 不见；autocommit 单条 UPDATE 222 也可见",
                afterCommit == 888 && afterRollback == 888 && afterAuto == 222,
                "commit=" + afterCommit + " rollback=" + afterRollback + " autocommit=" + afterAuto);
    }

    // ================================================================== S2 四级别 × 三现象（Day 1）

    static void s2Isolation() throws Exception {
        head("S2 四级别 × 三现象 · 默认 RC、RU 不降级；脏读 / 不可重复读 / 幻读逐级实测");

        // S2-1 默认级别与 RU
        int def, ruBack;
        try (Connection meta = Db.open("w11board_s2meta")) {
            def = meta.getTransactionIsolation();
            meta.setTransactionIsolation(RU);
            ruBack = meta.getTransactionIsolation();
        }
        check("S2-1 环境：H2 新连接默认级别 = 2（RC）；setTransactionIsolation(RU) 后读回 1（没被降级，脏读才造得出）",
                def == 2 && ruBack == 1,
                "default=" + def + " RU->" + ruBack);

        // S2-2 脏读
        int[][] d = new int[4][];
        for (int i = 0; i < 4; i++) {
            d[i] = dirtyRead("w11board_s2d_" + NAMES[i], LEVELS[i]);
        }
        check("S2-2 脏读：RU 读到未提交的 999（回滚后变回 1000）；RC / RR / SER 都读到 1000",
                d[0][0] == 999 && d[0][1] == 1000
                        && d[1][0] == 1000 && d[2][0] == 1000 && d[3][0] == 1000,
                "RU=" + d[0][0] + "->" + d[0][1] + " RC=" + d[1][0] + " RR=" + d[2][0] + " SER=" + d[3][0]);

        // S2-3 不可重复读
        int[][] nr = new int[4][];
        for (int i = 0; i < 4; i++) {
            nr[i] = nonRepeatable("w11board_s2b_" + NAMES[i], LEVELS[i]);
        }
        check("S2-3 不可重复读：RU / RC 第二次读到 555；RR / SER 两次都是 1000",
                nr[0][0] == 1000 && nr[0][1] == 555 && nr[1][0] == 1000 && nr[1][1] == 555
                        && nr[2][0] == 1000 && nr[2][1] == 1000 && nr[3][0] == 1000 && nr[3][1] == 1000,
                "RU=" + nr[0][1] + " RC=" + nr[1][1] + " RR=" + nr[2][1] + " SER=" + nr[3][1]);

        // S2-4 幻读
        int[][] ph = new int[4][];
        for (int i = 0; i < 4; i++) {
            ph[i] = phantom("w11board_s2c_" + NAMES[i], LEVELS[i]);
        }
        check("S2-4 幻读：RU / RC 范围行数 2 → 3；RR / SER 两次都是 2（H2 快照实现顺带挡住）",
                ph[0][0] == 2 && ph[0][1] == 3 && ph[1][0] == 2 && ph[1][1] == 3
                        && ph[2][0] == 2 && ph[2][1] == 2 && ph[3][0] == 2 && ph[3][1] == 2,
                "RU=" + ph[0][0] + "->" + ph[0][1] + " RC=" + ph[1][0] + "->" + ph[1][1]
                        + " RR=" + ph[2][1] + " SER=" + ph[3][1]);

        // S2-5 汇总矩阵（由同一组读数填出）
        String matrix = matrixLine("脏读", d[0][0] == 999, d[1][0] == 999, d[2][0] == 999, d[3][0] == 999)
                + "|" + matrixLine("不可重复读", nr[0][0] != nr[0][1], nr[1][0] != nr[1][1],
                nr[2][0] != nr[2][1], nr[3][0] != nr[3][1])
                + "|" + matrixLine("幻读", ph[0][0] != ph[0][1], ph[1][0] != ph[1][1],
                ph[2][0] != ph[2][1], ph[3][0] != ph[3][1]);
        String want = "脏读:发生挡住挡住挡住|不可重复读:发生发生挡住挡住|幻读:发生发生挡住挡住";
        check("S2-5 汇总矩阵：脏读 发生/挡住/挡住/挡住；不可重复读 发生/发生/挡住/挡住；幻读 发生/发生/挡住/挡住",
                matrix.equals(want), matrix);
    }

    private static int[] dirtyRead(String db, int level) throws SQLException {
        seed(db);
        try (Connection writer = Db.open(db, RC); Connection reader = Db.open(db, level)) {
            writer.setAutoCommit(false);
            reader.setAutoCommit(false);
            Db.exec(writer, "UPDATE account SET balance = 999 WHERE id = 1");
            int seen = bal(reader, 1);
            writer.rollback();
            int after = bal(reader, 1);
            reader.commit();
            return new int[]{seen, after};
        }
    }

    private static int[] nonRepeatable(String db, int level) throws SQLException {
        seed(db);
        try (Connection reader = Db.open(db, level); Connection writer = Db.open(db, RC)) {
            reader.setAutoCommit(false);
            int first = bal(reader, 1);
            Db.exec(writer, "UPDATE account SET balance = 555 WHERE id = 1");
            int second = bal(reader, 1);
            reader.commit();
            return new int[]{first, second};
        }
    }

    private static int[] phantom(String db, int level) throws SQLException {
        seed(db);
        try (Connection reader = Db.open(db, level); Connection writer = Db.open(db, RC)) {
            reader.setAutoCommit(false);
            int first = Db.count(reader, "SELECT id FROM account WHERE balance >= 100");
            Db.exec(writer, "INSERT INTO account VALUES (3, 'carol', 500)");
            int second = Db.count(reader, "SELECT id FROM account WHERE balance >= 100");
            reader.commit();
            return new int[]{first, second};
        }
    }

    private static String matrixLine(String name, boolean ru, boolean rc, boolean rr, boolean se) {
        return name + ":" + (ru ? "发生" : "挡住") + (rc ? "发生" : "挡住")
                + (rr ? "发生" : "挡住") + (se ? "发生" : "挡住");
    }

    // ================================================================== S3 MVCC 四追问（Day 1）

    static void s3MvccDay1() throws Exception {
        head("S3 MVCC 四追问 · 两版本并存 / 写不阻塞读 / 首读定快照 / 丢失更新");

        // S3-1 两版本并存
        String db = "w11board_s3v";
        seed(db);
        int rcBefore, rrBefore, wBefore, rcAfter, rrAfter, wAfter, rrOwn, rcOwn;
        try (Connection w = Db.open(db, RC); Connection rc = Db.open(db, RC);
             Connection rr = Db.open(db, RR); Connection watch = Db.open(db, RC)) {
            w.setAutoCommit(false);
            rc.setAutoCommit(false);
            rr.setAutoCommit(false);
            Db.exec(w, "UPDATE account SET balance = 1100 WHERE id = 1");
            rcBefore = bal(rc, 1);
            rrBefore = bal(rr, 1);
            wBefore = bal(watch, 1);
            w.commit();
            rcAfter = bal(rc, 1);
            rrAfter = bal(rr, 1);
            wAfter = bal(watch, 1);
            rr.commit();
            rrOwn = bal(rr, 1);
            rc.commit();
            rcOwn = bal(rc, 1);
        }
        check("S3-1 两个版本并存：写者未提交时三边都读 1000；提交后 RC / 旁观 1100、RR 仍 1000；RR 自己 commit 后才 1100",
                rcBefore == 1000 && rrBefore == 1000 && wBefore == 1000
                        && rcAfter == 1100 && rrAfter == 1000 && wAfter == 1100
                        && rrOwn == 1100 && rcOwn == 1100,
                "before=" + rcBefore + "/" + rrBefore + "/" + wBefore
                        + " after=" + rcAfter + "/" + rrAfter + "/" + wAfter + " rrOwn=" + rrOwn);

        // S3-2 写不阻塞读，只挡写与当前读
        db = "w11board_s3l";
        seed(db);
        int snapshotRead, otherVal, afterRb;
        int updSame, forUpd;
        try (Connection w = Db.open(db, RC)) {
            w.setAutoCommit(false);
            Db.exec(w, "UPDATE account SET balance = 777 WHERE id = 1");
            try (Connection reader = Db.open(db, RC)) {
                reader.setAutoCommit(false);
                Db.exec(reader, "SET LOCK_TIMEOUT 500");
                snapshotRead = bal(reader, 1);
                reader.commit();
            }
            updSame = attempt(db, "UPDATE account SET balance = 666 WHERE id = 1");
            forUpd = attempt(db, "SELECT balance FROM account WHERE id = 1 FOR UPDATE");
            try (Connection other = Db.open(db, RC)) {
                other.setAutoCommit(false);
                Db.exec(other, "UPDATE account SET balance = 666 WHERE id = 2");
                other.commit();
            }
            try (Connection watch = Db.open(db, RC)) {
                otherVal = bal(watch, 2);
            }
            w.rollback();
            try (Connection watch = Db.open(db, RC)) {
                afterRb = bal(watch, 1);
            }
        }
        check("S3-2 写不阻塞快照读：普通 SELECT 读 1000 不等锁；写同一行 / FOR UPDATE 都 50200；改 id2 成功 666；写者回滚后 id1 仍 1000",
                snapshotRead == 1000 && updSame == 50200 && forUpd == 50200
                        && otherVal == 666 && afterRb == 1000,
                "read=" + snapshotRead + " upd=" + updSame + " forUpdate=" + forUpd
                        + " other=" + otherVal + " afterRollback=" + afterRb);

        // S3-3 首读定快照（Day 1 C）
        db = "w11board_s3t";
        seed(db);
        int first, second, afterOwn;
        try (Connection rr = Db.open(db, RR); Connection w = Db.open(db, RC)) {
            rr.setAutoCommit(false);
            Db.exec(w, "UPDATE account SET balance = 444 WHERE id = 1");
            first = bal(rr, 1);
            Db.exec(w, "UPDATE account SET balance = 333 WHERE id = 1");
            second = bal(rr, 1);
            rr.commit();
            afterOwn = bal(rr, 1);
        }
        check("S3-3 快照时机（Day 1 C）：RR 只 setAutoCommit(false) 还没发 SQL；c2 先提交 444 → 首读 444；再提交 333 仍 444；自己 commit 后 333",
                first == 444 && second == 444 && afterOwn == 333,
                "first=" + first + " second=" + second + " afterCommit=" + afterOwn);

        // S3-4 丢失更新
        int[] codes = new int[3];
        int[] finals = new int[3];
        int[] reads = new int[3];
        int[] lostLevels = {RC, RR, SER};
        String[] lostNames = {"RC", "RR", "SER"};
        for (int i = 0; i < 3; i++) {
            String d = "w11board_s3x_" + lostNames[i];
            seed(d);
            try (Connection c1 = Db.open(d, lostLevels[i]); Connection w = Db.open(d, RC)) {
                c1.setAutoCommit(false);
                reads[i] = bal(c1, 1);
                Db.exec(w, "UPDATE account SET balance = 555 WHERE id = 1");
                codes[i] = run(c1, "UPDATE account SET balance = 1100 WHERE id = 1");
                if (codes[i] == 0) {
                    c1.commit();
                } else {
                    c1.rollback();
                }
            }
            try (Connection fresh = Db.open(d, RC)) {
                finals[i] = bal(fresh, 1);
            }
        }
        check("S3-4 丢失更新：c1 读 1000、c2 改 555 提交、c1 写回 1100 —— RC 成功并覆盖成 1100；RR / SER 报 40001、留 555",
                reads[0] == 1000 && reads[1] == 1000 && reads[2] == 1000
                        && codes[0] == 0 && finals[0] == 1100
                        && codes[1] == 40001 && finals[1] == 555
                        && codes[2] == 40001 && finals[2] == 555,
                "RC=" + codes[0] + "/" + finals[0] + " RR=" + codes[1] + "/" + finals[1]
                        + " SER=" + codes[2] + "/" + finals[2]);
    }

    // ================================================================== S4 MVCC 再深一层（Day 2）

    static void s4MvccDeeper() throws Exception {
        head("S4 MVCC 再深一层 · 三个视角 / 当前读撞快照 / 写冲突按行 / 第一条 SQL 定快照");

        // S4-1 一个事务里的三个视角
        String db = "w11board_s4a";
        seed(db);
        int a1, a2, b1, b2, c1, c2, d1, d2;
        try (Connection tr = Db.open(db, RR); Connection w = Db.open(db, RC); Connection watch = Db.open(db, RC)) {
            tr.setAutoCommit(false);
            a1 = bal(tr, 1);
            a2 = bal(tr, 2);
            Db.exec(tr, "UPDATE account SET balance = 800 WHERE id = 2");
            b1 = bal(tr, 1);
            b2 = bal(tr, 2);
            Db.exec(w, "UPDATE account SET balance = 555 WHERE id = 1");
            c1 = bal(tr, 1);
            c2 = bal(tr, 2);
            tr.rollback();
            d1 = bal(tr, 1);
            d2 = bal(tr, 2);
        }
        check("S4-1 三个视角：自改 id2=800 自己读到 800、旁观 1000；w 提交 id1=555 后 c1 仍 1000；ROLLBACK 后下一条 SELECT 是新事务，读 555/1000",
                a1 == 1000 && a2 == 1000 && b1 == 1000 && b2 == 800
                        && c1 == 1000 && c2 == 800 && d1 == 555 && d2 == 1000,
                "首读 " + a1 + "/" + a2 + " 自改 " + b1 + "/" + b2
                        + " w提交 " + c1 + "/" + c2 + " rollback后 " + d1 + "/" + d2);

        // S4-2 / S4-3 当前读撞快照：RR 与 RC 各跑一遍
        String[] rr = currentRead("w11board_s4b_rr", RR);
        String[] rc = currentRead("w11board_s4b_rc", RC);
        check("S4-2 RR 当前读撞快照：首读 1000 → w 提交 555 → 普通 SELECT 1000 → FOR UPDATE 报 40001 → 之后仍 1000、commit 成功、commit 后 555",
                String.join("|", rr).equals("1000|1000|E40001|1000|OK|555"),
                "RR=" + String.join("|", rr));
        check("S4-3 RC 对照：同一条流水每条语句新快照 —— 普通 SELECT 与 FOR UPDATE 都读到 555，commit 后仍 555",
                String.join("|", rc).equals("1000|555|V555|555|OK|555"),
                "RC=" + String.join("|", rc));

        // S4-4 写冲突按行
        int[] x1 = conflict("w11board_s4c1", RR, 2);
        int[] x2 = conflict("w11board_s4c2", RR, 1);
        int[] x3 = conflict("w11board_s4c3", RC, 1);
        check("S4-4 写冲突按行：RR 下 w 改 id2 → c1 写 id1 成功（1100/555）；w 改 id1 → c1 写 id1 报 40001（留 555/1000）；RC 同交错成功（1100/1000）",
                x1[0] == 0 && x1[1] == 1100 && x1[2] == 555
                        && x2[0] == 40001 && x2[1] == 555 && x2[2] == 1000
                        && x3[0] == 0 && x3[1] == 1100 && x3[2] == 1000,
                "RR(other)=" + x1[0] + "/" + x1[1] + "/" + x1[2]
                        + " RR(same)=" + x2[0] + "/" + x2[1] + "/" + x2[2]
                        + " RC(same)=" + x3[0] + "/" + x3[1] + "/" + x3[2]);

        // S4-5 快照由第一条 SQL 定（写也算）
        int[] dr = snapshotSetter("w11board_s4d_rr", RR);
        int[] dc = snapshotSetter("w11board_s4d_rc", RC);
        check("S4-5 快照由第一条 SQL 定（写也算）：RR 先 UPDATE id2=800、w 提交 555，首次 SELECT 读 id1 仍 1000（不是 555），commit 后 555；RC 首读直接 555",
                dr[0] == 1000 && dr[1] == 800 && dr[2] == 555
                        && dc[0] == 555 && dc[1] == 800 && dc[2] == 555,
                "RR=" + dr[0] + "/" + dr[1] + "/" + dr[2] + " RC=" + dc[0] + "/" + dc[1] + "/" + dc[2]);
    }

    /** B 段流水：返回 [首读, w 提交后普通 SELECT, FOR UPDATE(V值/E码), 之后普通 SELECT, commit(OK/E码), commit 后读]。 */
    private static String[] currentRead(String db, int level) throws SQLException {
        seed(db);
        String[] r = new String[6];
        try (Connection c1 = Db.open(db, level); Connection w = Db.open(db, RC)) {
            c1.setAutoCommit(false);
            r[0] = String.valueOf(bal(c1, 1));
            Db.exec(w, "UPDATE account SET balance = 555 WHERE id = 1");
            r[1] = String.valueOf(bal(c1, 1));
            try {
                r[2] = "V" + int1(c1, "SELECT balance FROM account WHERE id = 1 FOR UPDATE");
            } catch (SQLException e) {
                r[2] = "E" + e.getErrorCode();
            }
            r[3] = String.valueOf(bal(c1, 1));
            try {
                c1.commit();
                r[4] = "OK";
            } catch (SQLException e) {
                r[4] = "E" + e.getErrorCode();
            }
            r[5] = String.valueOf(bal(c1, 1));
        }
        return r;
    }

    /** C 段流水：c1 读快照 → w 改 wRow 行并提交 → c1 写 id1=1100；返回 [写结果码, 最终 id1, 最终 id2]。 */
    private static int[] conflict(String db, int level, int wRow) throws SQLException {
        seed(db);
        try (Connection c1 = Db.open(db, level); Connection w = Db.open(db, RC); Connection watch = Db.open(db, RC)) {
            c1.setAutoCommit(false);
            bal(c1, 1);
            bal(c1, 2);
            Db.exec(w, "UPDATE account SET balance = 555 WHERE id = " + wRow);
            int code = run(c1, "UPDATE account SET balance = 1100 WHERE id = 1");
            if (code == 0) {
                c1.commit();
            } else {
                c1.rollback();
            }
            return new int[]{code, bal(watch, 1), bal(watch, 2)};
        }
    }

    /** D 段流水：c1 第一条 SQL 是 UPDATE id2=800（不是 SELECT）→ w 提交 id1=555 → 首次 SELECT；返回 [id1, id2, commit 后 id1]。 */
    private static int[] snapshotSetter(String db, int level) throws SQLException {
        seed(db);
        try (Connection c1 = Db.open(db, level); Connection w = Db.open(db, RC)) {
            c1.setAutoCommit(false);
            Db.exec(c1, "UPDATE account SET balance = 800 WHERE id = 2");
            Db.exec(w, "UPDATE account SET balance = 555 WHERE id = 1");
            int id1 = bal(c1, 1);
            int id2 = bal(c1, 2);
            c1.commit();
            int after = bal(c1, 1);
            return new int[]{id1, id2, after};
        }
    }

    // ================================================================== S5 H2 锁口径（Day 2）

    static void s5LockScope() throws Exception {
        head("S5 H2 锁口径 · 行级锁 / 没有间隙锁 / 同主键先等锁后判唯一 / 真互等死锁");

        // S5-1 锁行不锁列
        String db = "w11board_s5a";
        seed(db);
        int ownerCode, otherRow;
        int rbBal;
        String rbOwner;
        try (Connection c1 = Db.open(db, RC)) {
            c1.setAutoCommit(false);
            Db.exec(c1, "UPDATE account SET balance = 777 WHERE id = 1");
            ownerCode = attempt(db, "UPDATE account SET owner = 'alice2' WHERE id = 1");
            otherRow = attempt(db, "UPDATE account SET balance = 666 WHERE id = 2");
            c1.rollback();
            try (Connection watch = Db.open(db, RC)) {
                rbBal = bal(watch, 1);
                rbOwner = str(watch, "SELECT owner FROM account WHERE id = 1");
            }
        }
        check("S5-1 锁行不锁列：c1 改 id1.balance 未提交，c2 改 id1.owner 也 50200；改 id2 成功；c1 回滚后 id1 仍是 1000/alice",
                ownerCode == 50200 && otherRow == 0 && rbBal == 1000 && "alice".equals(rbOwner),
                "owner=" + ownerCode + " otherRow=" + otherRow + " rollback后=" + rbBal + "/" + rbOwner);

        // S5-2 没有间隙锁
        int[] fU = range("w11board_s5b1", true);
        int[] rU = range("w11board_s5b2", false);
        check("S5-2 没有间隙锁：范围当前读 FOR UPDATE / 范围写 balance=balance+10 未提交时，c2 往同范围 INSERT id=3 都成功；改已有 id2 才 50200",
                fU[0] == 0 && fU[1] == 50200 && rU[0] == 0 && rU[1] == 50200,
                "forUpdate=insert " + fU[0] + "/update " + fU[1]
                        + " rangeWrite=insert " + rU[0] + "/update " + rU[1]);

        // S5-3 同主键 INSERT
        String db1 = "w11board_s5c1";
        seed(db1);
        int waiting, otherKey, afterRb;
        String ownerAfter;
        try (Connection c1 = Db.open(db1, RC)) {
            c1.setAutoCommit(false);
            Db.exec(c1, "INSERT INTO account VALUES (5, 'eve', 500)");
            waiting = attempt(db1, "INSERT INTO account VALUES (5, 'eve2', 600)");
            otherKey = attempt(db1, "INSERT INTO account VALUES (6, 'frank', 600)");
            c1.rollback();
            afterRb = attempt(db1, "INSERT INTO account VALUES (5, 'eve2', 600)");
            try (Connection watch = Db.open(db1, RC)) {
                ownerAfter = str(watch, "SELECT owner FROM account WHERE id = 5");
            }
        }
        String db2 = "w11board_s5c2";
        seed(db2);
        int afterCommit;
        try (Connection c1 = Db.open(db2, RC)) {
            c1.setAutoCommit(false);
            Db.exec(c1, "INSERT INTO account VALUES (5, 'eve', 500)");
            c1.commit();
            afterCommit = attempt(db2, "INSERT INTO account VALUES (5, 'eve2', 600)");
        }
        check("S5-3 同主键并发 INSERT：前一个未提交 → 后一个等锁 50200（不是 23505）；另一主键成功；前一个回滚 → 成功（owner=eve2）；前一个提交 → 23505",
                waiting == 50200 && otherKey == 0 && afterRb == 0 && "eve2".equals(ownerAfter)
                        && afterCommit == 23505,
                "wait=" + waiting + " otherKey=" + otherKey + " afterRollback=" + afterRb
                        + " owner=" + ownerAfter + " afterCommit=" + afterCommit);

        // S5-4 真互等死锁
        String db3 = "w11board_s5d";
        seed(db3);
        final int[] out = {-1, -1};
        int final1, final2;
        try (Connection c1 = Db.open(db3, RC); Connection c2 = Db.open(db3, RC)) {
            c1.setAutoCommit(false);
            c2.setAutoCommit(false);
            Db.exec(c1, "SET LOCK_TIMEOUT 3000");
            Db.exec(c2, "SET LOCK_TIMEOUT 3000");
            Db.exec(c1, "UPDATE account SET balance = 700 WHERE id = 1");
            Db.exec(c2, "UPDATE account SET balance = 800 WHERE id = 2");
            Thread t1 = new Thread(() -> out[0] = run(c1, "UPDATE account SET balance = 701 WHERE id = 2"));
            Thread t2 = new Thread(() -> out[1] = run(c2, "UPDATE account SET balance = 801 WHERE id = 1"));
            t1.start();
            Thread.sleep(200);   // 让 t1 先排上队；后发起的 t2 撞上环 → 被判死锁回滚
            t2.start();
            t1.join(8000);
            t2.join(8000);
            try {
                c1.commit();
            } catch (SQLException ignore) {
                // c1 若被选为牺牲者，已被 H2 整体回滚
            }
            try {
                c2.rollback();
            } catch (SQLException ignore) {
                // 同上
            }
            try (Connection watch = Db.open(db3, RC)) {
                final1 = bal(watch, 1);
                final2 = bal(watch, 2);
            }
        }
        // 不钉「谁被回滚」：一条成功、一条 40001，最终值跟着活下来那条走
        boolean oneOk = (out[0] == 0 && out[1] == 40001 && final1 == 700 && final2 == 701)
                || (out[1] == 0 && out[0] == 40001 && final1 == 1000 && final2 == 801);
        check("S5-4 真互等死锁：一轮里一条成功、一条 40001（整笔回滚，先写的也撤销），另一条放行；不钉谁被回滚",
                oneOk, "c1=" + out[0] + " c2=" + out[1] + " final=" + final1 + "/" + final2);
    }

    /** A 段：c1 持 id1.balance=777 未提交后，范围锁探针；返回 [INSERT 结果码, 改 id2 结果码]。 */
    private static int[] range(String db, boolean forUpdate) throws SQLException {
        seed(db);
        try (Connection c1 = Db.open(db, RC)) {
            c1.setAutoCommit(false);
            if (forUpdate) {
                // 用 count 把结果集读完，确保每条命中行都真的上了锁
                Db.count(c1, "SELECT * FROM account WHERE balance >= 100 FOR UPDATE");
            } else {
                Db.exec(c1, "UPDATE account SET balance = balance + 10");
            }
            int insert = attempt(db, "INSERT INTO account VALUES (3, 'carol', 500)");
            int update = attempt(db, "UPDATE account SET balance = 666 WHERE id = 2");
            c1.rollback();
            return new int[]{insert, update};
        }
    }

    // ================================================================== 小工具

    static void seed(String db) throws SQLException {
        try (Connection c = Db.open(db)) {
            Db.seedAccount(c);
        }
    }

    /** 读某一行 balance。 */
    static int bal(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT balance FROM account WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet r = ps.executeQuery()) {
                r.next();
                return r.getInt(1);
            }
        }
    }

    /** 一条查询取第一行第一列的 int（用于 FOR UPDATE 这类不能走参数化 PreparedStatement 的写法）。 */
    static int int1(Connection c, String sql) throws SQLException {
        try (Statement s = c.createStatement(); ResultSet r = s.executeQuery(sql)) {
            r.next();
            return r.getInt(1);
        }
    }

    /** 在已有连接上跑一条 SQL（查询会把结果集取完），成功返回 0，失败返回错误码；不提交也不回滚，由调用方决定。 */
    static int run(Connection c, String sql) {
        try (Statement s = c.createStatement()) {
            if (s.execute(sql)) {
                try (ResultSet r = s.getResultSet()) {
                    while (r.next()) {
                        // 取完
                    }
                }
            }
            return 0;
        } catch (SQLException e) {
            return e.getErrorCode();
        }
    }

    /** 独立连接试一条 SQL：LOCK_TIMEOUT 500ms，成功提交返回 0，失败回滚返回错误码。 */
    static int attempt(String db, String sql) throws SQLException {
        try (Connection c = Db.open(db, RC)) {
            c.setAutoCommit(false);
            Db.exec(c, "SET LOCK_TIMEOUT 500");
            int code = run(c, sql);
            if (code == 0) {
                c.commit();
            } else {
                c.rollback();
            }
            return code;
        }
    }

    static String str(Connection c, String sql) throws SQLException {
        try (Statement s = c.createStatement(); ResultSet r = s.executeQuery(sql)) {
            return r.next() ? r.getString(1) : null;
        }
    }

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
        System.out.println("  五段读下来其实只有三句话：");
        System.out.println("  1) 事务 = 自己的改动 + 一份定住的快照：自己改的立刻可见、别人已提交的看不见；回滚整笔抹掉；");
        System.out.println("     rollback / commit 之后下一条语句是新事务。");
        System.out.println("  2) H2 的 RR / SER 是快照实现：脏读 / 不可重复读 / 幻读三样全挡；快照由事务里第一条 SQL 定（写也算）；");
        System.out.println("     当前读撞上快照报 40001（快照写冲突，不是死锁）；写冲突按行，不按表。");
        System.out.println("  3) 同样 40001 + Deadlock detected 有两种：单写者无互等 = 快照写冲突；两线程互等才是真死锁。");
        System.out.println("     H2 行锁只到「行级 + 等锁超时 + 互等检测」，没有间隙锁，范围锁挡不住 INSERT 新行。");
        System.out.println("  最后一条口径别忘：以上全部是 H2 2.2.224 实测；行锁 / 间隙锁两格仍不勾，");
        System.out.println("  InnoDB 的行锁 / next-key lock / 1213 / 1062 / 1205 等 MySQL 账号按 mysql-verify.sql 补跑。");
    }
}
