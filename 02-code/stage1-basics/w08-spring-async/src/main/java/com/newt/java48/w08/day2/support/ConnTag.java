package com.newt.java48.w08.day2.support;

import java.sql.Connection;
import java.util.HashMap;
import java.util.Map;

/**
 * 给连接发一个稳定编号：同一个物理连接永远同一个标签，不同连接一定不同。
 *
 * <p>为什么不直接打印 {@code conn@1a2b3c}：那个是 identityHashCode，
 * 每次跑都变，写进笔记就没法对撞了（W06 的 {@code $ProxyN}/{@code $$<hash>} 已经栽过两次）。
 * 换成 {@code conn#1} / {@code conn#2}，既能说明「换没换连接」，又是可复述的读数。
 */
public final class ConnTag {

    private static final Map<Integer, Integer> SEEN = new HashMap<>();
    private static int next = 1;

    private ConnTag() {
    }

    public static synchronized String of(Connection c) {
        return "conn#" + SEEN.computeIfAbsent(System.identityHashCode(c), k -> next++);
    }
}
