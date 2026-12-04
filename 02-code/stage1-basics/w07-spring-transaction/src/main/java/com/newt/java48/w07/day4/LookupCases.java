package com.newt.java48.w07.day4;

import com.newt.java48.w07.day1.support.Db;
import com.newt.java48.w07.day1.support.Trace;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * 所有「注解摆在哪」的靶子，做成嵌套类，一个文件看全。
 *
 * <p>每组只让一个变量动：注解写在方法上 / 写在类上 / 写在接口方法上 / 写在父类方法上。
 * 这样查出来的差别，只能由「写在哪儿」解释，掺不进别的原因。
 *
 * <p>带 {@code DataSource} 构造器的类会拿去给容器造 Bean；纯查询用的类不碰数据库。
 */
public class LookupCases {

    // ---------------------------------------------------------------- 一组：方法 vs 类

    /** A：只有方法上有。 */
    public static class MethodOnly {

        @Transactional
        public void pay() {
        }
    }

    /** B：只有类上有。 */
    @Transactional
    public static class ClassOnly {

        public void pay() {
        }
    }

    /** C：类上写只读，方法上写默认读写 —— 看谁赢。 */
    @Transactional(readOnly = true)
    public static class ClassReadOnly {

        @Transactional
        public void pay() {
        }
    }

    // ---------------------------------------------------------------- 二组：接口 vs 实现

    /** 接口方法上有注解，实现方法上什么都没有 —— 这是「注解写接口上」的经典争议。 */
    public interface Api {

        @Transactional
        void pay();
    }

    /** D/E 的靶子：实现类不带任何注解。 */
    public static class ImplNoAnno implements Api {

        private final DataSource ds;

        public ImplNoAnno(DataSource ds) {
            this.ds = ds;
        }

        @Override
        public void pay() {
            Connection c = DataSourceUtils.getConnection(ds);
            Trace.log("ImplNoAnno.pay 执行，连接 autoCommit=" + autoCommit(c));
            insert(c, 51);
        }
    }

    /** E 的靶子：类上写只读，接口方法上写默认读写。 */
    @Transactional(readOnly = true)
    public static class ImplClassReadOnly implements Api {

        private final DataSource ds;

        public ImplClassReadOnly(DataSource ds) {
            this.ds = ds;
        }

        @Override
        public void pay() {
            Connection c = DataSourceUtils.getConnection(ds);
            Trace.log("ImplClassReadOnly.pay 执行，conn.readOnly=" + readOnly(c));
            insert(c, 51);
        }
    }

    /** 接口方法写只读，实现方法写 REQUIRES_NEW —— 实现方法在前，看谁赢。 */
    public interface Api2 {

        @Transactional(readOnly = true)
        void pay();
    }

    public static class ImplOverridesAttr implements Api2 {

        @Override
        @Transactional(propagation = Propagation.REQUIRES_NEW)
        public void pay() {
        }
    }

    // ---------------------------------------------------------------- 三组：父类 vs 子类

    /** 父类方法上有注解。 */
    public static class Base {

        @Transactional
        public void pay() {
        }
    }

    /** G：不重写，直接继承。 */
    public static class ChildInherits extends Base {
    }

    /** H：重写、自己不写注解 —— 父类那个还会不会生效？ */
    public static class ChildOverrides extends Base {

        @Override
        public void pay() {
        }
    }

    /** H2：重写并调 {@code super.pay()}。 */
    public static class ChildOverridesCallsSuper extends Base {

        @Override
        public void pay() {
            super.pay();
        }
    }

    /** 一个干干净净的父类：类上没有注解、方法上也没有。I 段用它当底座。 */
    public static class PlainBase {

        public void pay() {
        }
    }

    /** I：类级注解写在**子类**，方法却是从这个「没注解」的父类继承来的。 */
    @Transactional
    public static class ChildClassAnnotated extends PlainBase {
    }

    /** I2：类级注解写在**父类**，方法也在父类里 —— 正常兜底。 */
    @Transactional
    public static class ClassAnnotatedBase {

        public void pay() {
        }
    }

    public static class ChildInheritsClassAnnotated extends ClassAnnotatedBase {
    }

    // ---------------------------------------------------------------- 四组：可见性

    /** J/K/L：三种可见性各写一个注解。 */
    public static class Guarded {

        @Transactional
        protected void pay() {
        }

        @Transactional
        void packagePay() {
        }

        @Transactional
        private void privatePay() {
        }
    }

    // ---------------------------------------------------------------- 五组：没有接口

    /** 没有接口的类：容器只能选 CGLIB，和「代理模式」这个开关无关。 */
    public static class NoIface {

        private final DataSource ds;

        public NoIface(DataSource ds) {
            this.ds = ds;
        }

