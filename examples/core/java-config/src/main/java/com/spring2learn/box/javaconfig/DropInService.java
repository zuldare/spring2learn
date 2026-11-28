package com.spring2learn.box.javaconfig;

import java.math.BigDecimal;

public class DropInService {
    private final PriceList prices;

    public DropInService(PriceList prices) {
        this.prices = prices;
    }

    public BigDecimal sessionFee() {
        return prices.priceOf("drop-in");
    }

    public PriceList prices() {
        return prices;
    }
}
