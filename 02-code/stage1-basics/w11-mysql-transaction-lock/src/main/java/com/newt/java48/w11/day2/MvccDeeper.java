package com.newt.java48.w11.day2;

import com.newt.java48.w11.support.Db;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * W11 Day 2 · MVCC 再深一层：一个事务里同时存在哪几个视角、当前读撞上快照会怎样、快照到底什么时候定。
 *
 * <p>Day 1 回答的是「几个版本并存 / 谁被挡住 / 快照首读定 / 丢更新」；
 * 今天把同一组问题往边缘推：
 * <pre>
 *   A  一个事务里的三个视角：读自己的写、别人的提交看不到、回滚后下一条语句是新事务
 *   B  当前读撞上快照：RR 事务的 FOR UPDATE 碰到「快照之后别人提交过的行」会怎样
 *   C  写冲突的范围：只针对被改过的那一行，还是整张表 / 整个事务？
 *   D  快照到底谁定：setAutoCommit(false) 不算、第一条 SELECT 才算，还是第一条写也算？
 * </pre>
 *
 * <p><b>口径：H2 2.2.224 内存库实测；</b>InnoDB 的 ReadView / undo 版本链 / 行锁行为全部 [待验]，
 * 两者不同的地方在下面每段的「读法」里单独标出来，不拿 H2 的数字当 MySQL 的结论。
 */
public class MvccDeeper {

    private static final int RC = Connection.TRANSACTION_READ_COMMITTED;
    private static final int RR = Connection.TRANSACTION_REPEATABLE_READ;

    public static void main(String[] args) throws Exception {
        try (Connection meta = Db.open("w11mvcc2_meta")) {
            Db.note("W11 Day 2 · MVCC 再深一层（H2 " + meta.getMetaData().getDatabaseProductVersion()
                    + " 内存库；每段一个独立库）");
            Db.note("底座：account 两行 alice=1000 / bob=1000；c1 是待测的事务连接，w 是别人（autocommit）；每段都先读到快照再让别人改");
            Db.note("口径：H2 2.2.224 实测；InnoDB 的 ReadView / 版本链 / 当前读行为不同之处标 [待验]");
        }

        threeViews();
        currentReadMeetsSnapshot();
        conflictScope();
        whoSetsSnapshot();
        summary();
    }

    // ------------------------------------------------------------------
    // A · 一个事务里的三个视角
    // ------------------------------------------------------------------

    private static void threeViews() throws SQLException {
        Db.title("A 一个事务里的三个视角：自己改的读得到，别人已提交的看不见，回滚后下一条语句是新事务");
        String db = "w11mvcc2_a";
        try (Connection setup = Db.open(db)) {
            Db.seedAccount(setup);
        }

        List<String[]> rows = new ArrayList<>();
        try (Connection c1 = Db.open(db, RR);
             Connection w = Db.open(db, RC);
             Connection watch = Db.open(db, RC)) {
            c1.setAutoCommit(false);

            // 1) 首读：快照定下
            int c1Id1 = Db.int1(c1, "SELECT balance FROM account WHERE id = 1");
            int c1Id2 = Db.int1(c1, "SELECT balance FROM account WHERE id = 2");
            int watchId1 = Db.int1(watch, "SELECT balance FROM account WHERE id = 1");
            int watchId2 = Db.int1(watch, "SELECT balance FROM account WHERE id = 2");
            rows.add(new String[]{"1 首读（快照定下）", String.valueOf(c1Id1), String.valueOf(c1Id2),
                    String.valueOf(watchId1), String.valueOf(watchId2)});

            // 2) c1 自己改 id2，未提交
            Db.exec(c1, "UPDATE account SET balance = 800 WHERE id = 2");
            c1Id1 = Db.int1(c1, "SELECT balance FROM account WHERE id = 1");
            c1Id2 = Db.int1(c1, "SELECT balance FROM account WHERE id = 2");
            watchId1 = Db.int1(watch, "SELECT balance FROM account WHERE id = 1");
            watchId2 = Db.int1(watch, "SELECT balance FROM account WHERE id = 2");
            rows.add(new String[]{"2 c1 改 id2=800 未提交", String.valueOf(c1Id1), String.valueOf(c1Id2),
                    String.valueOf(watchId1), String.valueOf(watchId2)});

            // 3) 别人 w 改 id1 并提交
            Db.exec(w, "UPDATE account SET balance = 555 WHERE id = 1");
            c1Id1 = Db.int1(c1, "SELECT balance FROM account WHERE id = 1");
            c1Id2 = Db.int1(c1, "SELECT balance FROM account WHERE id = 2");
            watchId1 = Db.int1(watch, "SELECT balance FROM account WHERE id = 1");
            watchId2 = Db.int1(watch, "SELECT balance FROM account WHERE id = 2");
            rows.add(new String[]{"3 w 改 id1=555 并提交", String.valueOf(c1Id1), String.valueOf(c1Id2),
                    String.valueOf(watchId1), String.valueOf(watchId2)});

            // 4) c1 回滚后再读：下一条 SELECT 是新事务
            c1.rollback();
            c1Id1 = Db.int1(c1, "SELECT balance FROM account WHERE id = 1");
            c1Id2 = Db.int1(c1, "SELECT balance FROM account WHERE id = 2");
            watchId1 = Db.int1(watch, "SELECT balance FROM account WHERE id = 1");
            watchId2 = Db.int1(watch, "SELECT balance FROM account WHERE id = 2");
            rows.add(new String[]{"4 c1 ROLLBACK 后再读", String.valueOf(c1Id1), String.valueOf(c1Id2),
                    String.valueOf(watchId1), String.valueOf(watchId2)});
        }

        Db.table(new String[]{"时刻", "c1.id1", "c1.id2", "旁观.id1", "旁观.id2"}, rows);

        Db.note("读法：");
        Db.note("  1) 第 2 行：c1 自己改的 id2 立刻读到 800，没改的 id1 仍是 1000 —— 事务看到的是「自己的改动 + 一份定住的旧快照」。");
        Db.note("  2) 第 3 行：w 已经把 id1 改成 555 并提交了，c1 还是读到 1000（RR 快照不变）；旁观看到 555。");
        Db.note("  3) 第 4 行：ROLLBACK 之后 c1 下一条 SELECT 是新事务，一读就是 555 —— 不是「回到旧快照」；");
        Db.note("     id2 也回到 1000（未提交的 800 跟着回滚没了）。commit 之后同理，下一条语句重新取快照。");
    }

