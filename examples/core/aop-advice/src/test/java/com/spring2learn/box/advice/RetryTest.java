package com.spring2learn.box.advice;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

class RetryTest {

    @Test
    void aroundCanCallProceedSeveralTimes() {
        try (var ctx = new AnnotationConfigApplicationContext(AdviceConfig.class)) {
            GatewayClient gateway = ctx.getBean(GatewayClient.class);

            assertThat(gateway.send("79.00")).isEqualTo("ok:79.00"); // the caller never sees the timeouts
            assertThat(gateway.calls()).isEqualTo(3);
        }
    }
}
