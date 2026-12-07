package com.newt.java48.w07.day5;

import com.newt.java48.w07.day1.InnerService;
import com.newt.java48.w07.day1.OuterService;
import com.newt.java48.w07.day1.PayService;
import com.newt.java48.w07.day1.PayServiceImpl;
import com.newt.java48.w07.day1.support.CountingTxManager;
import com.newt.java48.w07.day1.support.Db;
import com.newt.java48.w07.day1.support.Trace;
import com.newt.java48.w07.day2.support.Iso;
import com.newt.java48.w07.day3.NestInner;
import com.newt.java48.w07.day3.NestOuter;
import com.newt.java48.w07.day3.support.SavepointMeter;
import com.newt.java48.w07.day4.LookupCases;
import com.newt.java48.w07.day4.LookupCases.ChildClassAnnotated;
import com.newt.java48.w07.day4.LookupCases.ChildInherits;
import com.newt.java48.w07.day4.LookupCases.ChildInheritsClassAnnotated;
import com.newt.java48.w07.day4.LookupCases.ChildOverrides;
import com.newt.java48.w07.day4.LookupCases.ChildOverridesCallsSuper;
import com.newt.java48.w07.day4.LookupCases.ClassAnnotatedBase;
import com.newt.java48.w07.day4.LookupCases.ClassOnly;
import com.newt.java48.w07.day4.LookupCases.ClassReadOnly;
import com.newt.java48.w07.day4.LookupCases.Guarded;
import com.newt.java48.w07.day4.LookupCases.IfaceApi;
import com.newt.java48.w07.day4.LookupCases.IfaceImpl;
import com.newt.java48.w07.day4.LookupCases.ImplClassReadOnly;
import com.newt.java48.w07.day4.LookupCases.ImplNoAnno;
import com.newt.java48.w07.day4.LookupCases.ImplOverridesAttr;
import com.newt.java48.w07.day4.LookupCases.MethodOnly;
import com.newt.java48.w07.day4.LookupCases.PayChildCallsSuper;
import com.newt.java48.w07.day4.LookupCases.PayChildClassAnnotatedPlain;
import com.newt.java48.w07.day4.LookupCases.PayChildOverrides;
import com.newt.java48.w07.day4.LookupCases.PlainBase;
import com.newt.java48.w07.day4.LookupCases.ReadOnlyWriter;
import com.newt.java48.w07.day4.support.Attr;
import com.newt.java48.w07.day4.support.RoMeter;
import org.springframework.aop.support.AopUtils;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.SpringVersion;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.transaction.NestedTransactionNotSupportedException;
import org.springframework.transaction.UnexpectedRollbackException;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.lang.reflect.Method;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * W07 Day 5 · 封板自检：把四天的口述结论，逐条变成「跑一遍能对上」的断言。
 *
 * <p>Day 1~4 每天都是一段独立 Demo，靠眼睛看输出（49 / 76 / 50 / 61 / 41 / 170 / 233 行）。
 * 今天反过来：先写期望值，再让程序指出哪条不成立。任一条不成立就 {@code exit=1}，
 * 以后改代码、换 Spring 小版本，回归是自动的。
 *
 * <p>七段对应七格知识点：
 * <ol>
 *   <li><b>S1 属性查找</b> —— 注解写在哪一层会被读出来（17 条，纯查找不碰容器）；</li>
 *   <li><b>S2 运行时</b> —— 读出来之后到底有没有开事务（P1~P7）；</li>
 *   <li><b>S3 失效形态</b> —— 三个 0 次 + 一个「进了也照样提交」；</li>
 *   <li><b>S4 传播</b> —— 判据只有一个：{@code begin} 的次数；</li>
 *   <li><b>S5 嵌套</b> —— 管理器那层什么都没干，动作全在 JDBC 层；</li>
 *   <li><b>S6 隔离</b> —— 四级别 × 五现象，外加隔离级别落到哪条连接上；</li>
 *   <li><b>S7 readOnly</b> —— 指令下发了、H2 不认，单独标「换 MySQL 待复验」。</li>
 * </ol>
 *
 * <p><b>写断言的三条纪律</b>（前四天栽过的地方）：
 * 不断言会抖的值（{@code $ProxyN}、{@code $$<hash>}、时间戳、连接编号以外的自增值）；
 * 每个「0 次」配一个「1 次」对照；每个 case 之前把库和电表都归零。
 */
public class BoardCheck {

