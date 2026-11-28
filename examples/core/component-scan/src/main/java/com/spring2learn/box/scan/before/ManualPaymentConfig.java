package com.spring2learn.box.scan.before;

import com.spring2learn.box.scan.payments.BizumPayment;
import com.spring2learn.box.scan.payments.CardPayment;
import com.spring2learn.box.scan.payments.CashPayment;
import com.spring2learn.box.scan.payments.PaymentMethod;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// @step:manual
/** Before: one @Bean method per class. Every new payment method means editing this file. */
@Configuration
public class ManualPaymentConfig {
    @Bean
    PaymentMethod cardPayment() {
        return new CardPayment();
    }

    @Bean
    PaymentMethod cashPayment() {
        return new CashPayment();
    }

    @Bean
    PaymentMethod bizum() {
        return new BizumPayment();
    }
    // … and one more for each new class
}
// @end
