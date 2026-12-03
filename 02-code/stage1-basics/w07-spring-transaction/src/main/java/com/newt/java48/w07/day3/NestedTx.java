package com.newt.java48.w07.day3;

import com.newt.java48.w07.day1.support.CountingTxManager;
import com.newt.java48.w07.day1.support.Db;
import com.newt.java48.w07.day1.support.Trace;
import com.newt.java48.w07.day3.support.SavepointMeter;
import org.springframework.aop.support.AopUtils;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import javax.sql.DataSource;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 嵌套事务：{@code NESTED} 到底省了什么。
 *
 * <p>Day 1 比了「一起死」和「换连接」，今天是第三种：
 * <b>同一条连接、同一个物理事务，只在里面打一个保存点</b>。
 *
 * <p>难点在于它几乎没有痕迹 —— 管理器那层看不到任何新增动作，
 * 所以本类装了两块电表：{@link CountingTxManager} 数事务，{@link SavepointMeter} 数 JDBC。
 *
 * <pre>
 *   S0  前置：nestedTransactionAllowed 到底默认是开还是关
 *   S1  NESTED 内层炸 + 外层继续   -> 只丢内层那行
 *   S2  NESTED 内层好 + 外层炸     -> 内层白干
 *   S3  同场景换 REQUIRES_NEW      -> 结果一样，代价不同
 *   S4  同场景换 REQUIRED          -> 全丢，还抛 UnexpectedRollbackException
 *   S5  没有外层事务时用 NESTED    -> 它就是普通事务
 *   S6  MANDATORY / NEVER / NOT_SUPPORTED 的三种表现
 *   S7  关掉 nestedTransactionAllowed -> 报错原文
 * </pre>
 */
public class NestedTx {

    private static SavepointMeter meter;
    private static CountingTxManager tm;
    private static final List<String> TABLE = new ArrayList<>();

    public static void main(String[] args) {
        System.out.println("NestedTx · 嵌套事务 —— savepoint 到底省了什么");
        System.out.println("H2 2.2.224 + 真 DataSourceTransactionManager，两块电表：管理器一层、JDBC 一层");

        Db.reset();
        meter = new SavepointMeter(Db.ds());

        AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(Cfg.class);
        try {
            NestOuter outer = ctx.getBean(NestOuter.class);
            tm = ctx.getBean(CountingTxManager.class);

            System.out.println();
            System.out.println("outer 的代理 = " + outer.getClass().getName()
                    + "（isCglibProxy=" + AopUtils.isCglibProxy(outer) + "）");

            section0();

            run("S1 NESTED 内层炸 + 外层提交", "S1 NESTED inner-fail",
                    "11/12 留下，22 没了", outer::nestedInnerFails);
            run("S2 NESTED 内层好 + 外层炸", "S2 NESTED outer-fail",
                    "一个都不留", outer::nestedInnerOkOuterFails);
            run("S3 REQUIRES_NEW 同场景", "S3 REQUIRES_NEW inner-fail",
                    "11/12 留下，22 没了（代价见计数器）", outer::newInnerFails);
            run("S4 REQUIRED 同场景", "S4 REQUIRED inner-fail",
                    "全丢 + UnexpectedRollbackException", outer::requiredInnerFails);
            run("S5 没有外层事务时用 NESTED", "S5 NESTED no-outer",
                    "就是普通事务，22 提交", outer::nestedWithoutOuter);
            run("S6a MANDATORY 无外层", "S6a MANDATORY no-outer",
                    "拒绝，方法体不执行", outer::mandatoryWithoutTx);
            run("S6b NEVER 有外层", "S6b NEVER in-tx",
                    "拒绝，外层不受影响", outer::neverInsideTx);
            run("S6c NOT_SUPPORTED 有外层", "S6c NOT_SUPPORTED in-tx",
                    "不报错，46 当场提交", outer::notSupportedInsideTx);

            printTable();
            disabledNested();
        } finally {
            ctx.close();
        }
    }

    /** S0：先把「默认值」这件事查清 —— 猜错会让后面所有结论都建在沙上。 */
    private static void section0() {
        System.out.println();
        System.out.println("======== S0 前置：nestedTransactionAllowed 默认是开还是关 ========");
        System.out.println("  AbstractPlatformTransactionManager 的字段默认值 = false（源码 :120）");
        System.out.println("  但 DataSourceTransactionManager 的构造器里写了一句 setNestedTransactionAllowed(true)（源码 :136）");
        System.out.println("  本工程的管理器继承自它 -> isNestedTransactionAllowed() = " + tm.isNestedTransactionAllowed());
        System.out.println("  所以「默认不让用」说的是抽象基类，不是 JDBC 事务管理器；S7 会把它关掉给报错原文。");
    }

