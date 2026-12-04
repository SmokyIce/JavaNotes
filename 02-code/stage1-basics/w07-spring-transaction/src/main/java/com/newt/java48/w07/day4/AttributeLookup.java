package com.newt.java48.w07.day4;

import com.newt.java48.w07.day4.LookupCases.ChildClassAnnotated;
import com.newt.java48.w07.day4.LookupCases.ChildInherits;
import com.newt.java48.w07.day4.LookupCases.ChildInheritsClassAnnotated;
import com.newt.java48.w07.day4.LookupCases.ChildOverrides;
import com.newt.java48.w07.day4.LookupCases.ChildOverridesCallsSuper;
import com.newt.java48.w07.day4.LookupCases.ClassAnnotatedBase;
import com.newt.java48.w07.day4.LookupCases.ClassOnly;
import com.newt.java48.w07.day4.LookupCases.ClassReadOnly;
import com.newt.java48.w07.day4.LookupCases.Guarded;
import com.newt.java48.w07.day4.LookupCases.ImplClassReadOnly;
import com.newt.java48.w07.day4.LookupCases.ImplNoAnno;
import com.newt.java48.w07.day4.LookupCases.ImplOverridesAttr;
import com.newt.java48.w07.day4.LookupCases.MethodOnly;
import com.newt.java48.w07.day4.LookupCases.Base;
import com.newt.java48.w07.day4.LookupCases.PlainBase;
import com.newt.java48.w07.day4.support.Attr;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionAttribute;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

/**
 * {@code @Transactional} 写在哪一层才算数 —— 只查「属性怎么被读出来」，不碰代理。
 *
 * <p>为什么先做这一步：代理能不能拦住方法、事务能不能滚，Day 1 已经验完了。
 * 剩下没讲清的是<b>注解本身去哪儿找</b>。这件事完全可以脱离容器验证 ——
 * {@link AnnotationTransactionAttributeSource#getTransactionAttribute(Method, Class)}
 * 就是拦截器内部用的那个方法，喂它一个 {@code Method} 和一个目标类，它告诉你读出了什么。
 *
 * <p>所以本类的每一行都是「问一次查找规则」，跟有没有事务、有没有数据库都没关系。
 * 两个字节级的变量：<b>传哪个 Method</b>、<b>传哪个 targetClass</b>。
 * JDK 代理传的是接口方法，CGLIB 传的是实现方法 —— 这一处差别会改变结论（D1 / D2）。
 *
 * <pre>
 *   源码 AbstractFallbackTransactionAttributeSource:165-201，四步：
 *     1. specificMethod = AopUtils.getMostSpecificMethod(method, targetClass)
 *     2. findTransactionAttribute(specificMethod)                      -> 方法上的
 *     3. findTransactionAttribute(specificMethod.getDeclaringClass())  -> 它所在类上的
 *     4. 只有 specificMethod != method 时，才回头看 method 和 method 的声明类
 *   第 0 步还有一道闸：allowPublicMethodsOnly() 为 true 时，非 public 方法直接返回 null。
 * </pre>
 *
 * <p><b>今天的第一个坑就埋在「第一步」里</b>：{@code findTransactionAttribute(method)} 并不是
 * 「只看这个方法上有没有注解」。它走的是 Spring 的 find 语义，会顺着<b>重写链和接口</b>往上找
 * （{@code AnnotationsScanner:238-252} → {@code processMethodHierarchy(..., includeInterfaces=true)}）。
 * 所以「注解写在接口方法上」「注解写在父类方法上」这两种，<b>哪怕实现类/子类什么都没写，也照样能读到</b>。
 * 我一开始按「只看当前方法」写的预期，15 行里有 5 行当场 NG —— 这就是为什么每行都要打判定。
 */
public class AttributeLookup {

    private static final List<String> TABLE = new ArrayList<>();
    private static int ng;

