package com.spring2learn.box.scan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.spring2learn.box.scan.payments.BizumPayment;
import com.spring2learn.box.scan.payments.CashPayment;
import com.spring2learn.box.scan.payments.PaymentMethod;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.NoUniqueBeanDefinitionException;
import org.springframework.beans.factory.UnsatisfiedDependencyException;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.stereotype.Component;

class AmbiguityTest {

    // @step:ambiguous
    @Component
    static class Receipts {
        Receipts(PaymentMethod method) { }        // which one? cash or bizum?
    }

    @Test
    void twoCandidatesAndNoPrimaryFailAtStartup() {
        assertThatThrownBy(() -> new AnnotationConfigApplicationContext(
                CashPayment.class, BizumPayment.class, Receipts.class))
            .isInstanceOf(UnsatisfiedDependencyException.class)
            .hasRootCauseInstanceOf(NoUniqueBeanDefinitionException.class);
    }
    // @end

    @Component
    static class ByParameterName {
        final PaymentMethod method;

        ByParameterName(PaymentMethod cashPayment) {   // the parameter name matches a bean name
            this.method = cashPayment;
        }
    }

    @Test
    void theParameterNameIsTheLastTieBreaker() {
        try (var ctx = new AnnotationConfigApplicationContext(CashPayment.class, BizumPayment.class, ByParameterName.class)) {
            assertThat(ctx.getBean(ByParameterName.class).method).isInstanceOf(CashPayment.class);
        }
    }
}
