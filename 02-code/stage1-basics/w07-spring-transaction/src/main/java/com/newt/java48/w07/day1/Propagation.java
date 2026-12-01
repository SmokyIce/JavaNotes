package com.newt.java48.w07.day1;

import com.newt.java48.w07.day1.support.CountingTxManager;
import com.newt.java48.w07.day1.support.Db;
import com.newt.java48.w07.day1.support.Trace;
import org.springframework.aop.support.AopUtils;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import javax.sql.DataSource;
import java.util.List;

/**
 * 传播行为：{@code REQUIRED} 与 {@code REQUIRES_NEW} 到底差在哪。
 *
 * <p>教科书答案是「一个加入、一个新建」，这句话对但没法验证。能验证的只有三样：
 *
 * <pre>
 *   ① begin 的次数        1 次 = 同一个物理事务；2 次 = 真的另开了一个
 *   ② 连接的身份          同一个 conn 还是换了 conn（换了就一定看不到对方的未提交数据）
 *   ③ 时间线              suspend 夹在哪两个动作之间
 * </pre>
 *
 * <p>三个 case：
 *
 * <pre>
 *   P1  REQUIRED       外层炸 -> 内层白干（一个事务，一荣俱荣一损俱损）
 *   P2  REQUIRES_NEW   外层炸 -> 内层已提交的行留在库里（这是「独立」的全部含义）
 *   P3  内层 REQUIRED 炸 + 外层 catch 住 -> 还是全滚，而且抛的是 UnexpectedRollbackException
 * </pre>
 */
public class Propagation {

    private static CountingTxManager tm;

    public static void main(String[] args) {
        System.out.println("Propagation · REQUIRED vs REQUIRES_NEW（真 DataSourceTransactionManager + H2）");
        System.out.println("outer 一律 @Transactional 且在最后失败；inner 一行代码都不改，只换 propagation");

        AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(Cfg.class);
        try {
            OuterService outer = ctx.getBean(OuterService.class);
            tm = ctx.getBean(CountingTxManager.class);

            System.out.println();
            System.out.println("outer 的代理 = " + outer.getClass().getName());
            System.out.println("              isCglibProxy = " + AopUtils.isCglibProxy(outer)
                    + "（无接口 -> 只能是子类代理，和真实项目里的 Service 一样）");

            run("P1 REQUIRED：内层加入外层", outer::outRequired);
            run("P2 REQUIRES_NEW：内层独立提交", outer::outNew);
            run("P3 内层 REQUIRED 炸 + 外层 catch 住", outer::outCatchInner);
        } finally {
            ctx.close();
        }
    }

    private static void run(String title, Runnable body) {
        Db.reset();
        tm.resetCounters();
        Trace.start();

        System.out.println();
        System.out.println("================ " + title + " ================");
        Throwable caught = null;
        try {
            body.run();
        } catch (Throwable t) {
            caught = t;
        }

        List<String> lines = Trace.lines();
        for (String line : lines) {
            System.out.println("  " + line);
        }
        System.out.println("  ---- 事务管理器看到的动作 ----");
        for (String line : tm.timeline()) {
            System.out.println("  " + line);
        }

        List<Integer> ids = Db.ids();
        System.out.println("  " + tm.summary());
        System.out.println("  调用方拿到的异常   = " + (caught == null ? "无（正常返回）"
                : caught.getClass().getSimpleName() + ": " + caught.getMessage()));
        System.out.println("  库里剩下的 id      = " + ids);

        switch (title.charAt(1) - '0') {
            case 1 -> System.out.println("  -> begin 只有 1 次：内层加入外层，外层回滚把 11 一起带走了。");
            case 2 -> System.out.println("  -> begin 2 次、suspend 1 次：内层那条连接自己提交了，"
                    + "外层回滚带不走 22。这就是 REQUIRES_NEW 唯一要说的事。");
            default -> System.out.println("  -> 内层把「共享事务」标成了 rollback-only，"
                    + "外层 catch 住异常也改不了这个标记，提交时才炸。");
        }
    }

    @Configuration
    @EnableTransactionManagement
    static class Cfg {

        @Bean
        public DataSource ds() {
            return Db.ds();
        }

        @Bean
        public CountingTxManager txManager(DataSource ds) {
            return new CountingTxManager(ds);
        }

        @Bean
        public InnerService innerService(DataSource ds) {
            return new InnerService(ds);
        }

        @Bean
        public OuterService outerService(DataSource ds, InnerService inner) {
            return new OuterService(ds, inner);
        }
    }
}