    // ------------------------------------------------------------------
    // B · 当前读撞上快照
    // ------------------------------------------------------------------

    private static void currentReadMeetsSnapshot() throws SQLException {
        Db.title("B 当前读撞上快照：RR 事务里别人先提交了 555，这时 FOR UPDATE 读哪一版？");
        String[] rr = currentReadProbe("w11mvcc2_b_rr", RR);
        String[] rc = currentReadProbe("w11mvcc2_b_rc", RC);

        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"首读 id1", rr[0], rc[0]});
        rows.add(new String[]{"w 提交 555 后 · 普通 SELECT", rr[1], rc[1]});
        rows.add(new String[]{"SELECT ... FOR UPDATE（当前读）", rr[2], rc[2]});
        rows.add(new String[]{"FOR UPDATE 之后 · 普通 SELECT", rr[3], rc[3]});
        rows.add(new String[]{"commit 结果", rr[4], rc[4]});
        rows.add(new String[]{"commit 后再读", rr[5], rc[5]});
        Db.table(new String[]{"步骤", "RR 事务（c1）", "RC 事务（c1）"}, rows);

        Db.note("读法：");
        Db.note("  1) RC：每条语句取一份新快照，w 提交 555 之后普通 SELECT 就是 555，FOR UPDATE 也是 555。");
        Db.note("  2) RR：快照定在 1000。w 提交 555 之后普通 SELECT 仍是 1000；可轮到 FOR UPDATE（当前读，要读最新已提交版本）时，");
        Db.note("     H2 直接报 40001「Deadlock detected」—— 一行被快照之后的别人提交改过，当前读就被拒（还是快照写冲突那一类，没有互等）。");
        Db.note("  3) 被拒之后事务没作废：下一条普通 SELECT 还是 1000，commit 也成功，commit 后再读才是 555。");
        Db.note("  4) MySQL InnoDB 的 RR 下 FOR UPDATE 是当前读，直接读到最新已提交的 555、不会报错 —— H2 这一条行为与 InnoDB 不同 [待验]。");
    }

    /**
     * 在一套新库上跑一遍 B 段流程，返回 6 个读数（首读 / 提交后普通 SELECT / FOR UPDATE / 之后普通 SELECT / commit / commit 后读）。
     */
    private static String[] currentReadProbe(String db, int level) throws SQLException {
        try (Connection setup = Db.open(db)) {
            Db.seedAccount(setup);
        }
        String[] r = new String[6];
        try (Connection c1 = Db.open(db, level);
             Connection w = Db.open(db, RC)) {
            c1.setAutoCommit(false);
            r[0] = String.valueOf(Db.int1(c1, "SELECT balance FROM account WHERE id = 1"));
            Db.exec(w, "UPDATE account SET balance = 555 WHERE id = 1");
            r[1] = String.valueOf(Db.int1(c1, "SELECT balance FROM account WHERE id = 1"));
            try {
                r[2] = String.valueOf(Db.int1(c1, "SELECT balance FROM account WHERE id = 1 FOR UPDATE"));
            } catch (SQLException e) {
                r[2] = "失败 " + e.getErrorCode() + " " + shortMsg(e);
            }
            r[3] = String.valueOf(Db.int1(c1, "SELECT balance FROM account WHERE id = 1"));
            try {
                c1.commit();
                r[4] = "成功";
            } catch (SQLException e) {
                r[4] = "失败 " + e.getErrorCode();
            }
            r[5] = String.valueOf(Db.int1(c1, "SELECT balance FROM account WHERE id = 1"));
        }
        return r;
    }

    // ------------------------------------------------------------------
    // C · 写冲突的范围
    // ------------------------------------------------------------------

    private static void conflictScope() throws SQLException {
        Db.title("C 写冲突的范围：别人改的是另一行 vs 同一行，RR 与 RC 各是什么结果");
        List<String[]> rows = new ArrayList<>();

        // 1) RR · w 改的是另一行（id2），c1 写 id1
        rows.addAll(rowFor("w11mvcc2_c1", RR, 2, "RR · w 改的是 id2"));
        // 2) RR · w 改的是同一行（id1），c1 写 id1
        rows.addAll(rowFor("w11mvcc2_c2", RR, 1, "RR · w 改的是 id1"));
        // 3) RC · w 改的是同一行（id1），c1 写 id1
        rows.addAll(rowFor("w11mvcc2_c3", RC, 1, "RC · w 改的是 id1"));

        Db.table(new String[]{"级别与交错", "c1 写 id1=1100 的结果", "最终 id1", "最终 id2", "说明"}, rows);

        Db.note("读法：");
        Db.note("  1) 冲突的判据是「我要写的这一行，在我快照定下之后有没有别人提交过」，粒度是行 —— 不是表，也不是整个事务。");
        Db.note("     第 1 行：w 改的是 id2，c1 写 id1 照常成功，两笔提交都在（1100 / 555）。");
        Db.note("  2) 第 2 行：w 改的就是 id1，RR 下 c1 写同一行报 40001（文案还是 Deadlock detected，实为快照写冲突），最终留 555。");
        Db.note("     整条 UPDATE 被拒，事务跟着回滚，但没碰过的 id2 还是 1000 —— 不存在「一行冲突整张表锁住」。");
        Db.note("  3) 第 3 行：RC 下同样交错成功，c1 把 555 覆盖成 1100（就是 Day 1 D 的丢失更新）。");
        Db.note("  4) MySQL InnoDB 的 RR 下 UPDATE 是当前读：c1 先等 w 的写锁，等 w 提交后按新值改，结果可能照样 1100 [待验]。");
    }

    /** 跑一种交错：c1 先读两行定快照；w 改 wRow 并提交；c1 写 id1=1100；返回一行表格数据。 */
    private static List<String[]> rowFor(String db, int level, int wRow, String label) throws SQLException {
        try (Connection setup = Db.open(db)) {
            Db.seedAccount(setup);
        }
        String outcome;
        try (Connection c1 = Db.open(db, level);
             Connection w = Db.open(db, RC);
             Connection watch = Db.open(db, RC)) {
            c1.setAutoCommit(false);
            Db.int1(c1, "SELECT balance FROM account WHERE id = 1");
            Db.int1(c1, "SELECT balance FROM account WHERE id = 2");
            Db.exec(w, "UPDATE account SET balance = 555 WHERE id = " + wRow);
            try {
                Db.exec(c1, "UPDATE account SET balance = 1100 WHERE id = 1");
                c1.commit();
                outcome = "成功";
            } catch (SQLException e) {
                c1.rollback();
                outcome = "失败 " + e.getErrorCode() + " " + shortMsg(e);
            }
            String id1 = String.valueOf(Db.int1(watch, "SELECT balance FROM account WHERE id = 1"));
            String id2 = String.valueOf(Db.int1(watch, "SELECT balance FROM account WHERE id = 2"));
            String meaning = outcome.startsWith("成功")
                    ? (wRow == 1 ? "c1 覆盖了 555（丢失更新）" : "w 改的是另一行，没碰过的行照写")
                    : "同一行被改过 → 挡住";
            List<String[]> one = new ArrayList<>();
            one.add(new String[]{label, outcome, id1, id2, meaning});
            return one;
        }
    }

    // ------------------------------------------------------------------
    // D · 快照谁定
    // ------------------------------------------------------------------

    private static void whoSetsSnapshot() throws SQLException {
        Db.title("D 快照谁定：第一条语句是 UPDATE 不是 SELECT 时，快照算哪一刻的？");
        String[] rr = setSnapshotProbe("w11mvcc2_d_rr", RR);
        String[] rc = setSnapshotProbe("w11mvcc2_d_rc", RC);

        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"第一条语句 UPDATE id2=800（还没 SELECT）", "- / 800", "- / 800"});
        rows.add(new String[]{"w 提交 id1=555 之后 · 第一次 SELECT", rr[0] + " / " + rr[1], rc[0] + " / " + rc[1]});
        rows.add(new String[]{"commit 后再读 id1", rr[2], rc[2]});
        Db.table(new String[]{"步骤", "RR 事务（c1）", "RC 事务（c1）"}, rows);

        Db.note("读法：");
        Db.note("  1) RR 事务的第一条语句是 UPDATE（不是 SELECT），之后 w 才提交 555；c1 第一次 SELECT 读 id1 仍是 1000 ——");
        Db.note("     说明快照在第一条 SQL 执行时就定了，写也算一条语句；不是等第一条 SELECT，更不是 setAutoCommit(false)（Day 1 C 已证）。");
        Db.note("  2) RC 每条 SQL 新快照，所以第一次 SELECT 直接看到 555。");
        Db.note("  3) Day 1 C 说的「快照在第一条读时定下」要补一句：当时事务里还没发过任何 SQL，第一条读 = 第一条语句；");
        Db.note("     今天补上「第一条是写」的情况 —— 写也把快照钉住了。");
        Db.note("  4) MySQL InnoDB 的 ReadView 在第一条一致性读时创建，先 UPDATE 再 SELECT 会不会看到中间的提交 [待验]。");
    }

    /** RR/RC 同一条流水：先 UPDATE id2=800，w 提交 id1=555，再第一次 SELECT；返回 [id1, id2, commit后id1]。 */
    private static String[] setSnapshotProbe(String db, int level) throws SQLException {
        try (Connection setup = Db.open(db)) {
            Db.seedAccount(setup);
        }
        try (Connection c1 = Db.open(db, level);
             Connection w = Db.open(db, RC)) {
            c1.setAutoCommit(false);
            Db.exec(c1, "UPDATE account SET balance = 800 WHERE id = 2");
            Db.exec(w, "UPDATE account SET balance = 555 WHERE id = 1");
            int id1 = Db.int1(c1, "SELECT balance FROM account WHERE id = 1");
            int id2 = Db.int1(c1, "SELECT balance FROM account WHERE id = 2");
            c1.commit();
            int after = Db.int1(c1, "SELECT balance FROM account WHERE id = 1");
            return new String[]{String.valueOf(id1), String.valueOf(id2), String.valueOf(after)};
        }
    }

    // ------------------------------------------------------------------
    // 总账
    // ------------------------------------------------------------------

    private static void summary() {
        Db.title("总账 · MVCC 再深一层的四个追问（H2 2.2.224 实测）");
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"一个事务里能看到几个版本？", "自己的改动 + 一份定住的快照：自改 id2 读到 800，w 已提交的 id1=555 仍读 1000；rollback 后下一条语句是新事务（读 555）"});
        rows.add(new String[]{"RR 的当前读撞上快照？", "w 快照后提交 555 → 普通 SELECT 1000；FOR UPDATE 报 40001（H2 拒绝，不是互等）；commit 仍成功（InnoDB 会读 555，[待验]）"});
        rows.add(new String[]{"写冲突按行还是按表？", "按行：w 改 id2 时 c1 写 id1 成功（1100/555）；w 改 id1 时 c1 写 id1 报 40001 留 555（RC 下成功 1100）"});
        rows.add(new String[]{"快照由哪条语句定？", "事务里第一条 SQL（写也算）：先 UPDATE 再 SELECT，首读仍是 1000（不是 555）；只有 setAutoCommit(false) 不算"});
        Db.table(new String[]{"追问", "H2 2.2.224 实测读数"}, rows);
        Db.note("口径：以上全部 H2 2.2.224 内存库实测；InnoDB 的 ReadView、当前读、写锁等待/重试、undo 版本链 ——");
        Db.note("凡与 H2 不同处已标 [待验]，等 MySQL 账号按 w11 的 mysql-verify.sql 补跑。");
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
        m = m.replace('\n', ' ').replace('\r', ' ').trim();
        return m;
    }
}
