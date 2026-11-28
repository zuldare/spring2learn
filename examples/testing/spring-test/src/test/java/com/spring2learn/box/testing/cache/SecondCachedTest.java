package com.spring2learn.box.testing.cache;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

@SpringJUnitConfig(CacheDemoConfig.class)
class SecondCachedTest {
    @Test
    void andReusedByAnotherTestClassWithTheSameConfiguration() {
        assertThat(ContextCounter.CREATED).hasValue(1);
    }
}
