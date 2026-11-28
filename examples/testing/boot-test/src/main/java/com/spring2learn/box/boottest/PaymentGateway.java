package com.spring2learn.box.boottest;

import java.math.BigDecimal;

/** Talks to the bank. In tests we never want the real one. */
public interface PaymentGateway {
    boolean charge(String athlete, BigDecimal amount);
}
