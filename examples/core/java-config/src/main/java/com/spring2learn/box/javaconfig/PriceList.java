package com.spring2learn.box.javaconfig;

import java.math.BigDecimal;
import java.util.Map;

/** The box's price list. Expensive to build in real life (it would be loaded from a file or a database). */
public class PriceList {
    private final Map<String, BigDecimal> prices = Map.of(
        "monthly", new BigDecimal("79.00"),
        "drop-in", new BigDecimal("15.00"));

    public BigDecimal priceOf(String plan) {
        BigDecimal price = prices.get(plan);
        if (price == null) {
            throw new IllegalArgumentException("unknown plan: " + plan);
        }
        return price;
    }
}
