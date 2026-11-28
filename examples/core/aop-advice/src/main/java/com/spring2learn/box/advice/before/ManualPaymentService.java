package com.spring2learn.box.advice.before;

import java.math.BigDecimal;
import java.util.List;

// @step:manual
/** Before: every "moment" around the call is hand-written, in every method that needs it. */
public class ManualPaymentService {
    public String charge(String athlete, BigDecimal amount, List<String> log) {
        if (amount.signum() <= 0) throw new IllegalArgumentException("amount must be positive"); // before
        try {
            String receipt = "receipt:" + athlete + ":" + amount;
            log.add("sent " + receipt);                                    // after returning
            return receipt;
        } catch (RuntimeException e) {
            log.add("alert " + e.getMessage());                            // after throwing
            throw e;
        } finally {
            log.add("done");                                               // after (finally)
        }
    }
}
// @end
