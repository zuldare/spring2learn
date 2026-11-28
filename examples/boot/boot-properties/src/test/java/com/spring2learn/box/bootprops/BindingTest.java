package com.spring2learn.box.bootprops;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class BindingTest {
    @Autowired
    BoxProperties box;

    // @step:binding
    @Test
    void typedBindingFromApplicationYml() {
        assertThat(box.name()).isEqualTo("CrossFit Norte");
        assertThat(box.maxAthletes()).isEqualTo(12);                          // "12" → int
        assertThat(box.classDuration()).isEqualTo(Duration.ofMinutes(60));    // "60m" → Duration
        assertThat(box.plans()).containsExactly("monthly", "ten-pack", "drop-in");
        assertThat(box.address().city()).isEqualTo("Madrid");                  // nested record
    }
    // @end
}
