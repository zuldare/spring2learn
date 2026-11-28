package com.spring2learn.box.boottest;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class MembershipService {
    private final PaymentGateway payments;
    private final Clock clock;
    private final Map<String, Membership> memberships = new ConcurrentHashMap<>();

    public MembershipService(PaymentGateway payments) {
        this.payments = payments;
        this.clock = Clock.systemUTC();
    }

    public Optional<Membership> find(String athlete) {
        return Optional.ofNullable(memberships.get(athlete));
    }

    public Membership renew(String athlete) {
        if (!payments.charge(athlete, new BigDecimal("79.00"))) {
            throw new PaymentDeclinedException(athlete);
        }
        Membership renewed = new Membership(athlete, "monthly", LocalDate.now(clock).plusMonths(1));
        memberships.put(athlete, renewed);
        return renewed;
    }
}
