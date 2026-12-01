package com.newt.java48.w07.day1;

import com.newt.java48.w07.day1.support.CountingTxManager;
import com.newt.java48.w07.day1.support.Db;
import org.springframework.aop.framework.Advised;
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
 * 复核 W06 那三种形态 —— 这次换成<b>真的</b> {@code TransactionInterceptor}，容器也在场。
 *
 * <p>W06 用的是「只 count++ 的拦器替身」，证明的是「拦截器进没进」。今天多了两个问题：
 *
 * <ol>
 *   <li>换成真拦截器，前面那三个 0 次还算不算？（算 —— 一个 1 次对照都不许少）</li>
 *   <li><b>进去了之后回不回滚？</b>这才是今天的新问题，S4 / S5 回答。</li>
 * </ol>
 *
 * <p>所有 case 都是「写一行 → 失败」，看的是<b>失败之后脏数据有没有留下</b>。
 * 判断依据四个数：{@code ask / begin / commit / rollback}，外加行数。
 * 单看行数分不清「没开事务」和「开了但提交了」—— 这正是 S1 与 S4 的区别。
 */
public class TxShapeRecheck {

    private static CountingTxManager tm;

    public static void main(String[] args) throws Exception {
        System.out.println("TxShapeRecheck · @Transactional 的五种失效/失手形态（真拦截器 + 真 H2）");
        System.out.println();

        List<Row> rows = new ArrayList<>();

        // ---------------- JDK 代理（默认）：接口里有的方法才会被拦
        AnnotationConfigApplicationContext jdk = new AnnotationConfigApplicationContext(JdkCfg.class);
        try {
            PayService svc = jdk.getBean(PayService.class);
            tm = jdk.getBean(CountingTxManager.class);

            System.out.println("JDK 容器：代理类 = " + svc.getClass().getName());
            System.out.println("          isJdkDynamicProxy = " + AopUtils.isJdkDynamicProxy(svc)
                    + " / isCglibProxy = " + AopUtils.isCglibProxy(svc));

            rows.add(s0(svc));
            rows.add(s1(svc));
            rows.add(s2(jdk, svc));
            rows.add(s4(svc));
            rows.add(s5(svc));
        } finally {
            jdk.close();
        }

        // ---------------- CGLIB 代理：能覆写的都能拦，final 不行
        AnnotationConfigApplicationContext cglib = new AnnotationConfigApplicationContext(CglibCfg.class);
        try {
            PayServiceImpl svc = cglib.getBean(PayServiceImpl.class);
            tm = cglib.getBean(CountingTxManager.class);

            System.out.println();
            System.out.println("CGLIB 容器：代理类 = " + svc.getClass().getName());
            System.out.println("           isCglibProxy = " + AopUtils.isCglibProxy(svc)
                    + " / 父类 = " + svc.getClass().getSuperclass().getSimpleName());

            rows.add(s3(svc));
            rows.add(s3a(svc));
            rows.add(s3b(svc));
        } finally {
            cglib.close();
        }

        matrix(rows);
    }

    // ---------------------------------------------------------------- 五个 case

    private static Row s0(PayService svc) {
        begin("S0 基线：从外面调 payThenFail()");
        try {
            svc.payThenFail("S0");
        } catch (IllegalStateException e) {
            System.out.println("    抛出 " + e.getClass().getSimpleName() + ": " + e.getMessage());
        }
        return end("S0 外部调用 payThenFail", 2, "对照组：拦截器进了，异常是 RuntimeException -> 回滚");
    }

    private static Row s1(PayService svc) {
        begin("S1 自调用：checkout() 里 this.payThenFail()");
        try {
            svc.checkout("S1");
        } catch (IllegalStateException e) {
            System.out.println("    抛出 " + e.getClass().getSimpleName() + ": " + e.getMessage());
        }
        return end("S1 自调用 this.payThenFail", 3, "形态 1：checkout 没标注解，this 调用连拦截器都没进 -> 脏数据");
    }

