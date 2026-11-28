package com.spring2learn.box.aop.web;

import com.spring2learn.box.aop.aspect.AuditLog;
import com.spring2learn.box.aop.service.BookingService;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookingController {
    private final BookingService bookings;
    private final AuditLog audit;

    public BookingController(BookingService bookings, AuditLog audit) {
        this.bookings = bookings;
        this.audit = audit;
    }

    @PostMapping("/api/bookings")
    public Map<String, String> book(@RequestParam String athlete, @RequestParam String wod) {
        return Map.of("booking", bookings.book(athlete, wod));
    }

    @GetMapping("/api/audit")
    public List<String> audit() {
        return audit.lines();
    }
}
