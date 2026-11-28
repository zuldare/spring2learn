package com.spring2learn.box.javaconfig;

import java.math.BigDecimal;

public class MembershipService {
    private final PriceList prices;

    public MembershipService(PriceList prices) {
        this.prices = prices;
    }

    public BigDecimal monthlyFee() {
        return prices.priceOf("monthly");
    }

    public PriceList prices() {
        return prices;
    }
}
