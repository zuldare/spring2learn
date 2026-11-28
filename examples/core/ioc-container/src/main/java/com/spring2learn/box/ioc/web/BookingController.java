package com.spring2learn.box.ioc.web;

import com.spring2learn.box.ioc.Booking;
import com.spring2learn.box.ioc.BookingService;
import com.spring2learn.box.ioc.ClassFullException;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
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
    public Booking book(@RequestParam String athlete, @RequestParam String wod) {
        return bookings.book(athlete, wod);
    }

    @ExceptionHandler(ClassFullException.class)
    ResponseEntity<Map<String, String>> full(ClassFullException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", e.getMessage()));
    }
}
