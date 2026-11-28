package com.spring2learn.box.advice;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

class AdviceOrderTest {
    AnnotationConfigApplicationContext ctx;
    PaymentService payments;
    Trace trace;

    @BeforeEach
    void start() {
        ctx = new AnnotationConfigApplicationContext(AdviceConfig.class);
        payments = ctx.getBean(PaymentService.class);
        trace = ctx.getBean(Trace.class);
    }

    @AfterEach
    void stop() {
        ctx.close();
    }

    // @step:success
    @Test
    void aSuccessfulPayment() {
        payments.charge("Ana", new BigDecimal("79"));

        assertThat(trace.lines()).containsExactly(
            "outer in",                    // @Order(1) aspect wraps everything
            "around in", "before",         // inside one aspect: @Around, then @Before
            "target",
            "afterReturning receipt:Ana:79",
            "after",                       // "finally": after @AfterReturning / @AfterThrowing
            "around out true",
            "outer out");
    }
    // @end

    // @step:failure
    @Test
    void aDeclinedCard() {
        assertThatThrownBy(() -> payments.charge("Zoe", new BigDecimal("79")))
            .isInstanceOf(CardDeclinedException.class);    // @AfterThrowing does not swallow it

        assertThat(trace.lines()).containsExactly(
            "outer in", "around in", "before", "target",
            "afterThrowing card declined for Zoe",          // no afterReturning
            "after", "around out true", "outer out");
    }

    @Test
    void aBeforeAdviceThatThrowsStopsTheCall() {
        assertThatThrownBy(() -> payments.charge("Ana", new BigDecimal("-5")))
            .isInstanceOf(IllegalArgumentException.class);

        assertThat(trace.lines()).doesNotContain("target")
            .containsExactly("outer in", "around in", "before", "around out true", "outer out");
    }
    // @end
}
