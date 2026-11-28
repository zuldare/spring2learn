package com.spring2learn.box.aop;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.spring2learn.box.aop.aspect.AuditLog;
import com.spring2learn.box.aop.service.BookingService;
import com.spring2learn.box.aop.service.MembershipService;
import com.spring2learn.box.aop.service.Renewals;
import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.NoSuchBeanDefinitionException;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

class AspectTest {

    // @step:request
    @Test
    void theProxyRunsTheAdviceBeforeTheTarget() {
        try (var ctx = new AnnotationConfigApplicationContext(AopConfig.class)) {
            BookingService bookings = ctx.getBean(BookingService.class);
            AuditLog log = ctx.getBean(AuditLog.class);

            assertThat(bookings.book("Ana", "Fran")).isEqualTo("Ana → Fran");
            assertThat(log.lines()).containsExactly("BookingService.book[Ana, Fran]");
            assertThat(AopUtils.isCglibProxy(bookings)).isTrue(); // no interface: CGLIB subclass
        }
    }
    // @end

    // @step:self-invocation
    @Test
    void callsThroughThisSkipTheProxy() {
        try (var ctx = new AnnotationConfigApplicationContext(AopConfig.class)) {
            ctx.getBean(BookingService.class).bookBoth("Ana", "Fran", "Murph");

            assertThat(ctx.getBean(AuditLog.class).lines())
                .containsExactly("BookingService.bookBoth[Ana, Fran, Murph]"); // the two inner book() calls: not audited
        }
    }
    // @end

    // @step:jdk-proxy
    @Test
    void withAnInterfacePlainSpringBuildsAJdkProxy() {
        try (var ctx = new AnnotationConfigApplicationContext(AopConfig.class)) {
            Renewals renewals = ctx.getBean(Renewals.class);

            assertThat(AopUtils.isJdkDynamicProxy(renewals)).isTrue();   // implements Renewals, not a subclass
            assertThatThrownBy(() -> ctx.getBean(MembershipService.class))
                .isInstanceOf(NoSuchBeanDefinitionException.class);     // the proxy is not a MembershipService
            renewals.renew("Leo");
            assertThat(ctx.getBean(AuditLog.class).lines())
                .containsExactly("Renewals.renew[Leo]", "tracked:renew"); // the JDK proxy reports the interface method
        }
    }
    // @end
}