    private static final List<String> RESULTS = new ArrayList<>();
    private static int failed;

    public static void main(String[] args) throws Exception {
        System.out.println("W07 封板自检 · Spring " + SpringVersion.getVersion()
                + " / JDK " + System.getProperty("java.version"));
        System.out.println("H2 2.2.224 内存库；每条断言都跑真容器 / 真连接，不看「自述」");
        System.out.println();

        s1AttributeLookup();
        s2RuntimeLookup();
        s3FailShapes();
        s4Propagation();
        s5Nested();
        s6Isolation();
        s7ReadOnly();
        board();

        if (failed > 0) {
            System.out.println();
            System.out.println("封板失败：" + failed + " 条断言不成立 —— 先别把状态改成 🟩。");
            System.exit(1);
        }
    }

    // ================================================================== S1 属性查找（Day 4，17 条）

    /**
     * 只喂 {@code (Method, targetClass)} 给属性源，不碰容器、不碰库。
     * 每一行只动一个变量：注解写在方法上 / 类上 / 接口方法上 / 父类方法上 / 三种非 public。
     */
    static void s1AttributeLookup() {
        head("S1 属性查找（Day 4）：17 种摆法，注解到底会不会被读出来");

        AnnotationTransactionAttributeSource src = new AnnotationTransactionAttributeSource();
        System.out.println("    属性源 = AnnotationTransactionAttributeSource（publicMethodsOnly=true）");

        lookup("A", "方法上有注解", m(MethodOnly.class, "pay"), MethodOnly.class, "REQUIRED/ro=false", src);
        lookup("B", "类上有注解", m(ClassOnly.class, "pay"), ClassOnly.class, "REQUIRED/ro=false", src);
        lookup("C", "类上只读 + 方法上默认", m(ClassReadOnly.class, "pay"), ClassReadOnly.class, "REQUIRED/ro=false", src);
        lookup("D1", "method=接口方法（JDK 代理传的就是它）", m(LookupCases.Api.class, "pay"), ImplNoAnno.class,
                "REQUIRED/ro=false", src);
        lookup("D2", "method=实现方法（CGLIB 传的就是它）", m(ImplNoAnno.class, "pay"), ImplNoAnno.class,
                "REQUIRED/ro=false", src);
        lookup("E", "接口方法读写 vs 实现类类级只读", m(LookupCases.Api.class, "pay"), ImplClassReadOnly.class,
                "REQUIRED/ro=false", src);
        lookup("F", "接口方法只读 vs 实现方法 REQUIRES_NEW", m(LookupCases.Api2.class, "pay"), ImplOverridesAttr.class,
                "REQUIRES_NEW/ro=false", src);
        lookup("G", "父类方法有注解，子类不重写", m(LookupCases.Base.class, "pay"), ChildInherits.class,
                "REQUIRED/ro=false", src);
        lookup("H1", "子类重写、自己不写注解", m(ChildOverrides.class, "pay"), ChildOverrides.class,
                "REQUIRED/ro=false", src);
        lookup("H2", "子类重写并调 super", m(ChildOverridesCallsSuper.class, "pay"), ChildOverridesCallsSuper.class,
                "REQUIRED/ro=false", src);
        lookup("I", "类级写在子类、方法继承自无注解父类", m(PlainBase.class, "pay"), ChildClassAnnotated.class,
                "null", src);
        lookup("I2", "类级写在父类、方法也在父类", m(ClassAnnotatedBase.class, "pay"), ChildInheritsClassAnnotated.class,
                "REQUIRED/ro=false", src);
        lookup("J1", "protected 方法", m(Guarded.class, "pay"), Guarded.class, "null", src);
        lookup("J2", "包级私有方法", m(Guarded.class, "packagePay"), Guarded.class, "null", src);
        lookup("J3", "private 方法", m(Guarded.class, "privatePay"), Guarded.class, "null", src);

        AnnotationTransactionAttributeSource open = new AnnotationTransactionAttributeSource(false);
        lookup("K", "关掉闸门后再查 protected", m(Guarded.class, "pay"), Guarded.class, "REQUIRED/ro=false", open);
        lookup("L", "关掉闸门后再查 private（查得到 ≠ 拦得到）", m(Guarded.class, "privatePay"), Guarded.class,
                "REQUIRED/ro=false", open);
    }

