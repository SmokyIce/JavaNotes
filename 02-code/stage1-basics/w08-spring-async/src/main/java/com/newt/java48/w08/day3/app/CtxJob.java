package com.newt.java48.w08.day3.app;

import java.util.concurrent.Future;

import com.newt.java48.w08.day3.support.Read;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.AsyncResult;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

/**
 * 被测对象：把「线程本地变量还在不在」读成一个值和一条线程名。
 *
 * <p>三个变量分别代表线上最常见的三类上下文：
 *
 * <ol>
 *   <li>{@link #PLAIN} —— 普通 {@code ThreadLocal}，语义最纯粹：每条线程一份，新线程第一次读是 null；</li>
 *   <li>{@link RequestContextHolder} —— Spring Web 的请求上下文（traceId、当前用户都放这儿），
 *       内部就是一个 {@code NamedThreadLocal}，<b>默认不可继承</b>；</li>
 *   <li>第三种不是变量，是「补丁」：{@code TaskDecorator}（见 {@code support/DecoCfg}）。</li>
 * </ol>
 *
 * <p>方法体只做一件事：读一个值、连同线程名一起返回。返回值用 {@code Future} 而不是 static 字段，
 * 是因为并发下 static 会被后一个任务盖掉，读数到底属于哪次调用就说不清了（Day 2 的老规矩）。
 */
@Component
public class CtxJob {

    /** 普通 ThreadLocal：不做任何特殊处理，换线程就是换了一份。 */
    public static final ThreadLocal<String> PLAIN = new ThreadLocal<>();

    /** 同一条线程里读 —— 给「异步里读到 null」配一个「变量本身没坏」的对照。 */
    public Read readPlainHere() {
        return new Read(String.valueOf(PLAIN.get()), Thread.currentThread().getName());
    }

    @Async
    public Future<Read> readPlain() {
        return AsyncResult.forValue(now(PLAIN.get()));
    }

    /** 在异步线程里自己写、自己读：证明 null 不是「被清空」，是「这条线程从来没设过」。 */
    @Async
    public Future<Read> writeThenRead(String value) {
        PLAIN.set(value);
        Read read = now(PLAIN.get());
        PLAIN.remove();
        return AsyncResult.forValue(read);
    }

    /** 读 Spring Web 的请求上下文；没有就是 null，不抛异常。 */
    @Async
    public Future<Read> readRequest() {
        RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
        Object traceId = attrs == null ? null : attrs.getAttribute("traceId", RequestAttributes.SCOPE_REQUEST);
        return AsyncResult.forValue(now(traceId));
    }

    private Read now(Object value) {
        return new Read(String.valueOf(value), Thread.currentThread().getName());
    }
}