    public static void main(String[] args) {
        System.out.println("AttributeLookup · @Transactional 写在哪一层才算数");
        System.out.println("只有查找规则，没有容器、没有代理、没有数据库");
        System.out.println();

        System.out.println("======== 一、先看四步查找顺序（AbstractFallbackTransactionAttributeSource:165-201）========");
        System.out.println("  第 0 步  allowPublicMethodsOnly() && !public  ->  直接 null（非 public 方法一票否决）");
        System.out.println("  第 1 步  specificMethod = AopUtils.getMostSpecificMethod(method, targetClass)");
        System.out.println("  第 2 步  找 specificMethod 上的注解          ->  命中就返回");
        System.out.println("  第 3 步  找 specificMethod 的声明类上的注解  ->  命中就返回");
        System.out.println("  第 4 步  仅当 specificMethod != method：再找原方法、原方法的声明类");
        System.out.println("  两个容易看漏的地方：");
        System.out.println("    ① 第 2 步的「找」是 find 语义，会顺着重写链和接口往上找，不是只看当前方法；");
        System.out.println("    ② 第 3 步问的是「方法声明在哪个类」，不是「Bean 是哪个类」。");
        System.out.println();

        AnnotationTransactionAttributeSource src = new AnnotationTransactionAttributeSource();
        System.out.println("属性源 = " + src.getClass().getSimpleName()
                + "（无参构造 -> publicMethodsOnly=true，源码 :79-80）");
        System.out.println();

        System.out.println("======== 二、一组：方法 vs 类 ========");
        check("A", "只有方法上有注解", m(MethodOnly.class, "pay"), MethodOnly.class, "REQUIRED/ro=false", src);
        check("B", "只有类上有注解", m(ClassOnly.class, "pay"), ClassOnly.class, "REQUIRED/ro=false", src);
        check("C", "类上写只读 + 方法上写默认", m(ClassReadOnly.class, "pay"), ClassReadOnly.class, "REQUIRED/ro=false", src);

        System.out.println();
        System.out.println("======== 三、二组：接口 vs 实现（同一个靶子，只换传进来的 Method）========");
        System.out.println("  JDK 代理拦截到的 method 是接口方法；CGLIB 拦截到的是实现方法。");
        check("D1", "method=接口方法，target=实现类", m(LookupCases.Api.class, "pay"), ImplNoAnno.class, "REQUIRED/ro=false", src);
        check("D2", "method=实现方法（CGLIB 传的就是它）", m(ImplNoAnno.class, "pay"), ImplNoAnno.class, "REQUIRED/ro=false", src);
        check("E", "接口方法读写 vs 实现类类级只读，谁赢", m(LookupCases.Api.class, "pay"), ImplClassReadOnly.class, "REQUIRED/ro=false", src);
        check("F", "接口方法只读 vs 实现方法 REQUIRES_NEW", m(LookupCases.Api2.class, "pay"), ImplOverridesAttr.class, "REQUIRES_NEW/ro=false", src);

        System.out.println();
        System.out.println("======== 四、三组：父类 vs 子类 ========");
        check("G", "父类方法有注解，子类不重写", m(Base.class, "pay"), ChildInherits.class, "REQUIRED/ro=false", src);
        check("H1", "子类重写、自己不带注解（父类方法有注解）", m(ChildOverrides.class, "pay"), ChildOverrides.class, "REQUIRED/ro=false", src);
        check("H2", "子类重写并调 super（父类方法有注解）", m(ChildOverridesCallsSuper.class, "pay"), ChildOverridesCallsSuper.class, "REQUIRED/ro=false", src);
        check("I", "类级注解写在子类，方法继承自「无注解」的父类", m(PlainBase.class, "pay"), ChildClassAnnotated.class, "null", src);
        check("I2", "类级注解写在父类，方法也在父类里", m(ClassAnnotatedBase.class, "pay"), ChildInheritsClassAnnotated.class, "REQUIRED/ro=false", src);

        System.out.println();
        System.out.println("======== 五、四组：可见性（publicMethodsOnly 这道闸）========");
        check("J1", "protected 方法", m(Guarded.class, "pay"), Guarded.class, "null", src);
        check("J2", "包级私有方法", m(Guarded.class, "packagePay"), Guarded.class, "null", src);
        check("J3", "private 方法", m(Guarded.class, "privatePay"), Guarded.class, "null", src);

        AnnotationTransactionAttributeSource open = new AnnotationTransactionAttributeSource(false);
        System.out.println();
        System.out.println("  换成 new AnnotationTransactionAttributeSource(false) —— 5.3 没有 setter，只能从构造器进");
        check("K", "关掉闸门后，再查 protected", m(Guarded.class, "pay"), Guarded.class, "REQUIRED/ro=false", open);
        check("L", "关掉闸门后，再查 private（查得到 ≠ 拦得到）", m(Guarded.class, "privatePay"), Guarded.class, "REQUIRED/ro=false", open);

        printTable();
        System.out.println();
        System.out.println("结论：" + (ng == 0
                ? TABLE.size() + " 行全部与源码推断一致。"
                : "有 " + ng + " 行与推断不一致，见上面 NG。"));
        System.out.println();
        System.out.println("======== 七、这张表想说的四句话 ========");
        System.out.println("  1. 方法上的注解比类上的强：C 段类上只读、方法上默认，读出来就是方法那套。");
        System.out.println("  2. 注解写在接口方法上也算数：D1 / D2 结果一样，JDK 代理和 CGLIB 代理都能读到。");
        System.out.println("     所以「必须写在实现类上」这个说法，在 5.3 上不成立 —— 但见 ProxyLookup 的 P1/P2。");
        System.out.println("  3. 父类方法上的注解，子类重写之后照样算数：H1 / H2 都是 REQUIRED（find 会往重写链上找）。");
        System.out.println("  4. 唯一真的会丢的是「类级注解写在子类、方法却继承自父类」：I 段读出 null，I2 段才 REQUIRED。");
    }

