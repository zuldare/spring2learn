package com.spring2learn.box.scopes;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

class LazyTest {

    // @step:lazy-test
    @Test
    void aLazySingletonWaitsForTheFirstRequest() {
        LazyReport.CREATED.set(false);
        try (var ctx = new AnnotationConfigApplicationContext(LazyReport.class)) {
            assertThat(LazyReport.CREATED).isFalse(); // the context is up, the report isn't
            ctx.getBean(LazyReport.class);
            assertThat(LazyReport.CREATED).isTrue();  // created on first use
        }
    }
    // @end
}