        @Transactional
        public void pay() {
            Connection c = DataSourceUtils.getConnection(ds);
            Trace.log("NoIface.pay 执行，连接 autoCommit=" + autoCommit(c));
            insert(c, 51);
        }
    }

    // ---------------------------------------------------------------- 真跑库的几个

    /** P1/P2：接口方法有注解，实现方法没有。JDK 代理和 CGLIB 代理传进来的 method 不是同一个。 */
    public interface IfaceApi {

        @Transactional
        void pay(int id);
    }

    public static class IfaceImpl implements IfaceApi {

        private final DataSource ds;

        public IfaceImpl(DataSource ds) {
            this.ds = ds;
        }

        @Override
        public void pay(int id) {
            Connection c = DataSourceUtils.getConnection(ds);
            Trace.log("IfaceImpl.pay(" + id + ") 执行，autoCommit=" + autoCommit(c));
            insert(c, id);
        }
    }

    /** P3：注解写在实现类的方法上 —— 两种代理都能看见。 */
    public static class ImplAnnotated implements IfaceApi {

        private final DataSource ds;

        public ImplAnnotated(DataSource ds) {
            this.ds = ds;
        }

        @Override
        @Transactional
        public void pay(int id) {
            Connection c = DataSourceUtils.getConnection(ds);
            Trace.log("ImplAnnotated.pay(" + id + ") 执行，autoCommit=" + autoCommit(c));
            insert(c, id);
        }
    }

    /** P4：父类方法有注解，子类重写、自己不带注解。 */
    public static class PayBase {

        protected final DataSource ds;

        public PayBase(DataSource ds) {
            this.ds = ds;
        }

        @Transactional
        public void pay(int id) {
            Connection c = DataSourceUtils.getConnection(ds);
            Trace.log("PayBase.pay(" + id + ") 执行，autoCommit=" + autoCommit(c));
            insert(c, id);
        }
    }

    public static class PayChildOverrides extends PayBase {

        public PayChildOverrides(DataSource ds) {
            super(ds);
        }

        @Override
        public void pay(int id) {
            Connection c = DataSourceUtils.getConnection(ds);
            Trace.log("PayChildOverrides.pay(" + id + ") 执行 —— 自己没写注解");
            insert(c, id);
        }
    }

    /** P5：重写并调 super，父类注解还在，但 super 不是代理调用。 */
    public static class PayChildCallsSuper extends PayBase {

        public PayChildCallsSuper(DataSource ds) {
            super(ds);
        }

        @Override
        public void pay(int id) {
            Trace.log("PayChildCallsSuper.pay(" + id + ") 先自己插一行，再 super.pay()");
            insert(DataSourceUtils.getConnection(ds), 900 + id);
            super.pay(id);
        }
    }

    /** P6：类级注解写在子类，方法从父类继承。 */
    @Transactional
    public static class PayChildClassAnnotated extends PayBase {

        public PayChildClassAnnotated(DataSource ds) {
            super(ds);
        }
    }

    /** P6/P7 用：类级注解写在子类，方法继承自「一点注解都没有」的父类。 */
    public static class PayPlainBase {

        protected final DataSource ds;

        public PayPlainBase(DataSource ds) {
            this.ds = ds;
        }

        public void pay(int id) {
            Connection c = DataSourceUtils.getConnection(ds);
            Trace.log("PayPlainBase.pay(" + id + ") 执行，autoCommit=" + autoCommit(c));
            insert(c, id);
        }
    }

    @Transactional
    public static class PayChildClassAnnotatedPlain extends PayPlainBase {

        public PayChildClassAnnotatedPlain(DataSource ds) {
            super(ds);
        }
    }

    /** P6/P8：只读事务里读一下、再写一行，看 readOnly 到底管不管写。 */
    public static class ReadOnlyWriter {

        private final DataSource ds;

        public ReadOnlyWriter(DataSource ds) {
            this.ds = ds;
        }

        @Transactional(readOnly = true)
        public void pay(int id) {
            Connection c = DataSourceUtils.getConnection(ds);
            Trace.log("readOnly 方法内 conn.isReadOnly() = " + readOnly(c) + "，autoCommit=" + autoCommit(c));
            try {
                insert(c, id);
                Trace.log("readOnly 事务里插入 id=" + id + " 成功（数据库没有拦）");
            } catch (RuntimeException e) {
                Trace.log("readOnly 事务里插入被拒绝：" + e.getMessage());
            }
        }
    }

    // ---------------------------------------------------------------- 工具

    private static void insert(Connection c, int id) {
        try {
            Db.insert(c, id, "case-" + id, 100);
        } catch (SQLException e) {
            throw new IllegalStateException("插入失败：" + e.getMessage(), e);
        }
    }

    private static boolean autoCommit(Connection c) {
        try {
            return c.getAutoCommit();
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean readOnly(Connection c) {
        try {
            return c.isReadOnly();
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }
}
