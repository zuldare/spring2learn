package com.spring2learn.box.javaconfig.web;

import com.spring2learn.box.javaconfig.DropInService;
import com.spring2learn.box.javaconfig.MembershipService;
import java.math.BigDecimal;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PriceController {
    private final MembershipService memberships;
    private final DropInService dropIns;

    public PriceController(MembershipService memberships, DropInService dropIns) {
        this.memberships = memberships;
        this.dropIns = dropIns;
    }

    @GetMapping("/api/prices")
    public Map<String, BigDecimal> prices() {
        return Map.of("monthly", memberships.monthlyFee(), "drop-in", dropIns.sessionFee());
    }
}
