package com.spring2learn.box.advice;

import java.math.BigDecimal;
import org.springframework.stereotype.Service;

@Service
public class PaymentService {
    private final Trace trace;

    public PaymentService(Trace trace) {
        this.trace = trace;
    }

    public String charge(String athlete, BigDecimal amount) {
        trace.add("target");
        if (athlete.equals("Zoe")) {
            throw new CardDeclinedException(athlete);
        }
        return "receipt:" + athlete + ":" + amount;
    }
}
