package com.spring2learn.box.aop.before;

import java.util.ArrayList;
import java.util.List;

// @step:tangled
/** Before: the audit line is copied into every method, mixed with the business logic. */
public class LoggingBookingService {
    public final List<String> audit = new ArrayList<>();

    public String book(String athlete, String wod) {
        audit.add("book(" + athlete + ", " + wod + ")");      // cross-cutting
        return athlete + " → " + wod;                          // the real work
    }

    public String cancel(String athlete, String wod) {
        audit.add("cancel(" + athlete + ", " + wod + ")");    // …again
        return athlete + " ✗ " + wod;
    }
    // … and again in MembershipService, PaymentService, …
}
// @end
