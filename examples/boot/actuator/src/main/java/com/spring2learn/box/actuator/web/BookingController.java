package com.spring2learn.box.actuator.web;

import com.spring2learn.box.actuator.BookingService;
import java.util.Map;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookingController {
    private final BookingService bookings;

    public BookingController(BookingService bookings) {
        this.bookings = bookings;
    }

    @PostMapping("/api/bookings")
    public Map<String, String> book(@RequestParam String athlete, @RequestParam String wod) {
        return Map.of("booking", bookings.book(athlete, wod));
    }
}
