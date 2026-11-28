package com.spring2learn.box.boottest;

import java.math.BigDecimal;
import org.springframework.stereotype.Component;

@Component
public class BankPaymentGateway implements PaymentGateway {
    @Override
    public boolean charge(String athlete, BigDecimal amount) {
        throw new IllegalStateException("the bank is not reachable from here"); // pretend network call
    }
}
