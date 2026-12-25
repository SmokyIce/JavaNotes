package com.newt.java48.w11.day1;

import com.newt.java48.w11.support.Db;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * W11 Day 1 · MVCC 让谁、在什么时候看见了哪个版本。
 *
 * <p>隔离级别回答「挡不挡得住三种现象」；MVCC 回答更底层的那个问题：
 * 一行数据被改了、还没提交，别人读到的是谁？提交的那一刻，读到的是谁？同一个事务里第二次读，又是谁？
 *
 * <p>四段：
 * <pre>
 *   A  两个版本并存：写者未提交 / 提交后，RC、RR、旁观各自读到什么
 *   B  写不阻塞读：未提交写持有锁时，普通 SELECT 能读，UPDATE / FOR UPDATE 要等锁
 *   C  快照什么时候定下：RR 是「打开事务」那一刻，还是「第一次读」那一刻？
 *   D  丢失更新：基于旧值算出来的结果写回去，谁会覆盖谁、谁会报错
 * </pre>
 *
 * <p><b>口径：H2 2.2.224 内存库实测；</b>H2 的具体 MVCC/锁实现与 MySQL InnoDB（undo 版本链 + ReadView + 行锁 + 间隙锁）
 * 不是一回事 —— MySQL 上的对应行为全部 [待验]，行锁/间隙锁今天不硬凑。
 */
public class MvccProbe {

    private static final int RC = Connection.TRANSACTION_READ_COMMITTED;
    private static final int RR = Connection.TRANSACTION_REPEATABLE_READ;
    private static final int SER = Connection.TRANSACTION_SERIALIZABLE;

    public static void main(String[] args) throws Exception {
        try (Connection meta = Db.open("w11mvcc_meta")) {
            Db.note("W11 Day 1 · MVCC：写的未提交 / 提交的那一刻，读的人到底看见哪个版本（H2 "
                    + meta.getMetaData().getDatabaseProductVersion() + " 内存库，每段一个独立库）");
            Db.note("底座：account 两行 alice=1000 / bob=1000；未特别说明时写者 RC、读连接按标注级别打开并关自动提交");
            Db.note("口径：H2 2.2.224 实测；H2 的 MVCC / 锁实现与 MySQL InnoDB（版本链 + ReadView + 行锁 + 间隙锁）不同，MySQL [待验]");
        }

        versionView();
        lockVsSnapshot();
        snapshotTiming();
        lostUpdate();

        summary();
    }

    // ------------------------------------------------------------------
    // A · 两个版本并存
    // ------------------------------------------------------------------

