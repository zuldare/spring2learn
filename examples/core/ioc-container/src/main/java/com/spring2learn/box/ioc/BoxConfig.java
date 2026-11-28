package com.spring2learn.box.ioc;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// @step:config
@Configuration
public class BoxConfig {

    @Bean
    public SpotRepository spotRepository() {
        return new InMemorySpotRepository(12);
    }

    @Bean
    public Notifier notifier() {
        return new EmailNotifier();
    }

    @Bean // Spring passes in the two beans above: that is dependency injection
    public BookingService bookingService(SpotRepository spots, Notifier notifier) {
        return new BookingService(spots, notifier);
    }
}
// @end
