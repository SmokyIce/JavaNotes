package com.newt.java48.w07.day2;

import com.newt.java48.w07.day1.support.Db;
import com.newt.java48.w07.day2.support.Iso;
import org.springframework.aop.support.AopUtils;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * 隔离级别写在哪里才有用：注解上、模板上、还是连接上？
 *
 * <p>{@link IsolationLevels} 用两条裸连接证明了「四种级别看到的东西不一样」，
 * 但工程里没人手写 {@code setTransactionIsolation}。真实写法是在
 * {@code @Transactional(isolation = ...)} 上写一个枚举 —— 那这一行到底走没走到 JDBC？
 *
 * <pre>
 *   A  模板设为 REPEATABLE_READ      事务内连接 = 4，事务后还原成 2
 *   B  注解写 SERIALIZABLE           事务内连接 = 8，线程变量也是 8
 *   C  内层再写一个级别              静默无效，还是外层的 2 —— 不报错
 *   D  打开 validateExistingTransaction  才抛 IllegalTransactionStateException
 *   E  连接上残留 RU、属性用默认     事务里还是 1 —— 默认级别既不设也不还原
 * </pre>
 *
 * <p><b>为什么用 {@code SingleConnectionDataSource}：</b>要证明「同一条连接被改了又改回来」，
 * 必须能拿到同一条物理连接。{@code DriverManagerDataSource} 每次 {@code getConnection()} 都新开一条、
 * 事务结束就关掉，看不到还原这一步（Day 1 的快照里就是因此只能看到「连接已关闭」）。
 */
public class IsolationWiring {

    public static void main(String[] args) throws Exception {
        Db.reset();
        System.out.println("IsolationWiring · 隔离级别到底落到哪一层");
        System.out.println("  （数值口径：1=RU 2=RC 4=RR 8=SER，和 java.sql.Connection 的常量一致）");
        System.out.println();

        sectionA();
        sectionB();
        sectionC();
        sectionD();
        sectionE();
    }

    // ---------------------------------------------------------------- A 模板

    private static void sectionA() throws SQLException {
        System.out.println("== A 模板上写 REPEATABLE_READ：会落到连接上，也会还原 ==");
        try (Connection raw = raw()) {
            DataSource ds = new SingleConnectionDataSource(raw, true);
            TransactionTemplate tt = new TransactionTemplate(new DataSourceTransactionManager(ds));
            tt.setIsolationLevel(TransactionDefinition.ISOLATION_REPEATABLE_READ);
            System.out.println("  事务前 raw 的级别           = " + iso(raw));
            tt.executeWithoutResult(status -> {
                System.out.println("  事务内 连接上的级别         = " + iso(DataSourceUtils.getConnection(ds))
                        + "   ← 4 = REPEATABLE_READ");
                System.out.println("  事务内 线程变量里的级别     = " + TransactionSynchronizationManager.getCurrentTransactionIsolationLevel());
            });
            System.out.println("  事务后 raw 的级别           = " + iso(raw)
                    + "   ← 改回去了（DataSourceUtils:246 的 setTransactionIsolation(previous)）");
        }
        System.out.println();
    }

    // ---------------------------------------------------------------- B 注解

