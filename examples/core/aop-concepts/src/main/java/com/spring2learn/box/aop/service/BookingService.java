package com.spring2learn.box.aop.service;

import org.springframework.stereotype.Service;

// @step:target
@Service
public class BookingService {           // the target: only business logic, no audit code

    public String book(String athlete, String wod) {
        return athlete + " → " + wod;
    }

    public String cancel(String athlete, String wod) {
        return athlete + " ✗ " + wod;
    }

    public String bookBoth(String athlete, String first, String second) {
        return this.book(athlete, first) + " | " + this.book(athlete, second); // self-invocation
    }
}
// @end