    private static void lookup(String label, String note, Method method, Class<?> target, String expect,
                               AnnotationTransactionAttributeSource src) {
        String key = Attr.key(src.getTransactionAttribute(method, target));
        check(label + " " + note, key.equals(expect),
                method.getDeclaringClass().getSimpleName() + "#" + method.getName()
                        + " @ " + target.getSimpleName() + " → " + key + "（预期 " + expect + "）");
    }

    // ================================================================== S2 运行时（Day 4，P1~P7）

    /**
     * 属性读出来之后，代理到底有没有开事务。
     *
     * <p>P4 是这组里唯一「证伪」的一段：属性一条都没读出来时，后处理器连代理都不造 ——
     * 所以断言要同时看两件事：{@code begin=0} 且 {@code isAopProxy=false}。
     */
    static void s2RuntimeLookup() {
        head("S2 运行时（Day 4）：读出来之后有没有开事务");

        Run p1 = runIn(false, IfaceImpl.class, IfaceApi.class, Db.ds(), b -> ((IfaceApi) b).pay(51));
        check("P1 JDK 代理 + 注解写在接口方法上 → begin=1", p1.begin == 1, "begin=" + p1.begin);
        check("P1 那一行数据落了库（有事务）", p1.ids.contains(51), "ids=" + p1.ids);

        Run p2 = runIn(true, IfaceImpl.class, IfaceImpl.class, Db.ds(), b -> ((IfaceImpl) b).pay(51));
        check("P2 CGLIB 代理 + 同一个实现类 → begin=1（CGLIB 也读得到接口注解）",
                p2.begin == 1, "begin=" + p2.begin);

        Run p3 = runIn(true, PayChildOverrides.class, PayChildOverrides.class, Db.ds(),
                b -> ((PayChildOverrides) b).pay(51));
        check("P3 父类方法有注解、子类重写 → begin=1（父类注解没失效）", p3.begin == 1, "begin=" + p3.begin);

        Run p4 = runIn(true, PayChildClassAnnotatedPlain.class, PayChildClassAnnotatedPlain.class, Db.ds(),
                b -> ((PayChildClassAnnotatedPlain) b).pay(51));
        check("P4 类级注解在子类 + 方法继承自无注解父类 → begin=0", p4.begin == 0, "begin=" + p4.begin);
        check("P4 连代理都没造（isAopProxy=false）", !AopUtils.isAopProxy(p4.bean),
                "代理类型=" + proxyOf(p4.bean));
        check("P4 那行是 autocommit 当场落的（照样进了库）", p4.ids.contains(51), "ids=" + p4.ids);

        Run p5 = runIn(true, PayChildCallsSuper.class, PayChildCallsSuper.class, Db.ds(),
                b -> ((PayChildCallsSuper) b).pay(51));
        check("P5 子类重写并调 super → 只开 1 个事务", p5.begin == 1, "begin=" + p5.begin);
        check("P5 两行都进了库（951 是自己的、51 是 super 的）",
                p5.ids.contains(51) && p5.ids.contains(951), "ids=" + p5.ids);

        Run p6 = runIn(false, ImplClassReadOnly.class, LookupCases.Api.class, Db.ds(),
                b -> ((LookupCases.Api) b).pay());
        check("P6 接口方法属性压过实现类类级只读 → begin=1", p6.begin == 1, "begin=" + p6.begin);
        check("P6 连接不是只读（接口那套属性赢了）", p6.trace.stream().anyMatch(l -> l.contains("conn.readOnly=false")),
                lastTrace(p6));

        Run p7 = runIn(true, ReadOnlyWriter.class, ReadOnlyWriter.class, Db.ds(),
                b -> ((ReadOnlyWriter) b).pay(51));
        check("P7 只读事务里 begin=1（进得去）", p7.begin == 1, "begin=" + p7.begin);
    }

    /** 一次调用的观察结果：电表读数 + 异常 + 库里剩下的 id + 连上来的 Trace。 */
    private static final class Run {

        int begin;
        int commit;
        int rollback;
        int suspend;
        Throwable caught;
        Object bean;
        List<Integer> ids = List.of();
        List<String> trace = List.of();
    }

    private static Run runIn(boolean cglib, Class<?> beanClass, Class<?> lookupType, DataSource ds, Body body) {
        Db.reset();
        Trace.start();
        Run r = new Run();
        try (AnnotationConfigApplicationContext ctx = newCtx(cglib, ds, beanClass)) {
            CountingTxManager tm = ctx.getBean(CountingTxManager.class);
            tm.resetCounters();
            r.bean = ctx.getBean(lookupType);
            try {
                body.accept(r.bean);
            } catch (Throwable t) {
                r.caught = t;
            }
            r.begin = tm.beginCount;
            r.commit = tm.commitCount;
            r.rollback = tm.rollbackCount;
            r.suspend = tm.suspendCount;
        }
        r.ids = Db.ids();
        r.trace = List.copyOf(Trace.lines());
        return r;
    }

