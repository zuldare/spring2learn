package com.spring2learn.box.bootintro;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;

@Configuration
public class StartupHooks {

    // @step:runners
    @Bean
    @Order(1)
    CommandLineRunner seedClasses(StartupLog log) {             // raw String... args
        return args -> log.add("seed: " + args.length + " args");
    }

    @Bean
    @Order(2)
    ApplicationRunner openBox(StartupLog log) {                 // parsed arguments
        return args -> log.add("open: box=" + args.getOptionValues("box"));
    }
    // @end

    // @step:events
    @EventListener(ApplicationReadyEvent.class)                 // after the runners: ready for traffic
    void ready(ApplicationReadyEvent event) {
        event.getApplicationContext().getBean(StartupLog.class).add("ready");
    }
    // @end
}
