package com.newt.java48.w08.day3.support;

import java.util.HashMap;
import java.util.Map;

import org.springframework.lang.Nullable;
import org.springframework.web.context.request.RequestAttributes;

/**
 * 一个能装东西的最小「请求上下文」。
 *
 * <p>为什么不用真的 {@code ServletRequestAttributes}：那要拖进 servlet-api，还要造一个假 HttpServletRequest，
 * 今天是量「上下文能不能过线程」，不是量 Servlet。{@link RequestAttributes} 就是一个接口，
 * 自己实现九个方法就够了，行为和 Web 环境里那份在这个用途上完全一样。
 *
 * <p>为什么只是多引了一个 jar：{@code RequestContextHolder} 住在 {@code spring-web} 里，
 * 而 W07/W08 的 {@code lib/} 一直没有这个包 —— 今天补上 twelfth 个（1,660,324 B）。
 * 顺手把「它内部是不是 NamedThreadLocal」这件事也从源码里确认了一遍（见 {@code day3-spring-source.txt}）。
 */
public class ReqAttrs implements RequestAttributes {

    private final Map<String, Object> attrs = new HashMap<>();

    /** 造一个带 traceId 的上下文，方便在子线程里读出来对撞。 */
    public static ReqAttrs of(String traceId) {
        ReqAttrs a = new ReqAttrs();
        a.setAttribute("traceId", traceId, SCOPE_REQUEST);
        return a;
    }

    @Override
    @Nullable
    public Object getAttribute(String name, int scope) {
        return attrs.get(name);
    }

    @Override
    public void setAttribute(String name, Object value, int scope) {
        attrs.put(name, value);
    }

    @Override
    public void removeAttribute(String name, int scope) {
        attrs.remove(name);
    }

    @Override
    public String[] getAttributeNames(int scope) {
        return attrs.keySet().toArray(new String[0]);
    }

    @Override
    public void registerDestructionCallback(String name, Runnable callback, int scope) {
        // 这个假上下文没有生命周期，销毁回调直接丢掉
    }

    @Override
    @Nullable
    public Object resolveReference(String key) {
        return null;
    }

    @Override
    public String getSessionId() {
        return "fake-session";
    }

    @Override
    public Object getSessionMutex() {
        return this;
    }
}
