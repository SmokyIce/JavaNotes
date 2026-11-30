package com.newt.java48.w06.day3;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** 只为了让切点有个抓手：{@code @annotation(...)} 比 {@code within(嵌套类)} 稳。 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface Watch {
}
