package com.spring2learn.box.scan;

import com.spring2learn.box.scan.members.MembershipRepository;
import com.spring2learn.box.scan.payments.LoyaltyProgram;
import com.spring2learn.box.scan.payments.PaymentMethod;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
public class CheckoutService {
    private final MembershipRepository members;
    private final PaymentMethod defaultMethod;
    private final PaymentMethod cash;
    private final List<PaymentMethod> all;
    private final Map<String, PaymentMethod> byName;
    private final Optional<LoyaltyProgram> loyalty;

    // @step:inject
    // One constructor: no @Autowired needed. Each parameter is resolved by type…
    public CheckoutService(MembershipRepository members,
                           PaymentMethod defaultMethod,                     // two+ candidates → @Primary wins
                           @Qualifier("cashPayment") PaymentMethod cash,    // …or narrowed by name
                           List<PaymentMethod> all,                         // every PaymentMethod bean
                           Map<String, PaymentMethod> byName,               // bean name → bean
                           Optional<LoyaltyProgram> loyalty) {              // may be missing
        this.members = members;
        this.defaultMethod = defaultMethod;
        this.cash = cash;
        this.all = all;
        this.byName = byName;
        this.loyalty = loyalty;
    }
    // @end

    // @step:collections
    public String pay(String athlete, String method, BigDecimal amount) {
        if (!members.isActive(athlete)) {
            throw new IllegalArgumentException("not a member: " + athlete);
        }
        PaymentMethod chosen = method == null ? defaultMethod : byName.get(method);
        if (chosen == null) {
            throw new IllegalArgumentException("unknown method: " + method + ", try " + byName.keySet());
        }
        return chosen.charge(athlete, amount);
    }

    public int loyaltyPoints(String athlete) {
        return loyalty.map(program -> program.pointsFor(athlete)).orElse(0); // no bean: no points
    }
    // @end

    public PaymentMethod cashDesk() {
        return cash;
    }

    public List<PaymentMethod> methods() {
        return all;
    }
}