    private static Row s2(AnnotationConfigApplicationContext ctx, PayService svc) {
        begin("S2 方法不在接口里：refundThenFail()");
        try {
            ctx.getBean(PayServiceImpl.class);
            System.out.println("    getBean(PayServiceImpl.class) 居然成功了（不该发生）");
        } catch (Exception e) {
            System.out.println("    getBean(PayServiceImpl.class) -> " + e.getClass().getSimpleName());
        }
        try {
            targetOf(svc).refundThenFail("S2");
        } catch (IllegalStateException e) {
            System.out.println("    绕真身调用后抛出 " + e.getClass().getSimpleName() + ": " + e.getMessage());
        } catch (Exception e) {
            System.out.println("    取真身失败：" + e);
        }
        return end("S2 方法不在接口里 refundThenFail", 3, "形态 2：JDK 代理上没有这个方法，只能绕真身 -> 脏数据");
    }

    private static Row s3(PayServiceImpl svc) {
        begin("S3 final 方法：auditThenFail()");
        try {
            svc.auditThenFail("S3");
        } catch (IllegalStateException e) {
            System.out.println("    抛出 " + e.getClass().getSimpleName() + ": " + e.getMessage());
        }
        return end("S3 final 方法 auditThenFail", 3, "形态 3：CGLIB 子类覆写不了 final -> 脏数据");
    }

    /** final + 读注入字段：不只是「没事务」，是当场崩。 */
    private static Row s3a(PayServiceImpl svc) {
        begin("S3a final 方法 + 读注入字段：auditReadField()");
        try {
            svc.auditReadField("S3a");
            System.out.println("    没有异常（不该发生）");
        } catch (RuntimeException e) {
            System.out.println("    抛出 " + e.getClass().getSimpleName() + ": " + e.getMessage());
            System.out.println("    -> final 方法不被拦截，直接在 Objenesis 造的空壳上跑，壳的 ds 是 null");
        }
        return end("S3a final + 读注入字段", 2, "CGLIB 空壳：崩在 No DataSource specified（一行也没写进去）");
    }

    private static Row s3b(PayServiceImpl svc) {
        begin("S3b CGLIB 对照：同一个代理调 payThenFail()");
        try {
            svc.payThenFail("S3b");
        } catch (IllegalStateException e) {
            System.out.println("    抛出 " + e.getClass().getSimpleName() + ": " + e.getMessage());
        }
        return end("S3b CGLIB 对照 payThenFail", 2, "同一个 CGLIB 代理，非 final 方法被拦 -> 回滚");
    }

    private static Row s4(PayService svc) throws Exception {
        begin("S4 受检异常：chargeChecked() 上只有默认 @Transactional");
        try {
            svc.chargeChecked();
        } catch (Exception e) {
            System.out.println("    抛出 " + e.getClass().getSimpleName() + ": " + e.getMessage());
        }
        return end("S4 受检异常 + 默认 @Transactional", 3,
                "进去了、但 rollbackOn 只认 RuntimeException/Error -> 提交，脏数据");
    }

    private static Row s5(PayService svc) throws Exception {
        begin("S5 rollbackFor：chargeCheckedFixed() 标了 @Transactional(rollbackFor = Exception.class)");
        try {
            svc.chargeCheckedFixed();
        } catch (Exception e) {
            System.out.println("    抛出 " + e.getClass().getSimpleName() + ": " + e.getMessage());
        }
        return end("S5 受检异常 + rollbackFor=Exception", 2, "同一个异常类型，加了 rollbackFor 才滚");
    }

    /** 从代理里取真身 —— S2 只能靠它才够得着「接口外」的方法。 */
    private static PayServiceImpl targetOf(Object proxy) {
        try {
            return (PayServiceImpl) ((Advised) proxy).getTargetSource().getTarget();
        } catch (Exception e) {
            throw new IllegalStateException("取真身失败", e);
        }
    }