    private static void sectionB() throws Exception {
        System.out.println("== B 注解上写 SERIALIZABLE：走的是同一条路 ==");
        try (Connection raw = raw()) {
            SingleConnectionDataSource ds = new SingleConnectionDataSource(raw, true);
            CtxHolder.ds = ds;
            // 不带构造参数、先 register 再 refresh：AnnotationConfigApplicationContext 只能 refresh 一次
            try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext()) {
                ctx.register(TxCfg.class, ServiceCfg.class);
                ctx.refresh();
                BalanceService svc = ctx.getBean(BalanceService.class);
                System.out.println("  Bean 是 CGLIB 代理           = " + AopUtils.isCglibProxy(svc)
                        + "   ← 注解只有穿过代理才有人读");
                System.out.println("  方法里读到的连接级别         = " + svc.isolationInside()
                        + "   ← 8 = SERIALIZABLE");
                System.out.println("  方法里读到的线程变量         = " + svc.threadLocalInside());
            } finally {
                CtxHolder.ds = null;
            }
            System.out.println("  事务后 raw 的级别           = " + iso(raw) + "   ← 又还原成 2");
        }
        System.out.println("  -> 注解没有自己一套机制：TransactionInterceptor 把 isolation 读成 TransactionDefinition，");
        System.out.println("     再交给同一个 DataSourceTransactionManager.doBegin（DataSourceTransactionManager:279）。");
        System.out.println();
    }

    // ---------------------------------------------------------------- C 嵌套

    private static void sectionC() throws SQLException {
        System.out.println("== C 内层再写一个级别：静默无效 ==");
        try (Connection raw = raw()) {
            DataSource ds = new SingleConnectionDataSource(raw, true);
            DataSourceTransactionManager tm = new DataSourceTransactionManager(ds);
            TransactionTemplate outer = new TransactionTemplate(tm);
            TransactionTemplate inner = new TransactionTemplate(tm);
            inner.setIsolationLevel(TransactionDefinition.ISOLATION_SERIALIZABLE);
            outer.executeWithoutResult(o -> {
                System.out.println("  外层（默认）连接级别         = " + iso(DataSourceUtils.getConnection(ds)));
                inner.executeWithoutResult(i -> {
                    System.out.println("  内层（要 SER）连接级别       = " + iso(DataSourceUtils.getConnection(ds))
                            + "   ← 没变成 8，也没报错");
                    System.out.println("  内层线程变量                 = " + TransactionSynchronizationManager.getCurrentTransactionIsolationLevel()
                            + "   ← null：外层用的默认级别，压根没写进去");
                });
            });
        }
        System.out.println("  -> 内层是「参与型」：不走 doBegin，所以没人调 setTransactionIsolation；");
        System.out.println("     线程变量也只在新建同步时才写（AbstractPlatformTransactionManager:533），参与时保留外层的值。");
        System.out.println("     一句话：REQUIRED 的内层写啥都没用，级别由最外层决定。");
        System.out.println();
    }

    // ---------------------------------------------------------------- D 校验开关

    private static void sectionD() throws SQLException {
        System.out.println("== D 打开 validateExistingTransaction：才有人抱怨 ==");
        try (Connection raw = raw()) {
            DataSource ds = new SingleConnectionDataSource(raw, true);
            DataSourceTransactionManager tm = new DataSourceTransactionManager(ds);
            tm.setValidateExistingTransaction(true);
            TransactionTemplate outer = new TransactionTemplate(tm);
            TransactionTemplate inner = new TransactionTemplate(tm);
            inner.setIsolationLevel(TransactionDefinition.ISOLATION_SERIALIZABLE);
            outer.executeWithoutResult(o -> {
                try {
                    inner.executeWithoutResult(i -> System.out.println("  内层跑起来了（不该出现这一行）"));
                } catch (RuntimeException e) {
                    System.out.println("  内层抛 " + e.getClass().getName());
                    System.out.println("  原文   " + e.getMessage());
                }
            });
        }
        System.out.println("  -> 括号里的 (unknown) 不是笔误：线程变量里是 null（外层用的默认级别），");
        System.out.println("     源码就是拿 null 分支拼出来的这句（AbstractPlatformTransactionManager:474-484）。");
        System.out.println("     这个开关默认 false —— 所以线上默认是「静默忽略」，不是「报错」。");
        System.out.println();
    }

    // ---------------------------------------------------------------- E 残留

    private static void sectionE() throws SQLException {
        System.out.println("== E 连接上残留 RU、注解用默认级别：不设也不还原 ==");
        try (Connection raw = raw()) {
            raw.setTransactionIsolation(Iso.RU);
            DataSource ds = new SingleConnectionDataSource(raw, true);
            TransactionTemplate tt = new TransactionTemplate(new DataSourceTransactionManager(ds));
            System.out.println("  事务前 raw 的级别           = " + iso(raw) + "   ← 有人手工改成 RU 了");
            tt.executeWithoutResult(status -> {
                System.out.println("  事务内 连接上的级别         = " + iso(DataSourceUtils.getConnection(ds))
                        + "   ← 还是 1，事务没管它");
                System.out.println("  事务内 线程变量             = " + TransactionSynchronizationManager.getCurrentTransactionIsolationLevel()
                        + "   ← null，属性里写的就是默认");
            });
            System.out.println("  事务后 raw 的级别           = " + iso(raw) + "   ← 也没还原成 2");
        }
        System.out.println("  -> 「默认」的意思是「不下指令」，不是「设成 READ_COMMITTED」。");
        System.out.println("     prepareConnectionForTransaction 里那个 if（DataSourceUtils:208）只在显式写了级别时才进。");
        System.out.println("     连接池场景下这就是隐患：谁把连接改脏了，下一个业务捡到的是脏的那个 ——");
        System.out.println("     只是它是「隔离级别脏」，不报错、不打印、只在偶发读到不该看的数据时露头。");
    }

    // ---------------------------------------------------------------- 装配

    /** 容器要用到的那条数据源；main 里塞进来，避免容器自己 new 连接。 */
    static final class CtxHolder {
        static DataSource ds;
    }

    @Configuration
    @EnableTransactionManagement(proxyTargetClass = true)
    static class TxCfg {
        @Bean
        public PlatformTransactionManager txManager() {
            return new DataSourceTransactionManager(CtxHolder.ds);
        }
    }

    @Configuration
    static class ServiceCfg {
        @Bean
        public BalanceService balanceService() {
            return new BalanceService(CtxHolder.ds);
        }
    }

    static class BalanceService {

        private final DataSource ds;

        BalanceService(DataSource ds) {
            this.ds = ds;
        }

        /** 注解写 8，方法里读回来的也是 8 —— 这一行就是「注解落到连接」的证据。 */
        @Transactional(isolation = Isolation.SERIALIZABLE)
        public int isolationInside() {
            try {
                return DataSourceUtils.getConnection(ds).getTransactionIsolation();
            } catch (SQLException e) {
                throw new IllegalStateException(e);
            }
        }

        @Transactional(isolation = Isolation.SERIALIZABLE)
        public Integer threadLocalInside() {
            return TransactionSynchronizationManager.getCurrentTransactionIsolationLevel();
        }
    }

    // ---------------------------------------------------------------- 工具

    private static Connection raw() throws SQLException {
        return DriverManager.getConnection(Db.URL, "sa", "");
    }

    private static int iso(Connection c) {
        try {
            return c.getTransactionIsolation();
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }
}
