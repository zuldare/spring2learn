package com.spring2learn.box.scan.payments;

import java.math.BigDecimal;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

// @step:card
@Component   // found by the scan; bean name "cardPayment" (class name, first letter lower case)
@Primary     // the default when someone asks for one PaymentMethod
public class CardPayment implements PaymentMethod {
    @Override
    public String charge(String athlete, BigDecimal amount) {
        return "card:" + athlete + ":" + amount;
    }
}
// @end
