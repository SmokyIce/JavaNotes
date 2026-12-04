package com.newt.java48.w07.day4;

import com.newt.java48.w07.day1.support.CountingTxManager;
import com.newt.java48.w07.day1.support.Db;
import com.newt.java48.w07.day1.support.Trace;
import com.newt.java48.w07.day4.LookupCases.IfaceImpl;
import com.newt.java48.w07.day4.LookupCases.IfaceApi;
import com.newt.java48.w07.day4.LookupCases.ImplAnnotated;
import com.newt.java48.w07.day4.LookupCases.Api;
import com.newt.java48.w07.day4.LookupCases.ImplClassReadOnly;
import com.newt.java48.w07.day4.LookupCases.PayChildCallsSuper;
import com.newt.java48.w07.day4.LookupCases.PayChildClassAnnotatedPlain;
import com.newt.java48.w07.day4.LookupCases.PayChildOverrides;
import com.newt.java48.w07.day4.LookupCases.ReadOnlyWriter;
import com.newt.java48.w07.day4.support.Attr;
import com.newt.java48.w07.day4.support.RoMeter;
import org.springframework.aop.support.AopUtils;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import javax.sql.DataSource;
import java.util.ArrayList;
import java.util.List;

/**
 * 把 {@link AttributeLookup} 查出来的属性，放到真容器里跑一遍。
 *
 * <p>属性层只回答「读出了什么」，这一层回答「读出来之后到底有没有开事务」。
 * 每一段都是：{@code Db.reset()} → 归零电表 → 调一次 → 数 {@code begin} → 看库里剩什么。
 *
 * <p>两个代理模式各一个容器（{@code proxyTargetClass} 开/关），Bean 类按需注册。
 * 这样「同一个实现类，换个代理方式，结论变不变」是能直接对比的。
 *
 * <pre>
 *   P1  JDK  代理：接口方法有注解、实现类没有        -> 有事务（推翻「必须写实现类」）
 *   P2  CGLIB 代理：同一个实现类                    -> 有事务（CGLIB 也读得到接口注解）
 *   P3  CGLIB 代理：父类方法有注解、子类重写无注解    -> 有事务（推翻「重写就失效」）
 *   P4  CGLIB 代理：类级注解写在子类、方法继承自父类  -> 连代理都没造
 *   P5  CGLIB 代理：子类重写并调 super              -> 有事务，且 super 不再开第二个
 *   P6  JDK  代理：实现类类级只读 vs 接口方法读写     -> 属性取接口那套，连接不是只读
 *   P7  CGLIB 代理：只读事务里写一行                -> 看数据库拦不拦
 * </pre>
 */
public class ProxyLookup {

    private static final List<String> TABLE = new ArrayList<>();
    private static int ng;

    public static void main(String[] args) {
        System.out.println("ProxyLookup · 属性读出来之后，代理到底有没有开事务");
        System.out.println("H2 2.2.224 + 真 DataSourceTransactionManager（电表数 doBegin / doCommit）");
        System.out.println();

        run("P1", "JDK：接口方法有注解，实现类没有", false, IfaceImpl.class, IfaceApi.class, 1,
                b -> ((IfaceApi) b).pay(51));
        run("P2", "CGLIB：同一个实现类", true, IfaceImpl.class, IfaceImpl.class, 1,
                b -> ((IfaceImpl) b).pay(51));
        run("P3", "CGLIB：父类方法有注解，子类重写无注解", true, PayChildOverrides.class, PayChildOverrides.class, 1,
                b -> ((PayChildOverrides) b).pay(51));
        run("P4", "CGLIB：类级注解写在子类，方法继承自无注解的父类", true, PayChildClassAnnotatedPlain.class,
                PayChildClassAnnotatedPlain.class, 0,
                b -> ((PayChildClassAnnotatedPlain) b).pay(51));
        run("P5", "CGLIB：子类重写并调 super（父类方法有注解）", true, PayChildCallsSuper.class,
                PayChildCallsSuper.class, 1,
                b -> ((PayChildCallsSuper) b).pay(51));
        run("P6", "JDK：实现类类级只读 vs 接口方法读写", false, ImplClassReadOnly.class, Api.class, 1,
                b -> ((Api) b).pay());
        RoMeter meter = new RoMeter(Db.ds());
        run("P7", "CGLIB：只读事务里写一行", true, ReadOnlyWriter.class, ReadOnlyWriter.class, 1, meter,
                () -> System.out.println("  JDBC 层：" + meter.summary()),
                b -> ((ReadOnlyWriter) b).pay(51));

        printTable();
        System.out.println();
        System.out.println("结论：" + (ng == 0 ? TABLE.size() + " 段全部符合预期。" : "有 " + ng + " 段不符合预期，见上面 NG。"));
        System.out.println();
        System.out.println("======== 八、运行时这一层补的三句话 ========");
        System.out.println("  1. 「@Transactional 必须写在实现类上」在 5.3 上不成立：P1 / P2 都开出了事务。");
        System.out.println("  2. 「子类重写后父类的注解就失效」也不成立：P3 的 begin=1，属性是顺重写链捞上来的。");
        System.out.println("  3. 真正失效的是「类级注解写在子类 + 方法继承自父类」：P4 连代理都没造，"
                + "库里那行是 autocommit 当场落的。");
    }

