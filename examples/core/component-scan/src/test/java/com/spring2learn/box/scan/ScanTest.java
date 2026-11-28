package com.spring2learn.box.scan;

import static org.assertj.core.api.Assertions.assertThat;

import com.spring2learn.box.scan.payments.CardPayment;
import com.spring2learn.box.scan.payments.CashPayment;
import com.spring2learn.box.scan.payments.PaymentMethod;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

class ScanTest {

    @Test
    void theScanRegistersAnnotatedClassesExceptTheFilteredOnes() {
        try (var ctx = new AnnotationConfigApplicationContext(BoxScanConfig.class)) {
            assertThat(ctx.getBeanNamesForType(PaymentMethod.class))
                .containsExactlyInAnyOrder("cardPayment", "cashPayment", "bizum"); // no legacyPayment
            assertThat(ctx.containsBean("membershipRepository")).isTrue();
            assertThat(ctx.containsBean("checkoutService")).isFalse(); // its package is not scanned
        }
    }

    // @step:resolution
    @Test
    void primaryQualifierListAndMapResolveTheCandidates() {
        try (var ctx = new AnnotationConfigApplicationContext(BoxScanConfig.class, CheckoutService.class)) {
            CheckoutService checkout = ctx.getBean(CheckoutService.class);

            assertThat(checkout.pay("Ana", null, BigDecimal.TEN)).startsWith("card:");   // @Primary
            assertThat(checkout.cashDesk()).isInstanceOf(CashPayment.class);            // @Qualifier
            assertThat(checkout.methods()).hasSize(3);                                  // List<PaymentMethod>
            assertThat(checkout.pay("Ana", "bizum", BigDecimal.TEN)).startsWith("bizum:"); // Map by name
            assertThat(checkout.loyaltyPoints("Ana")).isZero();                          // Optional.empty()
            assertThat(ctx.getBean(PaymentMethod.class)).isInstanceOf(CardPayment.class);
        }
    }
    // @end
}
