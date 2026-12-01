package com.newt.java48.w07.day1;

import com.newt.java48.w07.day1.support.CountingTxManager;
import com.newt.java48.w07.day1.support.Db;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * 事务的最小闭环：从「一条 JDBC 连接」到「一个 TransactionTemplate」。
 *
 * <p>W06 已经证明过「拦截器进没进」是代理那一层的事。今天先把代理摘掉，
 * 只问最朴素的问题：<b>一段数据从「写下去」到「别人看得见」中间隔了什么？</b>
 *
 * <pre>
 *   A  autocommit=true      每条语句自成一个事务 —— 写下去就没回头路
 *   B  autocommit=false     commit 之前，旁观者看不到
 *   C  rollback             没 commit 的东西不是「慢一点出现」，是「从来没存在」
 *   D  TransactionTemplate  正常返回 -> 提交
 *   E  TransactionTemplate  RuntimeException -> 回滚
 *   F  TransactionTemplate  受检异常 -> 也回滚（catch 的是 Throwable）
 * </pre>
 *
 * <p>F 是今天第一处反直觉：<b>同一个受检异常，{@code TransactionTemplate} 会回滚，
 * {@code @Transactional} 不会</b>。因为前者的 catch 写的是 {@code Throwable}，
 * 后者的 {@code rollbackOn(Throwable)} 只认 {@code RuntimeException} 和 {@code Error}。
 * 对照实验在 {@link TxShapeRecheck} 的 S4 / S5。
 */
public class TxBasics {

    private static final DataSource DS = Db.ds();

    public static void main(String[] args) throws Exception {
        System.out.println("TxBasics · 事务最小闭环（H2 内存库 + 真 DataSourceTransactionManager）");
        System.out.println("库：" + Db.URL);
        System.out.println("初始：account 两行（alice / bob 各 1000）");
        System.out.println();

        sectionA();
        sectionB();
        sectionC();
        sectionD();
        sectionE();
        sectionF();

        System.out.println();
        System.out.println("一句话：事务不是「写得快」，是「要么全在、要么全不在」——");
        System.out.println("而这条界线是由 commit 的位置划出来的，不是由注解。");
    }

    // ---------------------------------------------------------------- A

    private static void sectionA() throws SQLException {
        System.out.println("== A 裸 JDBC：autocommit = true ==");
        Db.reset();
        try (Connection c = DS.getConnection()) {
            System.out.println("  connection.getAutoCommit() = " + c.getAutoCommit());
            Db.insert(c, 10, "carol", 500);
            System.out.println("  插入 id=10，既不 commit 也不 rollback");
        }
        System.out.println("  旁观者（新连接）看到的行数 = " + Db.count() + "    <- 立刻可见，3");
        System.out.println("  -> 每条语句自成一个事务。『忘记提交』这种事在 autocommit 下根本不会发生，");
        System.out.println("     所以裸 JDBC 最危险的不是漏提交，是**没有边界**：第二条语句失败时，第一条已经落地了。");
        System.out.println();
    }

    // ---------------------------------------------------------------- B

    private static void sectionB() throws SQLException {
        System.out.println("== B autocommit=false：commit 才是那条线 ==");
        Db.reset();
        try (Connection c = DS.getConnection()) {
            c.setAutoCommit(false);
            System.out.println("  setAutoCommit(false)");
            Db.insert(c, 11, "carol", 500);
            System.out.println("  插入 id=11 之后、commit 之前：");
            System.out.println("    同一连接看到 = " + Db.countOn(c) + "    <- 自己看得见（3）");
            System.out.println("    旁观者看到   = " + Db.count() + "    <- 别人看不见（2）");
            c.commit();
            System.out.println("  commit 之后，旁观者看到 = " + Db.count() + "    <- 3");
        }
        System.out.println("  -> 事务 = 把若干语句圈成一段，commit 之前谁也别想看。");
        System.out.println("     「自己看得见、别人看不见」这一条，就是隔离性的最小可观察形态。");
        System.out.println();
    }

    // ---------------------------------------------------------------- C

    private static void sectionC() throws SQLException {
        System.out.println("== C rollback：数据从未存在过 ==");
        Db.reset();
        try (Connection c = DS.getConnection()) {
            c.setAutoCommit(false);
            Db.insert(c, 12, "carol", 500);
            int beforeRollback = Db.countOn(c);
            c.rollback();
            System.out.println("  rollback 之前同一连接看到 = " + beforeRollback + "，rollback 之后 = "
                    + Db.countOn(c));
        }
        System.out.println("  旁观者看到 = " + Db.count() + "    <- 2，一行都没多");
        System.out.println("  -> rollback 不是「删掉」，是「当作没写过」：连自增 id 都可能被回收。");
        System.out.println();
    }

