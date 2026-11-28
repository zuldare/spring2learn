package com.spring2learn.box.scan.payments;

import java.math.BigDecimal;
import org.springframework.stereotype.Component;

@Component("bizum") // explicit bean name
public class BizumPayment implements PaymentMethod {
    @Override
    public String charge(String athlete, BigDecimal amount) {
        return "bizum:" + athlete + ":" + amount;
    }
}
