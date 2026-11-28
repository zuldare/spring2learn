package com.spring2learn.box.javaconfig;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// @step:lite
@Configuration(proxyBeanMethods = false) // "lite" mode: no CGLIB subclass
public class LitePricingConfig {

    @Bean
    public PriceList priceList() {
        return new PriceList();
    }

    @Bean
    public MembershipService membershipService() {
        return new MembershipService(priceList()); // now really a new PriceList
    }

    @Bean // the safe way in lite mode: ask for the bean as a parameter
    public DropInService dropInService(PriceList priceList) {
        return new DropInService(priceList);
    }
}
// @end