    // ---------------------------------------------------------------- D / E / F
    // 前三段是手写 JDBC，从 D 起换成 TransactionTemplate —— 差别只有一个：commit / rollback 谁来调。

    private static void sectionD() {
        System.out.println("== D TransactionTemplate：正常返回 -> 提交 ==");
        Timing t = runTemplate(status -> {
            insertCurrentTx(13, "dave", 300);
            return "ok";
        }, null);
        t.report(2, 3);
        System.out.println("  -> 回调里一行都没写 commit，提交是模板替你做的。");
        System.out.println();
    }

    private static void sectionE() {
        System.out.println("== E TransactionTemplate：RuntimeException -> 回滚 ==");
        Timing t = runTemplate(status -> {
            insertCurrentTx(14, "dave", 300);
            throw new IllegalStateException("业务炸了");
        }, IllegalStateException.class);
        t.report(2, 2);
        System.out.println("  -> 未检查异常：模板 catch 住、回滚、再把异常原样抛出。");
        System.out.println();
    }

    private static void sectionF() {
        System.out.println("== F TransactionTemplate：受检异常 -> 也回滚 ==");
        System.out.println("  （用 sneaky throw 造一个「方法签名没声明、运行时真的抛出来」的 IOException，");
        System.out.println("    现实里对应动态代理把 InvocationTargetException 直接透出去的场景）");
        Timing t = runTemplate(status -> {
            insertCurrentTx(15, "dave", 300);
            // 受检异常，但 doInTransaction 的签名根本不允许它 —— 这正是 catch (Throwable) 那一段的意义
            TxBasics.<RuntimeException>sneakyThrow(new IOException("对账失败（受检）"));
            return "unreachable";
        }, null);
        t.report(2, 2);
        System.out.println("  -> TransactionTemplate 的 catch 是 Throwable，所以受检异常照样回滚。");
        System.out.println("     记住这个反差：同样一个 IOException，套 @Transactional 是**提交**（见 TxShapeRecheck S4）。");
        System.out.println();
    }

    // ---------------------------------------------------------------- 工具

    /** 一次模板调用的账：事务管理器数出来的次数 + 事后旁观者看到的行数。 */
    private record Timing(CountingTxManager tm, Throwable thrown) {

        void report(int rowsBefore, int rowsAfterExpected) {
            System.out.println("  " + tm.summary());
            int after = Db.count();
            System.out.println("  旁观者行数 " + rowsBefore + " -> " + after
                    + "（期望 " + rowsAfterExpected + "）"
                    + (after == rowsAfterExpected ? "  OK" : "  <<< 不符"));
            if (thrown != null) {
                System.out.println("  抛出的异常       = " + thrown.getClass().getName());
                if (thrown.getCause() != null) {
                    System.out.println("  它包着           = " + thrown.getCause().getClass().getName()
                            + ": " + thrown.getCause().getMessage());
                }
            }
        }
    }

    private static Timing runTemplate(TransactionCallback<String> body, Class<? extends Throwable> expect) {
        Db.reset();
        CountingTxManager tm = new CountingTxManager(DS);
        tm.resetCounters();
        TransactionTemplate tt = new TransactionTemplate(tm);
        Throwable thrown = null;
        try {
            tt.execute(body);
        } catch (Throwable e) {
            thrown = e;
            if (expect != null && !expect.isInstance(e)) {
                System.out.println("  (异常类型和预期不同：" + e.getClass().getName() + ")");
            }
        }
        return new Timing(tm, thrown);
    }

    /** 往「当前事务绑定的那条连接」上写一行 —— 不是新开连接，否则就写到事务外面去了。 */
    private static void insertCurrentTx(int id, String owner, int balance) {
        try {
            Db.insert(DataSourceUtils.getConnection(DS), id, owner, balance);
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    /** 绕过编译期检查抛受检异常 —— 只为触发 TransactionTemplate 的 catch (Throwable) 分支。 */
    @SuppressWarnings("unchecked")
    private static <T extends Throwable> void sneakyThrow(Throwable t) throws T {
        throw (T) t;
    }
}