    private static AnnotationConfigApplicationContext newCtx(boolean cglib, DataSource ds, Class<?>... beans) {
        AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext();
        ctx.register(cglib ? CglibCfg.class : JdkCfg.class);
        ctx.registerBean("ds", DataSource.class, () -> ds);
        for (Class<?> bean : beans) {
            ctx.registerBean(bean);
        }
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

    private static String lastTrace(Run r) {
        for (String line : r.trace) {
            if (line.contains("readOnly")) {
                return line.trim();
            }
        }
        return "Trace 里没有 readOnly 那一行";
    }

    // ================================================================== S3 失效形态（Day 1，6 条）

    /**
     * 两条分界线分开验：<b>拦截器进没进</b>（三个 0 次），<b>进去了滚不滚</b>（受检异常照样提交）。
     * 三个 0 次每个都配同一个代理上的 1 次对照。
     */
    static void s3FailShapes() throws Exception {
        head("S3 失效形态（Day 1）：0 次 / 0 次 / 0 次 / 进去了也提交");

        try (AnnotationConfigApplicationContext ctx = newCtx(false, Db.ds(), PayServiceImpl.class)) {
            CountingTxManager tm = ctx.getBean(CountingTxManager.class);
            PayService svc = ctx.getBean(PayService.class);

            tm.resetCounters();
            Db.reset();
            Run s0 = invoke(tm, () -> svc.payThenFail("S0"));
            check("S0 对照：外部调 payThenFail → begin=1 rollback=1 行数=2",
                    s0.begin == 1 && s0.rollback == 1 && s0.ids.size() == 2,
                    "ask=" + s0.begin + " rollback=" + s0.rollback + " ids=" + s0.ids);

            tm.resetCounters();
            Db.reset();
            Run s1 = invoke(tm, () -> svc.checkout("S1"));
            check("S1 自调用 this.payThenFail → ask=0 begin=0 行数=3（脏数据）",
                    s1.begin == 0 && s1.ids.size() == 3, "begin=" + s1.begin + " ids=" + s1.ids);

            tm.resetCounters();
            Db.reset();
            Run s4 = invoke(tm, () -> svc.chargeChecked());
            check("S4 受检异常 + 默认注解 → begin=1 但 commit=1 行数=3",
                    s4.begin == 1 && s4.commit == 1 && s4.ids.size() == 3,
                    "begin=" + s4.begin + " commit=" + s4.commit + " ids=" + s4.ids);

            tm.resetCounters();
            Db.reset();
            Run s5 = invoke(tm, () -> svc.chargeCheckedFixed());
            check("S5 同一个异常 + rollbackFor=Exception → commit=0 rollback=1 行数=2",
                    s5.commit == 0 && s5.rollback == 1 && s5.ids.size() == 2,
                    "commit=" + s5.commit + " rollback=" + s5.rollback + " ids=" + s5.ids);
        }

        try (AnnotationConfigApplicationContext ctx = newCtx(true, Db.ds(), PayServiceImpl.class)) {
            CountingTxManager tm = ctx.getBean(CountingTxManager.class);
            PayServiceImpl svc = ctx.getBean(PayServiceImpl.class);

            tm.resetCounters();
            Db.reset();
            Run s3 = invoke(tm, () -> svc.auditThenFail("S3"));
            check("S3 CGLIB 下 final 方法 → begin=0 行数=3（子类覆写不了 final）",
                    s3.begin == 0 && s3.ids.size() == 3, "begin=" + s3.begin + " ids=" + s3.ids);

            tm.resetCounters();
            Db.reset();
            Run s3a = invoke(tm, () -> svc.auditReadField("S3a"));
            check("S3a final 方法读注入字段 → No DataSource specified（跑在空壳上）",
                    s3a.caught instanceof IllegalArgumentException
                            && String.valueOf(s3a.caught.getMessage()).contains("No DataSource"),
                    describe(s3a.caught) + "  ids=" + s3a.ids);
        }
    }

    /** 不包 Runnable：被测方法里有 {@code throws Exception} 的，Runnable 接不住。 */
    private static Run invoke(CountingTxManager tm, Action body) {
        Run r = new Run();
        try {
            body.run();
        } catch (Throwable t) {
            r.caught = t;
        }
        r.begin = tm.beginCount;
        r.commit = tm.commitCount;
        r.rollback = tm.rollbackCount;
        r.suspend = tm.suspendCount;
        r.ids = Db.ids();
        return r;
    }

    // ================================================================== S4 传播（Day 1，4 条）

    /**
     * 传播行为没法靠「最后数据对不对」分辨，判据只有 {@code begin} 的次数和 {@code suspend}。
     * 三个 case 的外层一模一样：插 11 → 调内层 → 抛异常。
     */
    static void s4Propagation() {
        head("S4 传播（Day 1）：判据只有 begin 的次数和 suspend");

        try (AnnotationConfigApplicationContext ctx = newCtx(true, Db.ds(), InnerService.class, OuterService.class)) {
            CountingTxManager tm = ctx.getBean(CountingTxManager.class);
            OuterService outer = ctx.getBean(OuterService.class);

            tm.resetCounters();
            Db.reset();
            Run p1 = invoke(tm, outer::outRequired);
            check("P1 REQUIRED：begin=1、外层回滚把内层那行一起带走",
                    p1.begin == 1 && p1.rollback == 1 && p1.ids.equals(List.of(1, 2)),
                    "begin=" + p1.begin + " rollback=" + p1.rollback + " ids=" + p1.ids);

            tm.resetCounters();
            Db.reset();
            Run p2 = invoke(tm, outer::outNew);
            check("P2 REQUIRES_NEW：begin=2 suspend=1（换了一条连接）",
                    p2.begin == 2 && p2.suspend == 1, "begin=" + p2.begin + " suspend=" + p2.suspend);
            check("P2 内层已提交的 22 留在库里（外层回滚带不走）",
                    p2.ids.equals(List.of(1, 2, 22)), "ids=" + p2.ids);

            tm.resetCounters();
            Db.reset();
            Run p3 = invoke(tm, outer::outCatchInner);
            check("P3 内层 REQUIRED 炸 + 外层 catch → UnexpectedRollbackException，两行全没",
                    p3.caught instanceof UnexpectedRollbackException && p3.ids.equals(List.of(1, 2)),
                    describe(p3.caught) + " ids=" + p3.ids);
        }
    }

    // ================================================================== S5 嵌套（Day 3，9 条）

    /**
     * {@code NESTED} 的全部动作都在连接上，管理器那层一个方法都不多调 ——
     * 所以只看 {@code begin/commit/rollback} 会和「什么都没发生」长得一模一样，
     * 必须往 JDBC 层装第二块表（{@link SavepointMeter}）。
     */
    static void s5Nested() {
        head("S5 嵌套（Day 3）：管理器那层什么都没干，动作全在 JDBC 层");

        SavepointMeter meter = new SavepointMeter(Db.ds());

        try (AnnotationConfigApplicationContext ctx =
                     newCtx(true, meter, NestInner.class, NestOuter.class)) {
            CountingTxManager tm = ctx.getBean(CountingTxManager.class);
            check("S0 nestedTransactionAllowed 默认是开的（DataSourceTransactionManager:136）",
                    tm.isNestedTransactionAllowed(), "isNestedTransactionAllowed=" + tm.isNestedTransactionAllowed());

            NestOuter outer = ctx.getBean(NestOuter.class);

            meter.reset();
            tm.resetCounters();
            Db.reset();
            Run s1 = invoke(tm, outer::nestedInnerFails);
            check("NESTED 内层炸 + 外层提交 → 管理器层 begin=1 commit=1 rollback=0",
                    s1.begin == 1 && s1.commit == 1 && s1.rollback == 0,
                    "begin=" + s1.begin + " commit=" + s1.commit + " rollback=" + s1.rollback);
            check("NESTED 内层的「回滚」是 rollback(savepoint)、「提交」是 releaseSavepoint",
                    meter.setSavepointCount == 1 && meter.rollbackToSavepointCount == 1
                            && meter.releaseCount == 1,
                    meter.summary());
            check("NESTED 只丢内层那行：ids=[1,2,11,12]",
                    s1.ids.equals(List.of(1, 2, 11, 12)), "ids=" + s1.ids);

            meter.reset();
            tm.resetCounters();
            Db.reset();
            Run s2 = invoke(tm, outer::nestedInnerOkOuterFails);
            check("保存点是断点不是保护罩：外层一炸，内层已 release 的也跟着没",
                    s2.caught instanceof IllegalStateException && s2.ids.equals(List.of(1, 2)),
                    describe(s2.caught) + " ids=" + s2.ids);

            meter.reset();
            tm.resetCounters();
            Db.reset();
            Run s3 = invoke(tm, outer::newInnerFails);
            check("同场景换 REQUIRES_NEW：结果一样、代价不同（begin=2 suspend=1）",
                    s3.begin == 2 && s3.suspend == 1 && s3.ids.equals(List.of(1, 2, 11, 12)),
                    "begin=" + s3.begin + " suspend=" + s3.suspend + " ids=" + s3.ids);

            meter.reset();
            tm.resetCounters();
            Db.reset();
            Run s6c = invoke(tm, outer::notSupportedInsideTx);
            check("NOT_SUPPORTED 不报错、用 autocommit 连接跑（46 当场落地、commit=0）",
                    s6c.caught instanceof IllegalStateException && s6c.commit == 0 && s6c.ids.contains(46),
                    "commit=" + s6c.commit + " ids=" + s6c.ids);
        }

        head("S5b 关掉开关之后：NESTED 直接报错，一个保存点都不打");
        SavepointMeter m2 = new SavepointMeter(Db.ds());
        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext()) {
            ctx.register(NoNestedCfg.class);
            ctx.registerBean("ds", DataSource.class, () -> m2);
            ctx.registerBean(NestInner.class);
            ctx.registerBean(NestOuter.class);
            ctx.refresh();

            CountingTxManager tm = ctx.getBean(CountingTxManager.class);
            m2.reset();
            tm.resetCounters();
            Db.reset();
            Run s7 = invoke(tm, ctx.getBean(NestOuter.class)::nestedUncaught);
            check("setNestedTransactionAllowed(false) 后写 NESTED → NestedTransactionNotSupportedException",
                    s7.caught instanceof NestedTransactionNotSupportedException
                            && m2.setSavepointCount == 0,
                    describe(s7.caught) + " " + m2.summary());
        }
    }

