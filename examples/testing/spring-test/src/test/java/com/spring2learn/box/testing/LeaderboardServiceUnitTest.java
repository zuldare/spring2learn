package com.spring2learn.box.testing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.util.List;
import org.junit.jupiter.api.Test;

// @step:unit
class LeaderboardServiceUnitTest {          // no Spring at all: milliseconds
    ResultRepository results = mock(ResultRepository.class);  // a Mockito mock instead of the database
    LeaderboardService service = new LeaderboardService(results, Clock.systemUTC(), 3);

    @Test
    void thePodiumComesFromTheRepository() {
        when(results.fastest("Fran", 3)).thenReturn(List.of("Ana", "Leo"));

        assertThat(service.podium("Fran")).containsExactly("Ana", "Leo");
    }

    @Test
    void invalidTimesNeverReachTheRepository() {
        assertThatThrownBy(() -> service.record("Ana", "Fran", 0)).isInstanceOf(IllegalArgumentException.class);
        verify(results, never()).save(anyString(), anyString(), anyInt());
    }
}
// @end
