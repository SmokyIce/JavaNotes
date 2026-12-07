package com.newt.java48.w08.day1.app;

import java.util.concurrent.Future;

import com.newt.java48.w08.day1.support.Beat;
import org.springframework.aop.support.AopUtils;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.AsyncResult;

/**
 * 被测对象：一个没有实现任何接口的普通类。
 *
 * 故意不实现接口 —— 这样 Spring 只能选 CGLIB，才能演示「final 方法覆写不了」。
 * 方法体里都带一句「我在哪个线程」，这是唯一不能作假的判据：
 * 耗时会被 JIT、被空壳、被 sleep(0) 骗过去，线程名不会。
 */
public class Job {

    /** 故意不写 final：final 方法在 CGLIB 空壳上读的就是这个字段的默认值 0。 */
    private long cost = 300;

    public void setCost(long cost) {
        this.cost = cost;
    }

    public long getCost() {
        return cost;
    }

    /** 对照组：外部调用 + 有 @Async，应该换线程。 */
    @Async
    public Future<String> fast(String tag) {
        return work(tag, this.cost);
    }

    /** 形态二：同类内部调用。外部方法本身没有注解，它 new 不出代理，只能走 this。 */
    public Future<String> viaSelf(String tag) {
        Beat.say(tag, "外部方法（无注解）开始，this 是不是代理：" + AopUtils.isAopProxy(this));
        Future<String> f = this.fast(tag + "/self");
        Beat.say(tag, "外部方法已经把 this.fast() 调完了");
        return f;
    }

    /**
     * 形态三：final 方法上加 @Async。
     * CGLIB 靠「生成子类 + 覆写」工作，final 覆写不了 → 拦截器装不上去。
     * 注意它读 this.cost 会读到 0（跑在空壳上），于是耗时看起来是 0 —— 千万别把这当「异步成功」。
     */
    @Async
    public final Future<String> sealed(String tag) {
        Beat.say(tag, "final 方法体开始，this.cost = " + this.cost + "（空壳上的默认值）");
        return work(tag, this.cost);
    }

    /** 公共的执行体：进线程、干活、带着「我是谁」返回。 */
    private Future<String> work(String tag, long cost) {
        Beat.say(tag, "方法体开始，睡 " + cost + "ms");
        Beat.sleep(cost);
        Beat.say(tag, "方法体结束");
        return AsyncResult.forValue(tag + "@" + Beat.who());
    }
}
