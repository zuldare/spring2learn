package com.spring2learn.box.scopes;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

class ScopesTest {

    @Test
    void aSingletonIsOnePerContainer() {
        try (var ctx = new AnnotationConfigApplicationContext(Leaderboard.class)) {
            assertThat(ctx.getBean(Leaderboard.class)).isSameAs(ctx.getBean(Leaderboard.class));
        }
    }

    // @step:prototype-test
    @Test
    void aPrototypeIsNewEveryTimeAndNeverDestroyed() {
        int destroyedBefore = WodTimer.DESTROYED.get();
        try (var ctx = new AnnotationConfigApplicationContext(WodTimer.class)) {
            WodTimer a = ctx.getBean(WodTimer.class);
            WodTimer b = ctx.getBean(WodTimer.class);
            assertThat(a).isNotSameAs(b);
        }                                                      // close(): destroys the singletons only
        assertThat(WodTimer.DESTROYED.get()).isEqualTo(destroyedBefore); // no @PreDestroy for prototypes
    }
    // @end
}