    // ================================================================== S6 隔离（Day 2，10 条）

    /**
     * 隔离级别管的不是「数据对不对」，是「你看得见别人多少事」。
     * 六组探针 + 一条落点：注解上的 isolation 到底有没有下到连接上。
     *
     * <p><b>结论只对 H2 2.2.224 负责</b>：MySQL 的 RR 靠间隙锁，这里的 RR 是快照。
     */
    static void s6Isolation() throws Exception {
        head("S6 隔离（Day 2）：四级别 × 五现象，外加 isolation 落到哪条连接");

        Iso.reset();
        try (Connection c1 = Iso.open(Iso.RC); Connection c2 = Iso.open(Iso.RU)) {
            Iso.exec(c1, "UPDATE account SET balance = 999 WHERE id = 1");
            int seen = Iso.balance(c2, 1);
            c1.rollback();
            check("脏读：RU 读到别人未提交的 999", seen == 999, "c2 读到 " + seen);
        }

        Iso.reset();
        try (Connection c1 = Iso.open(Iso.RC); Connection c2 = Iso.open(Iso.RC)) {
            Iso.exec(c1, "UPDATE account SET balance = 999 WHERE id = 1");
            int seen = Iso.balance(c2, 1);
            c1.rollback();
            check("脏读：RC 读不到（读到 1000）", seen == 1000, "c2 读到 " + seen);
        }

        Iso.reset();
        try (Connection c1 = Iso.open(Iso.RC); Connection c2 = Iso.open(Iso.RC)) {
            int first = Iso.balance(c1, 1);
            Iso.exec(c2, "UPDATE account SET balance = 555 WHERE id = 1");
            c2.commit();
            int second = Iso.balance(c1, 1);
            check("不可重复读：RC 下同一条 SQL 两次不同（1000 → 555）",
                    first == 1000 && second == 555, first + " → " + second);
        }

        Iso.reset();
        try (Connection c1 = Iso.open(Iso.RR); Connection c2 = Iso.open(Iso.RC)) {
            int first = Iso.balance(c1, 1);
            Iso.exec(c2, "UPDATE account SET balance = 555 WHERE id = 1");
            c2.commit();
            int second = Iso.balance(c1, 1);
            check("不可重复读：RR 下两次都是 1000（快照，不是间隙锁）",
                    first == 1000 && second == 1000, first + " → " + second);
        }

        Iso.reset();
        try (Connection c1 = Iso.open(Iso.RC); Connection c2 = Iso.open(Iso.RC)) {
            int first = Iso.countPoor(c1);
            Iso.exec(c2, "INSERT INTO account VALUES (3, 'carol', 500)");
            c2.commit();
            int second = Iso.countPoor(c1);
            check("幻读：RC 下范围行数 2 → 3", first == 2 && second == 3, first + " → " + second);
        }

        Iso.reset();
        try (Connection c1 = Iso.open(Iso.RR); Connection c2 = Iso.open(Iso.RC)) {
            int first = Iso.countPoor(c1);
            Iso.exec(c2, "INSERT INTO account VALUES (3, 'carol', 500)");
            c2.commit();
            int second = Iso.countPoor(c1);
            check("幻读：RR 下还是 2 行", first == 2 && second == 2, first + " → " + second);
        }

        Lost rc = lostUpdate(Iso.RC);
        check("丢失更新：RC 下写入成功，555 被覆盖成 1100",
                rc.overwritten && rc.finalValue == 1100, rc.detail);

        Lost rr = lostUpdate(Iso.RR);
        Lost ser = lostUpdate(Iso.SER);
        check("丢失更新：RR / SER 抛 40001（文案写 Deadlock，实际是写冲突）",
                !rr.overwritten && rr.errorCode == 40001 && !ser.overwritten && ser.errorCode == 40001,
                "RR=" + rr.detail + " ｜ SER=" + ser.detail);

        List<String> skew = new ArrayList<>();
        boolean allBroken = true;
        for (int level : Iso.ALL) {
            int sum = writeSkew(level);
            skew.add(Iso.shortName(level) + "=" + sum);
            allBroken &= sum == -100;
        }
        check("写偏斜：四个级别全都没挡住（各扣 150，总额 -100）", allBroken, String.join(" ", skew));

        DataSourceTransactionManager tm = new DataSourceTransactionManager(Db.ds());
        TransactionTemplate outer = new TransactionTemplate(tm);
        outer.setIsolationLevel(org.springframework.transaction.TransactionDefinition.ISOLATION_REPEATABLE_READ);

        int[] levels = new int[2];
        outer.execute(status -> {
            levels[0] = isolationOf();
            TransactionTemplate inner = new TransactionTemplate(tm);
            inner.setPropagationBehavior(
                    org.springframework.transaction.TransactionDefinition.PROPAGATION_REQUIRED);
            inner.setIsolationLevel(org.springframework.transaction.TransactionDefinition.ISOLATION_SERIALIZABLE);
            inner.execute(s -> {
                levels[1] = isolationOf();
                return null;
            });
            return null;
        });
        check("isolation 落到连接上：模板写 RR → 事务里连接级别 = 4", levels[0] == 4, "连接级别=" + levels[0]);
        check("内层写 SER 静默无效（还是 4，没有报错）", levels[1] == 4, "内层连接级别=" + levels[1]);
    }

