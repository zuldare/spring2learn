package com.spring2learn.box.scan.payments;

import java.math.BigDecimal;
import org.springframework.stereotype.Component;

@Component
public class CashPayment implements PaymentMethod {
    @Override
    public String charge(String athlete, BigDecimal amount) {
        return "cash:" + athlete + ":" + amount;
    }
}
