package com.spring2learn.box.testing.before;

import static org.assertj.core.api.Assertions.assertThat;

import com.spring2learn.box.testing.LeaderboardConfig;
import com.spring2learn.box.testing.LeaderboardService;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

class ManualContextTest {

    // @step:manual
    @Test
    void eachTestBuildsAndTearsDownItsOwnContext() {
        try (var ctx = new AnnotationConfigApplicationContext()) {   // built by hand…
            ctx.getEnvironment().setActiveProfiles("test");
            ctx.register(LeaderboardConfig.class);
            ctx.refresh();                                          // …started (slow)…
            LeaderboardService service = ctx.getBean(LeaderboardService.class); // …looked up by hand

            assertThat(service.podium("Fran")).isEmpty();
        }                                                           // …and thrown away
    }
    // @end
}