    private static void versionView() throws SQLException {
        Db.title("A 两个版本并存：写者未提交 1100，提交前后 RC / RR / 旁观各读到什么");
        String db = "w11mvcc_version";
        try (Connection setup = Db.open(db)) {
            Db.seedAccount(setup);
        }

        int rcBefore;
        int rrBefore;
        int watchBefore;
        int rcAfter;
        int rrAfter;
        int watchAfter;
        int rrAfterOwnCommit;
        int rcAfterOwnCommit;

        try (Connection w = Db.open(db, RC);
             Connection rc = Db.open(db, RC);
             Connection rr = Db.open(db, RR);
             Connection watch = Db.open(db, RC)) {
            w.setAutoCommit(false);
            rc.setAutoCommit(false);
            rr.setAutoCommit(false);

            // 写者改 1100 但不提交
            Db.exec(w, "UPDATE account SET balance = 1100 WHERE id = 1");
            rcBefore = Db.int1(rc, "SELECT balance FROM account WHERE id = 1");
            rrBefore = Db.int1(rr, "SELECT balance FROM account WHERE id = 1");
            watchBefore = Db.int1(watch, "SELECT balance FROM account WHERE id = 1");

            // 写者提交
            w.commit();
            rcAfter = Db.int1(rc, "SELECT balance FROM account WHERE id = 1");
            rrAfter = Db.int1(rr, "SELECT balance FROM account WHERE id = 1");
            watchAfter = Db.int1(watch, "SELECT balance FROM account WHERE id = 1");

            // 各自结束自己事务后再读
            rr.commit();
            rrAfterOwnCommit = Db.int1(rr, "SELECT balance FROM account WHERE id = 1");
            rc.commit();
            rcAfterOwnCommit = Db.int1(rc, "SELECT balance FROM account WHERE id = 1");
        }

        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"RC 事务连接", String.valueOf(rcBefore), String.valueOf(rcAfter), String.valueOf(rcAfterOwnCommit)});
        rows.add(new String[]{"RR 事务连接", String.valueOf(rrBefore), String.valueOf(rrAfter), String.valueOf(rrAfterOwnCommit)});
        rows.add(new String[]{"旁观新连接（autocommit）", String.valueOf(watchBefore), String.valueOf(watchAfter), "-"});
        Db.table(new String[]{"读的连接", "写者未提交 1100 时", "写者提交 1100 后（同一事务内）", "自己事务提交后再读"}, rows);

        Db.note("读法：写者提交前，三个读连接（连 RR）读到的都是 1000 —— 未提交的 1100 不进别人视野；");
        Db.note("     提交后，" + "RC " + rcAfter + "，旁观 " + watchAfter + "，而 RR 仍是 " + rrAfter
                + " —— 同一时刻两个版本（1000 与 1100）并存：");
        Db.note("     RC 每条 SELECT 取一份新快照，所以同事务里也看到 1100；RR 整事务用同一份快照，直到自己 commit 后再读才变 1100。");
        Db.note("     提交不是「把旧值改掉」，是「让新版本对后来的读可见」—— 这正是 MVCC 多版本的意思。");
    }

    // ------------------------------------------------------------------
    // B · 写不阻塞读；但挡写 / 当前读
    // ------------------------------------------------------------------

    private static void lockVsSnapshot() throws SQLException {
        Db.title("B 写不阻塞读：未提交写持有锁时，普通 SELECT 不等；UPDATE / FOR UPDATE 要等");
        String db = "w11mvcc_lock";
        try (Connection setup = Db.open(db)) {
            Db.seedAccount(setup);
        }

        int snapshotRead;
        String updateSame;
        String forUpdate;
        int otherRowWrite;
        int observerId2AfterCommit;
        int observerId1AfterRollback;

        try (Connection w = Db.open(db, RC)) {
            w.setAutoCommit(false);
            Db.exec(w, "UPDATE account SET balance = 777 WHERE id = 1");

            // 1) 普通快照读：不等
            try (Connection reader = Db.open(db, RC)) {
                reader.setAutoCommit(false);
                Db.exec(reader, "SET LOCK_TIMEOUT 500");
                snapshotRead = Db.int1(reader, "SELECT balance FROM account WHERE id = 1");
                reader.commit();
            }

            // 2) 写同一行：等锁 500ms 后 50200
            updateSame = attempt(db, RC, "UPDATE account SET balance = 666 WHERE id = 1");

            // 3) 当前读 FOR UPDATE：也要锁，同样等锁超时
            forUpdate = attempt(db, RC, "SELECT balance FROM account WHERE id = 1 FOR UPDATE");

            // 4) 写另一行：不被阻塞，还能提交
            try (Connection other = Db.open(db, RC); Connection watch = Db.open(db, RC)) {
                other.setAutoCommit(false);
                Db.exec(other, "UPDATE account SET balance = 666 WHERE id = 2");
                other.commit();
                otherRowWrite = Db.int1(watch, "SELECT balance FROM account WHERE id = 2");
                observerId2AfterCommit = otherRowWrite;
            }

            // 写者回滚：777 不留痕
            w.rollback();
            try (Connection watch = Db.open(db, RC)) {
                observerId1AfterRollback = Db.int1(watch, "SELECT balance FROM account WHERE id = 1");
            }
        }

        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"w 持 id1=777 未提交；旁观普通 SELECT id1", "读到 " + snapshotRead + "（不等锁，直接返回旧版本 1000）"});
        rows.add(new String[]{"旁观 UPDATE id1=666（LOCK_TIMEOUT 500ms）", updateSame});
        rows.add(new String[]{"旁观 SELECT id1 FOR UPDATE（当前读）", forUpdate});
        rows.add(new String[]{"旁观 UPDATE id2=666 并提交", "成功，id2=" + otherRowWrite + "（不同行不被阻塞）"});
        rows.add(new String[]{"w ROLLBACK 后再读 id1", "id1=" + observerId1AfterRollback + "（777 没留下）"});
        Db.table(new String[]{"动作", "结果"}, rows);

        Db.note("读法：");
        Db.note("  1) 未提交写拿的是「写锁」；普通 SELECT 走快照读，不碰这把锁 —— 所以写者一直不提交，读的人也能立刻拿到旧值 1000。");
        Db.note("  2) 想写同一行的人要等这把锁（500ms 到了报 50200）；SELECT ... FOR UPDATE 是「当前读」，也要锁，同样超时。");
        Db.note("  3) 改 id2 的写入不被阻塞、还能提交 —— 锁不是整表互斥。报错文案写的是 Timeout trying to lock table，");
        Db.note("     但实际挡住了谁要看上面这几条：至少「不同行不互相挡」。H2 的锁粒度与 MySQL 行锁/间隙锁的差别 [待验]。");
        Db.note("  4) 结论一句话：写不阻塞快照读；写只挡「另一个写 / 当前读」同一行的会话。");
    }

    /** 用一条新连接试某种写法：成功返回「成功 + 值」，失败返回错误码一行；统一 LOCK_TIMEOUT 500ms。 */
    private static String attempt(String db, int level, String sql) throws SQLException {
        try (Connection c = Db.open(db, level)) {
            c.setAutoCommit(false);
            Db.exec(c, "SET LOCK_TIMEOUT 500");
            try {
                if (sql.startsWith("SELECT")) {
                    int v = Db.int1(c, sql);
                    c.commit();
                    return "成功：读到 " + v;
                }
                Db.exec(c, sql);
                c.commit();
                return "成功";
            } catch (SQLException e) {
                c.rollback();
                String msg = e.getMessage() == null ? "" : e.getMessage();
                int cut = msg.indexOf(" Details:");
                if (cut > 0) {
                    msg = msg.substring(0, cut);
                }
                int cut2 = msg.indexOf("; SQL statement:");
                if (cut2 > 0) {
                    msg = msg.substring(0, cut2);
                }
                return "失败 " + e.getErrorCode() + " / " + e.getSQLState() + "：" + msg.trim();
            }
        }
    }

    // ------------------------------------------------------------------
    // C · 快照什么时候定下
    // ------------------------------------------------------------------

    private static void snapshotTiming() throws SQLException {
        Db.title("C 快照什么时候定下：RR 连接打开时不读，别人先提交 444，再首读会看到几？");
        String db = "w11mvcc_snap";
        try (Connection setup = Db.open(db)) {
            Db.seedAccount(setup);
        }

        int firstRead;
        int secondRead;
        int afterOwnCommit;
        try (Connection rr = Db.open(db, RR); Connection w = Db.open(db, RC)) {
            rr.setAutoCommit(false);        // 关了自动提交，但还没发任何 SQL
            Db.exec(w, "UPDATE account SET balance = 444 WHERE id = 1");   // autocommit，提交
            firstRead = Db.int1(rr, "SELECT balance FROM account WHERE id = 1");
            Db.exec(w, "UPDATE account SET balance = 333 WHERE id = 1");
            secondRead = Db.int1(rr, "SELECT balance FROM account WHERE id = 1");
            rr.commit();
            afterOwnCommit = Db.int1(rr, "SELECT balance FROM account WHERE id = 1");
        }

        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"打开 RR 连接、setAutoCommit(false)，尚未读", "（还没发 SQL）", "-"});
        rows.add(new String[]{"c2 提交 444 之后", "第一次读", String.valueOf(firstRead)});
        rows.add(new String[]{"c2 再提交 333 之后", "第二次读", String.valueOf(secondRead)});
        rows.add(new String[]{"c1 自己 commit 之后", "再读", String.valueOf(afterOwnCommit)});
        Db.table(new String[]{"时刻", "RR 连接 c1 的动作", "id1 读数"}, rows);

        Db.note("读法：c1 在 444 提交之前就打开了（也关了自动提交），可第一次读要到 444 之后 —— 首读直接看到 444。");
        Db.note("     说明快照不是「连接打开 / setAutoCommit(false)」那一刻定下的，而是「第一条读」那一刻定下的；");
        Db.note("     之后 c2 再提交 333，c1 还是 444，直到自己 commit 后再读才是 333。");
        Db.note("     对照 RC：每条 SELECT 都是一份新快照（见 A 段 rc 从 1000 变 1100）。");
        Db.note("     MySQL InnoDB 的 ReadView 也说是「第一次快照读时创建」—— 实测 [待验]。");
    }

    // ------------------------------------------------------------------
    // D · 丢失更新
    // ------------------------------------------------------------------

    private static void lostUpdate() throws SQLException {
        Db.title("D 丢失更新：c1 读 1000 算出 1100 写回时，c2 已经改了 555 —— 谁覆盖谁 / 谁报错");
        List<String[]> rows = new ArrayList<>();
        int[] levels = {RC, RR, SER};
        String[] names = {"RC", "RR", "SER"};

        for (int i = 0; i < levels.length; i++) {
            String db = "w11mvcc_lost_" + names[i];
            try (Connection setup = Db.open(db)) {
                Db.seedAccount(setup);
            }
            int read;
            String outcome;
            try (Connection c1 = Db.open(db, levels[i]); Connection c2 = Db.open(db, RC)) {
                c1.setAutoCommit(false);
                read = Db.int1(c1, "SELECT balance FROM account WHERE id = 1");
                Db.exec(c2, "UPDATE account SET balance = 555 WHERE id = 1");   // autocommit 提交
                try {
                    Db.exec(c1, "UPDATE account SET balance = " + (read + 100) + " WHERE id = 1");
                    c1.commit();
                    outcome = "成功（写入 1100）";
                } catch (SQLException e) {
                    c1.rollback();
                    String msg = e.getMessage() == null ? "" : e.getMessage();
                    int cut = msg.indexOf(" Details:");
                    if (cut > 0) {
                        msg = msg.substring(0, cut);
                    }
                    outcome = "失败 " + e.getErrorCode() + " / " + e.getSQLState() + "：" + msg.trim();
                }
            }
            int finalValue;
            try (Connection fresh = Db.open(db, RC)) {
                finalValue = Db.int1(fresh, "SELECT balance FROM account WHERE id = 1");
            }
            String meaning = finalValue == 1100 ? "c2 的 555 被覆盖（丢失更新）" : "写冲突被挡住，555 还在";
            rows.add(new String[]{names[i], String.valueOf(read), outcome, String.valueOf(finalValue), meaning});
        }

        Db.table(new String[]{"级别（c1）", "c1 读到", "c1 写回 1100 的结果", "最终值", "含义"}, rows);
        Db.note("读法：RC 下 c1 写入成功、最终 1100 —— c2 提交的 555 没有任何人看见就没了，这是丢失更新；");
        Db.note("     RR / SER 下 c1 当场 40001（文案写 Deadlock detected，实际是同一行的写冲突，不是互相等锁的死锁），");
        Db.note("     最终保持 555。挡住不是免费的：业务代码里这个写要能被重试。");
        Db.note("     H2 的 RR 用快照 + 写冲突检测；MySQL InnoDB 的 RR 下 UPDATE 是当前读、会先等写锁，");
        Db.note("     等 c2 提交后再按 SET 表达式改 —— 这个交错在 MySQL 上可能照样 1100（[待验]，机制不同不能照搬）。");
    }

    // ------------------------------------------------------------------
    // 总账
    // ------------------------------------------------------------------

    private static void summary() {
        Db.title("总账 · MVCC 四个追问");
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"同一时刻能有几个版本？", "2 个（1000 与 1100）：提交后 RC 看 1100、RR 仍看 1000，直到 RR 自己提交"});
        rows.add(new String[]{"未提交的写，挡谁？", "不挡快照读（读 1000 不等锁）；挡写同一行与 FOR UPDATE（50200）；不挡改另一行"});
        rows.add(new String[]{"RR 快照何时定下？", "第一条读时：打开连接时别人先提交 444，首读就是 444；之后固定到事务结束"});
        rows.add(new String[]{"读旧值写回去会怎样？", "RC 覆盖成 1100（丢更新）；RR / SER 报 40001、留下 555"});
        Db.table(new String[]{"追问", "H2 2.2.224 实测读数"}, rows);
        Db.note("口径再钉一次：以上全部是 H2 2.2.224 的读数；行锁 / 间隙锁 / MySQL 的 ReadView 与 undo 版本链 ——");
        Db.note("「行锁、间隙锁」两格今天先不勾，等 MySQL 账号到位再实测，绝不拿 H2 的锁报错文案往下推。");
    }
}
