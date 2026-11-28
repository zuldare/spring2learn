package com.spring2learn.box.testing.cache;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

// @step:cache
@SpringJUnitConfig(CacheDemoConfig.class)
class FirstCachedTest {
    @Test
    void theContextIsCreatedOnce() {
        assertThat(ContextCounter.CREATED).hasValue(1);
    }
}

// SecondCachedTest has the same configuration (same classes, profiles, properties…),
// so the TestContext framework hands it the SAME cached context: the counter is still 1.
// @end
