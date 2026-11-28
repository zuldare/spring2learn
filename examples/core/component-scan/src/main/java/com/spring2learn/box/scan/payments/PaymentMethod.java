package com.spring2learn.box.scan.payments;

import java.math.BigDecimal;

public interface PaymentMethod {
    String charge(String athlete, BigDecimal amount);
}