    /** 事务里那条连接（不是新开一条）。 */
    private static int isolationOf() {
        try {
            return DataSourceUtils.getConnection(Db.ds()).getTransactionIsolation();
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    private record Lost(boolean overwritten, int errorCode, int finalValue, String detail) {
    }

    private static Lost lostUpdate(int level) throws SQLException {
        Iso.reset();
        boolean overwritten;
        int errorCode = 0;
        String outcome;
        int read;
        try (Connection c1 = Iso.open(level); Connection c2 = Iso.open(Iso.RC)) {
            read = Iso.balance(c1, 1);
            Iso.exec(c2, "UPDATE account SET balance = 555 WHERE id = 1");
            c2.commit();
            try {
                Iso.exec(c1, "UPDATE account SET balance = " + (read + 100) + " WHERE id = 1");
                c1.commit();
                overwritten = true;
                outcome = "写入成功";
            } catch (SQLException e) {
                errorCode = e.getErrorCode();
                c1.rollback();
                overwritten = false;
                outcome = "写入失败 " + e.getErrorCode();
            }
        }
        int finalValue = committedBalance(1);
        return new Lost(overwritten, errorCode, finalValue,
                "c1 读到 " + read + " → c2 提交 555 → c1 写 " + (read + 100) + "：" + outcome
                        + "，库里最终 " + finalValue);
    }

    private static int writeSkew(int level) throws SQLException {
        Iso.resetTo(100, 100);
        try (Connection c1 = Iso.open(level); Connection c2 = Iso.open(level)) {
            Iso.exec(c1, "UPDATE account SET balance = balance - 150 WHERE id = 1");
            c1.commit();
            Iso.exec(c2, "UPDATE account SET balance = balance - 150 WHERE id = 2");
            c2.commit();
        }
        return committedSum();
    }

    private static int committedBalance(int id) throws SQLException {
        try (Connection c = DriverManager.getConnection(Db.URL, "sa", "");
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT balance FROM account WHERE id = " + id)) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private static int committedSum() throws SQLException {
        try (Connection c = DriverManager.getConnection(Db.URL, "sa", "");
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT SUM(balance) FROM account")) {
            rs.next();
            return rs.getInt(1);
        }
    }

    // ================================================================== S7 readOnly（2 条）

    /**
     * {@code readOnly} 只对 H2 成立的那半句必须单独放：指令确实下发了，库不认。
     * 换 MySQL 必须重跑这一段 —— 所以这里留一个显式的 TODO 行写在封板表里。
     */
    static void s7ReadOnly() {
        head("S7 readOnly（Day 4）：指令下发了，H2 不认 —— 只对 H2 成立");

        RoMeter meter = new RoMeter(Db.ds());
        Run p7 = runIn(true, ReadOnlyWriter.class, ReadOnlyWriter.class, meter,
                b -> ((ReadOnlyWriter) b).pay(51));

        check("readOnly 事务里写一行仍然成功（H2 既不记标记也不拦写）",
                p7.ids.contains(51), "ids=" + p7.ids);
        check("但 setReadOnly(true) 确实下发到连接上了（指令没丢）",
                meter.setReadOnlyCount.get() >= 1, meter.summary());

        System.out.println("    ⚠ 待复验：本条结论只在 H2 2.2.224 上成立，换 MySQL 必须重跑这一段。");
    }

    // ================================================================== 封板表

    static void board() {
        System.out.println();
        System.out.println("=== S8. 封板表 ===");
        for (String r : RESULTS) {
            System.out.println("  " + r);
        }
        System.out.println();
        System.out.println("  " + (RESULTS.size() - failed) + " / " + RESULTS.size() + " 条通过");
        System.out.println();
        System.out.println("  [TODO] readOnly 那条只对 H2 成立 —— 换 MySQL 后重跑 S7，别把它当成通用结论。");
    }

    // ================================================================== 工具

    private static void head(String s) {
        System.out.println("=== " + s + " ===");
    }

    private static void check(String name, boolean ok, String detail) {
        RESULTS.add((ok ? "[PASS] " : "[FAIL] ") + name
                + (detail == null || detail.isEmpty() ? "" : "   (" + detail + ")"));
        if (!ok) {
            failed++;
        }
        System.out.println("    " + (ok ? "✓ " : "✗ ") + name
                + (detail == null || detail.isEmpty() ? "" : "   " + detail));
    }

    private static String describe(Throwable t) {
        if (t == null) {
            return "无异常";
        }
        String msg = t.getMessage();
        return t.getClass().getSimpleName() + (msg == null ? "" : ": " + msg);
    }

    private static Method m(Class<?> c, String name) {
        try {
            return c.getDeclaredMethod(name);
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException(c.getSimpleName() + "." + name + " 不存在", e);
        }
    }

    @FunctionalInterface
    private interface Body {

        void accept(Object bean) throws Exception;
    }

    @FunctionalInterface
    private interface Action {

        void run() throws Exception;
    }

    // ================================================================== 两个容器（只差代理模式）

    @Configuration
    @EnableTransactionManagement
    static class JdkCfg {

        @Bean
        public CountingTxManager txManager(DataSource ds) {
            return new CountingTxManager(ds);
        }
    }

    @Configuration
    @EnableTransactionManagement(proxyTargetClass = true)
    static class CglibCfg {

        @Bean
        public CountingTxManager txManager(DataSource ds) {
            return new CountingTxManager(ds);
        }
    }

    /** 唯一区别：把嵌套关掉。 */
    @Configuration
    @EnableTransactionManagement
    static class NoNestedCfg {

        @Bean
        public CountingTxManager txManager(DataSource ds) {
            CountingTxManager m = new CountingTxManager(ds);
            m.setNestedTransactionAllowed(false);
            return m;
        }
    }
}
