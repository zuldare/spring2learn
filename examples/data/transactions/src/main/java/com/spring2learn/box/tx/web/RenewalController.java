package com.spring2learn.box.tx.web;

import com.spring2learn.box.tx.InsufficientFundsException;
import com.spring2learn.box.tx.RenewalService;
import java.math.BigDecimal;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RenewalController {
    private final RenewalService renewals;

    public RenewalController(RenewalService renewals) {
        this.renewals = renewals;
    }

    @PostMapping("/api/renewals")
    public Map<String, String> renew(@RequestParam String athlete, @RequestParam(defaultValue = "1") int months) {
        renewals.renew(athlete, months, new BigDecimal("79.00").multiply(BigDecimal.valueOf(months)));
        return Map.of("statement", renewals.statement(athlete));
    }

    @GetMapping("/api/statement")
    public Map<String, String> statement(@RequestParam String athlete) {
        return Map.of("statement", renewals.statement(athlete));
    }

    @ExceptionHandler(InsufficientFundsException.class)
    ResponseEntity<Map<String, String>> broke(InsufficientFundsException e) {
        return ResponseEntity.status(HttpStatus.PAYMENT_REQUIRED).body(Map.of("error", e.getMessage()));
    }
}