    private static void disabledNested() {
        System.out.println();
        System.out.println("======== S7 关掉 nestedTransactionAllowed 之后再写 NESTED ========");
        Db.reset();
        meter.reset();

        AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(NoNestedCfg.class);
        try {
            NestOuter outer = ctx.getBean(NestOuter.class);
            CountingTxManager no = ctx.getBean(CountingTxManager.class);
            no.resetCounters();
            Trace.start();

            Throwable caught = null;
            try {
                outer.nestedUncaught();
            } catch (Throwable t) {
                caught = t;
            }
            for (String line : Trace.lines()) {
                System.out.println("  " + line);
            }
            for (String line : no.timeline()) {
                System.out.println("    " + line);
            }
            System.out.println("  " + no.summary());
            System.out.println("  JDBC 层 " + meter.summary() + "（一个保存点都没打）");
            System.out.println("  调用方拿到 = " + describe(caught));
            System.out.println("  库里剩下的 id = " + Db.ids());
            System.out.println("  -> 异常抛在进入内层方法之前，外层那行 11 一起回滚；"
                    + "报错原文点明了要改哪个属性。");
        } finally {
            ctx.close();
        }
    }

    private static void run(String title, String tableLabel, String expect, Runnable body) {
        Db.reset();
        meter.reset();
        tm.resetCounters();
        Trace.start();

        System.out.println();
        System.out.println("======== " + title + " ========");
        Throwable caught = null;
        try {
            body.run();
        } catch (Throwable t) {
            caught = t;
        }

        for (String line : Trace.lines()) {
            System.out.println("  " + line);
        }
        System.out.println("  ---- 事务管理器看到的 ----");
        for (String line : tm.timeline()) {
            System.out.println("    " + line);
        }
        System.out.println("  " + tm.summary());
        System.out.println("  JDBC 层 " + meter.summary());
        System.out.println("  调用方拿到 = " + describe(caught));
        System.out.println("  库里剩下的 id = " + Db.ids());
        System.out.println("  预期：" + expect);

        TABLE.add(String.format(Locale.ROOT, "%-30s %5d %6d %6d %5d %4d %4d %6d  %s",
                tableLabel,
                tm.beginCount, tm.commitCount, tm.rollbackCount, tm.suspendCount,
                meter.setSavepointCount, meter.releaseCount, meter.rollbackToSavepointCount,
                Db.ids()));
    }

    private static void printTable() {
        System.out.println();
        System.out.println("======== 汇总：两种「单位」的差别 ========");
        System.out.println(String.format(Locale.ROOT,
                "%-30s %5s %6s %6s %5s %4s %4s %6s  %s",
                "case", "begin", "commit", "rollbk", "susp", "sp", "rel", "rb(sp)", "库里 id"));
        System.out.println("-".repeat(96));
        for (String row : TABLE) {
            System.out.println(row);
        }
        System.out.println("-".repeat(96));
        System.out.println("begin/commit/rollbk = 事务管理器层的物理动作（doBegin / doCommit / doRollback）");
        System.out.println("sp/rel/rb(sp)       = JDBC 连接上的 setSavepoint / releaseSavepoint / rollback(Savepoint)");
    }

    private static String describe(Throwable t) {
        if (t == null) {
            return "无（正常返回）";
        }
        String msg = t.getMessage();
        return t.getClass().getSimpleName() + (msg == null ? "" : ": " + msg);
    }

    @Configuration
    @EnableTransactionManagement
    static class Cfg {

        @Bean
        public DataSource ds() {
            return meter;
        }

        @Bean
        public CountingTxManager txManager(DataSource ds) {
            return new CountingTxManager(ds);
        }

        @Bean
        public NestInner inner(DataSource ds) {
            return new NestInner(ds);
        }

        @Bean
        public NestOuter outer(DataSource ds, NestInner inner) {
            return new NestOuter(ds, inner);
        }
    }

    /** 唯一区别：管理器把嵌套关掉。 */
    @Configuration
    @EnableTransactionManagement
    static class NoNestedCfg {

        @Bean
        public DataSource ds() {
            return meter;
        }

        @Bean
        public CountingTxManager txManager(DataSource ds) {
            CountingTxManager m = new CountingTxManager(ds);
            m.setNestedTransactionAllowed(false);
            return m;
        }

        @Bean
        public NestInner inner(DataSource ds) {
            return new NestInner(ds);
        }

        @Bean
        public NestOuter outer(DataSource ds, NestInner inner) {
            return new NestOuter(ds, inner);
        }
    }
}