    // ---------------------------------------------------------------- 记账

    private static void begin(String title) {
        Db.reset();
        tm.resetCounters();
        PayServiceImpl.lastEnteredActive = null;
        System.out.println();
        System.out.println("== " + title + " ==");
    }

    private static Row end(String name, int expectedRows, String note) {
        int rows = Db.count();
        Row r = new Row(name, PayServiceImpl.lastEnteredActive, tm.askCount, tm.beginCount,
                tm.commitCount, tm.rollbackCount, rows, expectedRows, note);
        System.out.println("    " + tm.summary() + "  行数 -> " + rows
                + (rows == expectedRows ? "" : "  <<< 与期望 " + expectedRows + " 不符"));
        return r;
    }

    private record Row(String name, Boolean enteredTx, int ask, int begin, int commit, int rollback,
                       int rows, int expectedRows, String note) {

        boolean ok() {
            return rows == expectedRows;
        }

        boolean dirty() {
            return rows > 2;
        }
    }

    /** 中文占两格，{@code %-34s} 按字符数补空格会歪 —— 按显示宽度自己补。 */
    private static String pad(String s, int width) {
        int w = 0;
        for (char c : s.toCharArray()) {
            w += (c < 128 ? 1 : 2);
        }
        StringBuilder b = new StringBuilder(s);
        while (w++ < width) {
            b.append(' ');
        }
        return b.toString();
    }

    private static void matrix(List<Row> rows) {
        System.out.println();
        System.out.println("==================== 汇总矩阵 ====================");
        System.out.println(pad("形态", 38) + pad("进入tx", 8)
                + String.format(Locale.ROOT, "%4s %6s %6s %8s %4s %4s  %s",
                "ask", "begin", "commit", "rollback", "行数", "期望", "结论"));
        for (Row r : rows) {
            System.out.println(pad(r.name(), 38) + pad(String.valueOf(r.enteredTx()), 8)
                    + String.format(Locale.ROOT, "%4d %6d %6d %8d %4d %4d  %s",
                    r.ask(), r.begin(), r.commit(), r.rollback(),
                    r.rows(), r.expectedRows(), r.ok() ? "OK" : "FAIL"));
            System.out.println("    → " + r.note() + (r.dirty() ? "   【脏数据留下了】" : ""));
        }
        long fail = rows.stream().filter(r -> !r.ok()).count();
        System.out.println();
        System.out.println("结果：" + rows.size() + " 个形态，" + (rows.size() - fail) + " 个符合预期"
                + (fail == 0 ? "，无异常" : "，" + fail + " 个不符"));
        System.out.println();
        System.out.println("两条分界线，别混在一起：");
        System.out.println("  ① 拦截器进没进     —— S1 / S2 / S3 三个 0 次，三种完全不同的写法，症状一模一样；");
        System.out.println("  ② 进去了滚不滚     —— S4 明明 begin=1，照样 commit=1，脏数据留下。");
        System.out.println("    所以『加了 @Transactional 就安全』这句话有两个漏洞，一个是代理，一个是异常类型。");
    }

    // ---------------------------------------------------------------- 两个容器

    @Configuration
    @EnableTransactionManagement
    static class JdkCfg {

        @Bean
        public DataSource ds() {
            return Db.ds();
        }

        @Bean
        public CountingTxManager txManager(DataSource ds) {
            return new CountingTxManager(ds);
        }

        @Bean
        public PayService payService(DataSource ds) {
            return new PayServiceImpl(ds);
        }
    }

    @Configuration
    @EnableTransactionManagement(proxyTargetClass = true)
    static class CglibCfg {

        @Bean
        public DataSource ds() {
            return Db.ds();
        }

        @Bean
        public CountingTxManager txManager(DataSource ds) {
            return new CountingTxManager(ds);
        }

        @Bean
        public PayServiceImpl payService(DataSource ds) {
            return new PayServiceImpl(ds);
        }
    }
}
