package com.spring2learn.box.aop;

import static org.assertj.core.api.Assertions.assertThat;

import com.spring2learn.box.aop.service.BookingService;
import com.spring2learn.box.aop.service.MembershipService;
import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;
import org.springframework.aop.aspectj.AspectJExpressionPointcut;

class PointcutExpressionTest {

    private static boolean matches(String expression, Class<?> type, String method) throws Exception {
        AspectJExpressionPointcut pointcut = new AspectJExpressionPointcut();
        pointcut.setExpression(expression);
        Method m = type.getMethod(method, String.class, String.class);
        return pointcut.matches(m, type);
    }

    private static boolean matchesRenew(String expression) throws Exception {
        AspectJExpressionPointcut pointcut = new AspectJExpressionPointcut();
        pointcut.setExpression(expression);
        return pointcut.matches(MembershipService.class.getMethod("renew", String.class), MembershipService.class);
    }

    // @step:expressions
    @Test
    void readingPointcutExpressions() throws Exception {
        assertThat(matches("execution(* com.spring2learn.box.aop.service.*.*(..))", BookingService.class, "book")).isTrue();
        assertThat(matches("execution(String book*(String, String))", BookingService.class, "book")).isTrue();
        assertThat(matches("execution(* cancel(..))", BookingService.class, "book")).isFalse();
        assertThat(matches("execution(* *(String))", BookingService.class, "book")).isFalse();    // one String only
        assertThat(matches("within(com.spring2learn.box.aop..*)", BookingService.class, "book")).isTrue(); // ".." = subpackages
        assertThat(matchesRenew("@annotation(com.spring2learn.box.aop.Tracked)")).isTrue();
        assertThat(matches("@annotation(com.spring2learn.box.aop.Tracked)", BookingService.class, "book")).isFalse();
    }
    // @end
}
