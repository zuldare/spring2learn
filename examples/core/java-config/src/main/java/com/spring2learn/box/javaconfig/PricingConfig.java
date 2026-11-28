package com.spring2learn.box.javaconfig;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// @step:pricing-config
@Configuration
public class PricingConfig {

    @Bean
    public PriceList priceList() {
        return new PriceList();
    }

    @Bean
    public MembershipService membershipService() {
        return new MembershipService(priceList()); // a plain method call…
    }

    @Bean
    public DropInService dropInService() {
        return new DropInService(priceList());     // …called twice: one PriceList or two?
    }
}
// @end
