package com.spring2learn.box.lifecycle;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

class ProxyFromPostProcessorTest {

    @Test
    void theContextHandsOutTheProxyNotTheOriginal() {
        try (var ctx = new AnnotationConfigApplicationContext(LifecycleConfig.class)) {
            CheckInDesk desk = ctx.getBean(CheckInDesk.class);

            assertThat(AopUtils.isCglibProxy(desk)).isTrue();
            assertThat(desk.checkIn("Ana")).isEqualTo("Ana is in");
            assertThat(AuditingPostProcessor.AUDIT).contains("checkIn");
            assertThat(AopUtils.isAopProxy(ctx.getBean(DoorController.class))).isFalse(); // not @Audited
        }
    }
}
