package com.spring2learn.box.boottest;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.PAYMENT_REQUIRED)
public class PaymentDeclinedException extends RuntimeException {
    public PaymentDeclinedException(String athlete) {
        super("payment declined for " + athlete);
    }
}
