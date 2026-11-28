package com.spring2learn.box.testing;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.annotation.Transactional;

// @step:junit-config
@SpringJUnitConfig(LeaderboardConfig.class)  // = @ExtendWith(SpringExtension.class) + @ContextConfiguration
@ActiveProfiles("test")                      // activates the fixed clock
@TestPropertySource(properties = "leaderboard.size=2") // highest-priority properties for this test
class LeaderboardIntegrationTest {
    @Autowired
    LeaderboardService leaderboard;          // beans injected into the test instance
    // @end

    // @step:sql
    @Test
    @Sql("/fran-results.sql")                // runs before the test method…
    @Transactional                           // …inside the test transaction, rolled back afterwards
    void thePodiumHasTheConfiguredSize() {
        assertThat(leaderboard.podium("Fran")).containsExactly("Ana", "Leo"); // size 2 from the property
    }

    @Test
    @Transactional
    void eachTestStartsClean() {
        assertThat(leaderboard.podium("Fran")).isEmpty();  // the previous inserts were rolled back
    }
    // @end

    @Test
    void theTestProfilePicksTheFixedClock() {
        assertThat(leaderboard.title("Fran")).isEqualTo("Fran leaderboard, 2026-11-28");
    }
}
