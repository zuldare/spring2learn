package com.spring2learn.box.scan.payments;

import java.math.BigDecimal;
import org.springframework.stereotype.Component;

/** Annotated, but excluded by the scan filter: it never becomes a bean. */
@Component
public class LegacyPayment implements PaymentMethod {
    @Override
    public String charge(String athlete, BigDecimal amount) {
        throw new UnsupportedOperationException("the old terminal is gone");
    }
}
