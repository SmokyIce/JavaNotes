package com.newt.java48.w07.day4.support;

import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.interceptor.RollbackRuleAttribute;
import org.springframework.transaction.interceptor.RuleBasedTransactionAttribute;
import org.springframework.transaction.interceptor.TransactionAttribute;

import java.util.List;
import java.util.Locale;

/**
 * 把 {@link TransactionAttribute} 压成一行能读的文字。
 *
 * <p>为什么需要它：{@code TransactionAttribute} 的 {@code toString()} 会拼一长串，
 * 而且「没写」和「写了默认值」在 {@code toString()} 里长得一样（例如隔离级别默认值那段是空的）。
 * 这里只挑四件影响行为的事打印：<b>传播、只读、隔离、超时、回滚规则</b>。
 *
 * <p>另外提供一个 {@link #key(TransactionAttribute)}，只取「传播 + 只读」两个值 ——
 * 表格里用它比对预期，比拿整串比更稳（超时/隔离默认值写不写不影响结论）。
 */
public final class Attr {

    private static final String[] PROP = {
            "REQUIRED", "SUPPORTS", "MANDATORY", "REQUIRES_NEW", "NOT_SUPPORTED", "NEVER", "NESTED"
    };

    private static final String[] ISO = {
            "DEFAULT", "READ_UNCOMMITTED", "READ_COMMITTED", "REPEATABLE_READ", "SERIALIZABLE"
    };

    private Attr() {
    }

    /** 只取两个判据：传播行为 + 是否只读。表格用它做「对不对」的比较。 */
    public static String key(TransactionAttribute a) {
        if (a == null) {
            return "null";
        }
        return PROP[a.getPropagationBehavior()] + "/ro=" + a.isReadOnly();
    }

    /** 完整一行：传播 / 只读 / 隔离 / 超时 / 回滚规则。 */
    public static String of(TransactionAttribute a) {
        if (a == null) {
            return "null   <- 压根没读出事务属性";
        }
        StringBuilder sb = new StringBuilder();
        sb.append(PROP[a.getPropagationBehavior()]);
        sb.append("  ro=").append(a.isReadOnly());

        if (a.getIsolationLevel() != TransactionDefinition.ISOLATION_DEFAULT) {
            sb.append("  iso=").append(ISO[a.getIsolationLevel()]);
        }
        if (a.getTimeout() != TransactionDefinition.TIMEOUT_DEFAULT) {
            sb.append("  timeout=").append(a.getTimeout());
        }
        sb.append("  rollback=").append(rollbackOf(a));
        return sb.toString();
    }

    /** 回滚规则：空列表表示「用默认」，即只认 RuntimeException / Error。 */
    private static String rollbackOf(TransactionAttribute a) {
        if (!(a instanceof RuleBasedTransactionAttribute)) {
            return "非规则型";
        }
        List<RollbackRuleAttribute> rules = ((RuleBasedTransactionAttribute) a).getRollbackRules();
        if (rules.isEmpty()) {
            return "默认(RuntimeException|Error)";
        }
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < rules.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(rules.get(i).getExceptionName());
        }
        return sb.append(']').toString();
    }

    /** 按显示宽度补空格：一个汉字占两格，{@code %-20s} 那种补法必歪。 */
    public static String pad(String s, int width) {
        int w = 0;
        for (int i = 0; i < s.length(); i++) {
            w += isWide(s.charAt(i)) ? 2 : 1;
        }
        StringBuilder sb = new StringBuilder(s);
        for (; w < width; w++) {
            sb.append(' ');
        }
        return sb.toString();
    }

    private static boolean isWide(char c) {
        return (c >= 0x2E80 && c <= 0x9FFF) || (c >= 0xFF00 && c <= 0xFF60);
    }

    public static String fmt(String pattern, Object... args) {
        return String.format(Locale.ROOT, pattern, args);
    }
}