    private static void check(String label, String note, Method method, Class<?> target,
                              String expect, AnnotationTransactionAttributeSource src) {
        TransactionAttribute attr = src.getTransactionAttribute(method, target);
        String key = Attr.key(attr);
        boolean ok = key.equals(expect);
        if (!ok) {
            ng++;
        }

        System.out.println("--- " + label + " " + note + " ---");
        System.out.println("    method      = " + where(method));
        System.out.println("    targetClass = " + target.getSimpleName());
        System.out.println("    查出来      = " + Attr.of(attr));
        System.out.println("    预期        = " + expect + "   " + (ok ? "OK" : "NG"));

        TABLE.add(Attr.fmt("%-3s %-24s %-42s %-30s %-40s %s",
                label, key, where(method), target.getSimpleName(), Attr.pad(note, 40), ok ? "OK" : "NG"));
    }

    private static void printTable() {
        System.out.println();
        System.out.println("======== 六、汇总 ========");
        System.out.println(Attr.fmt("%-3s %-24s %-42s %-30s %-40s %s",
                "#", "结果", "传进去的 method", "targetClass", "注解摆在哪", "判定"));
        System.out.println("-".repeat(148));
        for (String row : TABLE) {
            System.out.println(row);
        }
        System.out.println("-".repeat(148));
        System.out.println("「结果」只取两件事：传播行为 / 是否只读。null = 这一步什么都没读出来，等于没有事务。");
    }

    private static Method m(Class<?> c, String name) {
        try {
            return c.getDeclaredMethod(name);
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException(c.getSimpleName() + "." + name + " 不存在", e);
        }
    }

    private static String where(Method method) {
        return method.getDeclaringClass().getSimpleName() + "#" + method.getName()
                + "(" + Modifier.toString(method.getModifiers()) + ")";
    }
}
