package com.spring2learn.box.testing;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

// @step:dirties
@SpringJUnitConfig
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class DirtiesContextTest {
    static final AtomicInteger CONTEXTS = new AtomicInteger();

    @Configuration                       // nested static @Configuration: detected automatically
    static class Config {
        @Bean
        StringBuilder board() {
            CONTEXTS.incrementAndGet();
            return new StringBuilder();
        }
    }

    @Autowired StringBuilder board;

    @Test @Order(1)
    @DirtiesContext                      // "I broke the shared state": close this context afterwards
    void scribblesOnTheSharedBoard() {
        board.append("Fran 3:51");
        assertThat(CONTEXTS).hasValue(1);
    }

    @Test @Order(2)
    void getsAFreshContext() {
        assertThat(board.toString()).isEmpty(); // a brand-new bean
        assertThat(CONTEXTS).hasValue(2);
    }
}
// @end
