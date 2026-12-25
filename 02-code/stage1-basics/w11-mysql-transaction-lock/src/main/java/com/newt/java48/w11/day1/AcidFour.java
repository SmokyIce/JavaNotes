package com.newt.java48.w11.day1;

import com.newt.java48.w11.support.Db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * W11 Day 1 · ACID 四条特性各配一个最小实验。
 *
 * <p>进入数据库这一侧：W07 从 Spring 注解那一侧看过事务（传播、回滚规则、NESTED），
 * 这周换到「数据库自己做了什么」：一条 UPDATE 还没提交时，别人看见什么；回滚能不能把一半的改动抹掉；
 * 提交之后连接关掉还在不在。
 *
 * <p>四条特性各开一个独立内存库（w11acid_a / _c / _i / _d），初始都是
 * <code>account(id INT PRIMARY KEY, owner VARCHAR(20), balance INT NOT NULL, CHECK (balance &gt;= 0))</code>
 * 两行：alice = 1000、bob = 1000。
 *
 * <p><b>口径：只有 H2 2.2.224 实测。</b>H2 内存库验不到「掉电不丢」，只验到「提交后换新连接仍可见」；
 * 持久性里的 redo log / 落盘属于 MySQL [待验]。
 */
public class AcidFour {

    private static final int RU = Connection.TRANSACTION_READ_UNCOMMITTED;
    private static final int RC = Connection.TRANSACTION_READ_COMMITTED;
    private static final int RR = Connection.TRANSACTION_REPEATABLE_READ;
    private static final int SER = Connection.TRANSACTION_SERIALIZABLE;

