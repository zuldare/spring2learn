package com.spring2learn.box.advice.web;

import com.spring2learn.box.advice.CardDeclinedException;
import com.spring2learn.box.advice.PaymentService;
import java.math.BigDecimal;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PaymentController {
    private final PaymentService payments;

    public PaymentController(PaymentService payments) {
        this.payments = payments;
    }

    @PostMapping("/api/payments")
    public Map<String, String> pay(@RequestParam String athlete, @RequestParam BigDecimal amount) {
        return Map.of("receipt", payments.charge(athlete, amount));
    }

    @ExceptionHandler(CardDeclinedException.class)
    ResponseEntity<Map<String, String>> declined(CardDeclinedException e) {
        return ResponseEntity.status(HttpStatus.PAYMENT_REQUIRED).body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<Map<String, String>> bad(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }
}
