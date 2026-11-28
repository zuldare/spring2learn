package com.spring2learn.box.javaconfig;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// @step:naming
@Configuration
public class ClockConfig {

    @Bean(name = {"boxClock", "clock"}) // a name and an alias, instead of the method name
    public Clock systemClock() {
        return Clock.systemUTC();
    }
}
// @end