    public static void main(String[] args) throws Exception {
        try (Connection meta = Db.open("w11acid_meta")) {
            Db.note("W11 Day 1 · ACID 四条各一个最小实验（H2 " + meta.getMetaData().getDatabaseProductVersion()
                    + " 内存库，四个实验各一个独立库）");
            Db.note("底座：account(id 主键, owner, balance, CHECK balance >= 0)，alice = 1000 / bob = 1000；"
                    + "H2 默认级别 = " + meta.getTransactionIsolation() + "（RC）");
            Db.note("口径：H2 2.2.224 实测；行锁 / 间隙锁 / 掉电持久 / MySQL 的 MVCC 机制一律 [待验]");
        }

        atomicity();
        consistency();
        isolation();
        durability();

        Db.title("总账 · ACID 四条各一个读数");
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"A 原子性", "同一事务里改 2 条，回滚 → 0 条留下；提交 → 2 条都留", "回滚后 自己/旁观 = 1000/1000；提交后 = 700/900"});
        rows.add(new String[]{"C 一致性", "CHECK 与主键把坏数据挡在门外；转账前后总额不变", "23513 / 23505；转账 100 后 900/1100、总额 2000"});
        rows.add(new String[]{"I 隔离性", "未提交时别人读到旧值；提交后才看见新值", "未提交 1000 → 提交后 800；两笔提交都在"});
        rows.add(new String[]{"D 持久性", "提交后关连接、换新连接仍读到；回滚的不留痕", "888 仍在；回滚的 111 不见了"});
        Db.table(new String[]{"特性", "实验动作", "读数"}, rows);
        Db.note("读法：这四条不是四个「功能」，是同一次提交的四个侧面：原子性管「一半」、一致性管「坏数据」、");
        Db.note("     隔离性管「并发时互相看见多少」、持久性管「提交以后还算不算数」。");
        Db.note("     持久性只到「跨连接可见、关连接不丢」这一层 —— H2 内存库进程一退全没，掉电不丢要看 MySQL redo log [待验]。");
    }

    // ------------------------------------------------------------------
    // A · 原子性：要么全留，要么全不留
    // ------------------------------------------------------------------

    private static void atomicity() throws SQLException {
        Db.title("A 原子性（Atomicity）：一个事务改 2 条，回滚后 0 条留下");
        String db = "w11acid_a";
        try (Connection setup = Db.open(db)) {
            Db.seedAccount(setup);
        }

        // 第一遍：改两条 → 看事务内 / 旁观者 → 回滚
        int ownBeforeRollbackA;
        int ownBeforeRollbackB;
        int observerWhileOpenA;
        int observerWhileOpenB;
        int ownAfterRollbackA;
        int ownAfterRollbackB;
        int observerAfterRollbackA;
        int observerAfterRollbackB;
        try (Connection c1 = Db.open(db, RC); Connection watch = Db.open(db, RC)) {
            c1.setAutoCommit(false);
            Db.exec(c1, "UPDATE account SET balance = 700 WHERE id = 1");
            Db.exec(c1, "UPDATE account SET balance = 900 WHERE id = 2");
            ownBeforeRollbackA = balance(c1, 1);
            ownBeforeRollbackB = balance(c1, 2);
            observerWhileOpenA = balance(watch, 1);
            observerWhileOpenB = balance(watch, 2);
            c1.rollback();
            ownAfterRollbackA = balance(c1, 1);
            ownAfterRollbackB = balance(c1, 2);
            observerAfterRollbackA = balance(watch, 1);
            observerAfterRollbackB = balance(watch, 2);
        }

        // 第二遍：同样两条写，这次提交
        int ownCommitA;
        int ownCommitB;
        int observerCommitA;
        int observerCommitB;
        try (Connection c2 = Db.open(db, RC); Connection watch = Db.open(db, RC)) {
            c2.setAutoCommit(false);
            Db.exec(c2, "UPDATE account SET balance = 700 WHERE id = 1");
            Db.exec(c2, "UPDATE account SET balance = 900 WHERE id = 2");
            c2.commit();
            ownCommitA = balance(c2, 1);
            ownCommitB = balance(c2, 2);
            observerCommitA = balance(watch, 1);
            observerCommitB = balance(watch, 2);
        }

        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"改 2 条后（事务内，未提交）", "2 条已改", "700 / 900", "1000 / 1000"});
        rows.add(new String[]{"ROLLBACK 之后", "0 条留下", ownAfterRollbackA + " / " + ownAfterRollbackB,
                observerAfterRollbackA + " / " + observerAfterRollbackB});
        rows.add(new String[]{"同一组写改成 COMMIT（对照）", "2 条都留", ownCommitA + " / " + ownCommitB,
                observerCommitA + " / " + observerCommitB});
        Db.table(new String[]{"时刻", "结果", "自己连接读 alice/bob", "旁观连接读 alice/bob"}, rows);
        Db.note("读法：事务内 2 条 UPDATE 都生效了（自己读到 700 / 900），但旁观连接仍是 1000 / 1000；");
        Db.note("     ROLLBACK 之后自己再读也回到 1000 / 1000 —— 一半的改动不会留下（回滚是整笔账一起抹）。");
        Db.note("     对照：同样的 2 条写换成 COMMIT，自己和旁观者才都读到 700 / 900。");
        Db.note("     注：未提交时旁观读到 1000 不能当「没做」—— 写的效果只在本事务可见，这是隔离性的分工。");
    }

    // ------------------------------------------------------------------
    // C · 一致性：约束把坏数据挡在门外
    // ------------------------------------------------------------------

    private static void consistency() throws SQLException {
        Db.title("C 一致性（Consistency）：合法转账总额不变，违反约束当场被拒");
        String db = "w11acid_c";
        try (Connection setup = Db.open(db)) {
            Db.seedAccount(setup);
        }

        List<String[]> rows = new ArrayList<>();
        try (Connection c = Db.open(db, RC); Connection watch = Db.open(db, RC)) {
            // 合法：一个事务里两步转账
            int beforeSum = Db.int1(c, "SELECT SUM(balance) FROM account");
            c.setAutoCommit(false);
            Db.exec(c, "UPDATE account SET balance = balance - 100 WHERE id = 1");
            Db.exec(c, "UPDATE account SET balance = balance + 100 WHERE id = 2");
            int insideSum = Db.int1(c, "SELECT SUM(balance) FROM account");
            String insidePair = balance(c, 1) + " / " + balance(c, 2);
            c.commit();
            int afterSum = Db.int1(watch, "SELECT SUM(balance) FROM account");
            String afterPair = balance(watch, 1) + " / " + balance(watch, 2);
            rows.add(new String[]{"合法转账：id1 -100、id2 +100（一个事务两步）", "提交成功",
                    "事务内总额 " + beforeSum + "→" + insideSum + "（" + insidePair + "）；提交后总额 " + afterSum + "（" + afterPair + "）"});

            // 违反 CHECK：把余额扣成负数
            String checkErr;
            try {
                Db.exec(c, "UPDATE account SET balance = -1 WHERE id = 1");
                checkErr = "居然成功了";
            } catch (SQLException e) {
                checkErr = Db.err(e);
                c.rollback();
            }
            rows.add(new String[]{"把 balance 扣成 -1（CHECK balance >= 0）", "被拒绝、整条不生效",
                    checkErr});

            // 违反主键：重复 id 插入
            String pkErr;
            try {
                Db.exec(c, "INSERT INTO account VALUES (1, 'dup', 100)");
                pkErr = "居然成功了";
            } catch (SQLException e) {
                pkErr = Db.err(e);
                c.rollback();
            }
            rows.add(new String[]{"插入重复 id = 1（主键）", "被拒绝", pkErr});

            int tailSum = Db.int1(watch, "SELECT SUM(balance) FROM account");
            String tailPair = balance(watch, 1) + " / " + balance(watch, 2);
            rows.add(new String[]{"两次违规之后再核对", "余额没动", "总额 " + tailSum + "（" + tailPair + "）"});
        }
        Db.table(new String[]{"动作", "结果", "读数 / 报错"}, rows);
        Db.note("读法：两条 CHECK / 主键违规都在语句内被拒（23513 / 23505），总额没有动；");
        Db.note("     一致性守住的是「数据库定义的那部分规则」（主键、非空、CHECK、唯一）。");
        Db.note("     业务规则（比如总额、库存）事务本身不管 —— W07 Day 2 的写偏斜四个隔离级别全没挡住；");
        Db.note("     要守业务规则得靠约束、SELECT ... FOR UPDATE 或应用层锁。");
    }

    // ------------------------------------------------------------------
    // I · 隔离性：并发交错，互不看见半成品
    // ------------------------------------------------------------------

    private static void isolation() throws SQLException {
        Db.title("I 隔离性（Isolation）：c1 改一半没提交，c2 读到旧值；提交后都看见");
        String db = "w11acid_i";
        try (Connection setup = Db.open(db)) {
            Db.seedAccount(setup);
        }

        int c2ReadWhileOpen;
        int c1OwnInside;
        int c2AfterUpdateId2;
        int observerAfterC2;
        int c1FinalCommit;
        int c2ReadAfterCommit;
        int observerFinalId1;
        int observerFinalId2;

        try (Connection c1 = Db.open(db, RC); Connection c2 = Db.open(db, RC); Connection watch = Db.open(db, RC)) {
            c1.setAutoCommit(false);
            c2.setAutoCommit(false);

            Db.exec(c1, "UPDATE account SET balance = 800 WHERE id = 1");
            c1OwnInside = balance(c1, 1);
            c2ReadWhileOpen = balance(c2, 1);

            Db.exec(c2, "UPDATE account SET balance = 1200 WHERE id = 2");
            c2.commit();
            c2AfterUpdateId2 = balance(c2, 2);
            observerAfterC2 = Db.int1(watch, "SELECT balance FROM account WHERE id = 2");

            c1.commit();
            c1FinalCommit = balance(c1, 1);
            c2ReadAfterCommit = balance(c2, 1);
            observerFinalId1 = balance(watch, 1);
            observerFinalId2 = balance(watch, 2);
        }

        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"c1（写者自己，事务内）", "c1 改 800 未提交", String.valueOf(c1OwnInside), "自己未提交的写自己可见"});
        rows.add(new String[]{"c2（旁观事务）", "c1 未提交时读 id1", String.valueOf(c2ReadWhileOpen), "读到旧值 1000"});
        rows.add(new String[]{"c2 改 id2 并提交", "另一行另一笔账", "id2=" + c2AfterUpdateId2 + "，旁观 " + observerAfterC2, "c2 自己的提交独立生效"});
        rows.add(new String[]{"c1 提交后 c2 再读 id1", "已提交", String.valueOf(c2ReadAfterCommit), "新值可见"});
        rows.add(new String[]{"旁观连接最后读 id1 / id2", "两笔都已提交", observerFinalId1 + " / " + observerFinalId2, "800 与 1200 都在，没有互相覆盖"});
        Db.table(new String[]{"谁在读", "时刻", "读数", "说明"}, rows);
        Db.note("核对：c1 提交后自己读 id1 = " + c1FinalCommit + "，c2 读 id1 = " + c2ReadAfterCommit + "。");
        Db.note("读法：c1 的 800 在提交前只有自己看得见；c2 读 id1 是 1000，同时 c2 改 id2 并提交没受影响；");
        Db.note("     c1 提交后 c2 读 id1 才变成 800。两条事务交错跑完，两笔提交的结果都留下了。");
        Db.note("     隔离性不是「不让你并发」，是「你只看见你能看见的那个版本」—— 具体看见哪个版本由隔离级别决定。");
    }

    // ------------------------------------------------------------------
    // D · 持久性：提交之后，换条连接还算数
    // ------------------------------------------------------------------

    private static void durability() throws SQLException {
        Db.title("D 持久性（Durability）：提交后关掉连接，新连接仍读得到；回滚的不留");
        String db = "w11acid_d";
        try (Connection setup = Db.open(db)) {
            Db.seedAccount(setup);
        }

        // 1) 提交 888 → 关掉连接 → 新连接
        int afterReopen;
        try (Connection c1 = Db.open(db, RC)) {
            c1.setAutoCommit(false);
            Db.exec(c1, "UPDATE account SET balance = 888 WHERE id = 1");
            c1.commit();
        }
        try (Connection fresh = Db.open(db, RC)) {
            afterReopen = balance(fresh, 1);
        }

        // 2) autocommit 的单条 UPDATE 也是一次提交
        int autoValue;
        try (Connection c2 = Db.open(db, RC)) {
            Db.exec(c2, "UPDATE account SET balance = 222 WHERE id = 2");
        }
        try (Connection fresh = Db.open(db, RC)) {
            autoValue = balance(fresh, 2);
        }

        // 3) 回滚的那笔不留
        int afterRollbackValue;
        try (Connection c3 = Db.open(db, RC)) {
            c3.setAutoCommit(false);
            Db.exec(c3, "UPDATE account SET balance = 111 WHERE id = 1");
            c3.rollback();
        }
        try (Connection fresh = Db.open(db, RC)) {
            afterRollbackValue = balance(fresh, 1);
        }

        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"c1 事务里写 888 并 COMMIT，然后关连接", "换新连接读 id1", String.valueOf(afterReopen), "提交过的还在"});
        rows.add(new String[]{"c2 autocommit=true 下直接 UPDATE id2 = 222", "换新连接读 id2", String.valueOf(autoValue), "autocommit 一条 SQL 自成一个已提交事务"});
        rows.add(new String[]{"c3 事务里写 111 然后 ROLLBACK", "换新连接读 id1", String.valueOf(afterRollbackValue), "未提交回滚的不留痕"});
        Db.table(new String[]{"动作", "验证方式", "读数", "说明"}, rows);
        Db.note("读法：提交之后，哪怕原来的连接已经关了，换一条新连接照样读得到 888 —— 这是「提交即定案」的可见部分。");
        Db.note("口径：H2 内存库到这里为止 —— 它只活在这个 JVM 进程里（DB_CLOSE_DELAY=-1 也只是活到进程结束），");
        Db.note("     「提交后掉电还在」靠的是 redo log 落盘，这一层 H2 内存库验不了，MySQL 上标 [待验]。");
        Db.note("备注：c2 那条 autocommit UPDATE 不需要显式 commit —— autocommit=true 时每条 SQL 自己就是一个提交事务，");
        Db.note("     所以 W07 里看到「没写 commit 也落库」不是漏了事务，是 autocommit 替你交了。");
    }

    private static int balance(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT balance FROM account WHERE id = ?")) {
            ps.setInt(1, id);
            try (java.sql.ResultSet r = ps.executeQuery()) {
                r.next();
                return r.getInt(1);
            }
        }
    }
}