    private static void run(String label, String note, boolean cglib, Class<?> beanClass, Class<?> lookupType,
                            int expectBegin, ThrowingConsumer body) {
        run(label, note, cglib, beanClass, lookupType, expectBegin, Db.ds(), null, body);
    }

    private static void run(String label, String note, boolean cglib, Class<?> beanClass, Class<?> lookupType,
                            int expectBegin, DataSource ds, Runnable afterTrace, ThrowingConsumer body) {
        Db.reset();
        Trace.start();

        try (AnnotationConfigApplicationContext ctx = newContext(cglib, beanClass, ds)) {
            CountingTxManager tm = ctx.getBean(CountingTxManager.class);
            tm.resetCounters();

            Object bean = ctx.getBean(lookupType);
            String proxy = proxyOf(bean);

            System.out.println("======== " + label + " " + note + " ========");
            System.out.println("  要注册的 Bean = " + beanClass.getSimpleName()
                    + "，取出来的是 " + proxy);

            Throwable caught = null;
            try {
                body.accept(bean);
            } catch (Throwable t) {
                caught = t;
            }

            for (String line : Trace.lines()) {
                System.out.println("  " + line);
            }
            System.out.println("  " + tm.summary());
            List<Integer> ids = Db.ids();
            System.out.println("  调用方拿到 = " + describe(caught));
            System.out.println("  库里剩下的 id = " + ids);
            if (afterTrace != null) {
                afterTrace.run();
            }

            boolean ok = tm.beginCount == expectBegin;
            if (!ok) {
                ng++;
            }
            System.out.println("  预期 begin=" + expectBegin + "，实际 begin=" + tm.beginCount
                    + "   " + (ok ? "OK" : "NG"));
            System.out.println();

            TABLE.add(Attr.fmt("%-4s %-12s %5d %7d %-14s %-16s %-4s  %s",
                    label, proxy, tm.beginCount, tm.commitCount, ids.toString(),
                    expectBegin == tm.beginCount ? "符合" : "不符合",
                    ok ? "OK" : "NG", note));
        }
    }

    private static AnnotationConfigApplicationContext newContext(boolean cglib, Class<?> beanClass, DataSource ds) {
        AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext();
        ctx.register(cglib ? CglibCfg.class : JdkCfg.class);
        ctx.registerBean("ds", DataSource.class, () -> ds);
        ctx.registerBean(beanClass);
        ctx.refresh();
        return ctx;
    }

    private static String proxyOf(Object bean) {
        if (AopUtils.isJdkDynamicProxy(bean)) {
            return "JDK";
        }
        if (AopUtils.isCglibProxy(bean)) {
            return "CGLIB";
        }
        return "无代理";
    }

    private static void printTable() {
        System.out.println("======== 九、汇总 ========");
        System.out.println(Attr.fmt("%-4s %-12s %5s %7s %-14s %-16s %-4s  %s",
                "#", "代理类型", "begin", "commit", "库里 id", "是否符合预期", "判定", "场景"));
        System.out.println("-".repeat(150));
        for (String row : TABLE) {
            System.out.println(row);
        }
        System.out.println("-".repeat(150));
        System.out.println("「无代理」这一格是证据：属性一条都没读出来时，后处理器连代理都不会造。");
    }

    private static String describe(Throwable t) {
        if (t == null) {
            return "无（正常返回）";
        }
        String msg = t.getMessage();
        return t.getClass().getSimpleName() + (msg == null ? "" : ": " + msg);
    }

    private interface ThrowingConsumer {

        void accept(Object bean) throws Exception;
    }

    // ---------------------------------------------------------------- 两个容器

    @Configuration
    @EnableTransactionManagement
    static class JdkCfg {

        @Bean
        public CountingTxManager txManager(DataSource ds) {
            return new CountingTxManager(ds);
        }
    }

    /** 唯一区别：强制走 CGLIB，不管 Bean 有没有实现接口。 */
    @Configuration
    @EnableTransactionManagement(proxyTargetClass = true)
    static class CglibCfg {

        @Bean
        public CountingTxManager txManager(DataSource ds) {
            return new CountingTxManager(ds);
        }
    }
}
