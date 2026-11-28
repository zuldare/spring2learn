package com.spring2learn.box.javaconfig;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

// @step:import
@Configuration
@Import({PricingConfig.class, ClockConfig.class}) // compose: one entry point, several focused classes
public class BoxConfig {
}
// @end
