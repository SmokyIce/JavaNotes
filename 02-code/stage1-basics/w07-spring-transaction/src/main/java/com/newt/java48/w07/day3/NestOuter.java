package com.newt.java48.w07.day3;

import com.newt.java48.w07.day1.support.Db;
import com.newt.java48.w07.day1.support.Trace;
import com.newt.java48.w07.day3.support.SavepointMeter;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * 外层服务。每个方法都是「插一行 11 → 调内层 → 插一行 12 → 决定自己成不成功」。
 *
 * <p>四种组合，只换内层的传播行为：NESTED 内层炸 / NESTED 外层炸 / REQUIRES_NEW 内层炸 /
 * REQUIRED 内层炸。数据落在哪，就说明这个传播行为到底是什么。
 */
public class NestOuter {

    private final DataSource ds;
    private final NestInner inner;

    public NestOuter(DataSource ds, NestInner inner) {
        this.ds = ds;
        this.inner = inner;
    }

    /** ① NESTED：内层炸，外层 catch 住继续提交 —— 只丢内层那一行。 */
    @Transactional
    public void nestedInnerFails() {
        Connection c = DataSourceUtils.getConnection(ds);
        Trace.log("outer 进入 REQUIRED  " + SavepointMeter.id(c) + "  自己看得到 " + rows(c) + " 行");
        insert(c, 11, "outer-before");
        Trace.log("outer 插入 id=11（未提交）");
        try {
            inner.nestedFail();
        } catch (IllegalStateException e) {
            Trace.log("outer catch 住内层异常：" + e.getMessage() + " —— 继续干自己的活");
        }
        insert(c, 12, "outer-after");
        Trace.log("outer 又插入 id=12，正常返回 -> 外层提交");
    }

    /** ② NESTED：内层成功，外层最后炸 —— 保存点白打，因为整个事务都要回滚。 */
    @Transactional
    public void nestedInnerOkOuterFails() {
        Connection c = DataSourceUtils.getConnection(ds);
        Trace.log("outer 进入 REQUIRED  " + SavepointMeter.id(c) + "  自己看得到 " + rows(c) + " 行");
        insert(c, 11, "outer-before");
        Trace.log("outer 插入 id=11");
        inner.nestedOk();
        insert(c, 12, "outer-after");
        Trace.log("outer 插入 id=12，然后抛异常 -> 整体回滚");
        throw new IllegalStateException("外层失败");
    }

    /** ③ REQUIRES_NEW：内层炸，外层 catch 住继续提交 —— 结果和 ① 一样，代价不一样。 */
    @Transactional
    public void newInnerFails() {
        Connection c = DataSourceUtils.getConnection(ds);
        Trace.log("outer 进入 REQUIRED  " + SavepointMeter.id(c) + "  自己看得到 " + rows(c) + " 行");
        insert(c, 11, "outer-before");
        Trace.log("outer 插入 id=11（未提交）");
        try {
            inner.newFail();
        } catch (IllegalStateException e) {
            Trace.log("outer catch 住内层异常：" + e.getMessage() + " —— 继续干自己的活");
        }
        insert(c, 12, "outer-after");
        Trace.log("outer 又插入 id=12，正常返回 -> 外层提交");
    }

    /** ④ REQUIRED：内层炸，外层 catch 住 —— 看着没事，提交时炸 UnexpectedRollbackException。 */
    @Transactional
    public void requiredInnerFails() {
        Connection c = DataSourceUtils.getConnection(ds);
        Trace.log("outer 进入 REQUIRED  " + SavepointMeter.id(c) + "  自己看得到 " + rows(c) + " 行");
        insert(c, 11, "outer-before");
        Trace.log("outer 插入 id=11（未提交）");
        try {
            inner.requiredFail();
        } catch (IllegalStateException e) {
            Trace.log("outer catch 住内层异常：" + e.getMessage() + " —— 以为可以继续");
        }
        insert(c, 12, "outer-after");
        Trace.log("outer 又插入 id=12，正常返回");
    }

    /** ⑤ 没有外层事务时调 NESTED 内层 —— 没有「外层」可以打点，它自己开一个正常事务。 */
    public void nestedWithoutOuter() {
        Trace.log("调用方直接调 inner.nestedOk()，外层没有任何事务");
        inner.nestedOk();
    }

    /** ⑥ MANDATORY：外层没有事务 —— 应当直接拒绝。 */
    public void mandatoryWithoutTx() {
        Trace.log("外层没有事务，直接调 inner.mandatory()");
        inner.mandatory();
    }

    /** ⑦ NEVER：外层有事务 —— 应当直接拒绝，但外层自己不受影响。 */
    @Transactional
    public void neverInsideTx() {
        Connection c = DataSourceUtils.getConnection(ds);
        Trace.log("outer 进入 REQUIRED  " + SavepointMeter.id(c) + "  自己看得到 " + rows(c) + " 行");
        insert(c, 11, "outer-before");
        Trace.log("outer 插入 id=11（未提交），然后调 inner.never()");
        try {
            inner.never();
        } catch (RuntimeException e) {
            Trace.log("outer catch 住：" + e.getClass().getSimpleName() + " —— 外层照常提交");
        }
        Trace.log("outer 正常返回");
    }

    /** ⑧ NOT_SUPPORTED：挂起外层，内层在 autocommit 下插一行，然后外层故意失败。 */
    @Transactional
    public void notSupportedInsideTx() {
        Connection c = DataSourceUtils.getConnection(ds);
        Trace.log("outer 进入 REQUIRED  " + SavepointMeter.id(c) + "  自己看得到 " + rows(c) + " 行");
        insert(c, 11, "outer-before");
        Trace.log("outer 插入 id=11（未提交），然后调 inner.notSupported()");
        inner.notSupported();
        Trace.log("outer 从 inner 返回，旁观者此刻看到 " + Db.ids() + " <- 46 已经提交了");
        throw new IllegalStateException("外层失败 -> 只能带走自己的 11");
    }

    /** ⑨ 不 catch 的 NESTED 调用 —— 用来收「管理器不允许嵌套」的报错原文。 */
    @Transactional
    public void nestedUncaught() {
        Connection c = DataSourceUtils.getConnection(ds);
        Trace.log("outer 进入 REQUIRED  " + SavepointMeter.id(c));
        insert(c, 11, "outer-before");
        Trace.log("outer 插入 id=11，然后直接调 inner.nestedOk()（不 catch）");
        inner.nestedOk();
        insert(c, 12, "outer-after");
    }

    private void insert(Connection c, int id, String tag) {
        try {
            Db.insert(c, id, tag, 100);
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    private static int rows(Connection c) {
        try {
            return Db.countOn(c);
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }
}
