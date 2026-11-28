package com.spring2learn.box.testing.cache;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CacheDemoConfig {
    @Bean
    ContextCounter contextCounter() {
        return new ContextCounter();
    }
}
