package com.spring2learn.box.bootprops;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

// @step:relaxed
@SpringBootTest(properties = {
    "box.maxAthletes=25",              // camelCase works too (relaxed binding)…
    "box.class-duration=PT45M"})       // …and ISO-8601 durations
class RelaxedBindingTest {
    @Autowired
    BoxProperties box;

    @Test
    void manySpellingsOneProperty() {
        assertThat(box.maxAthletes()).isEqualTo(25);
        assertThat(box.classDuration().toMinutes()).isEqualTo(45);
    }
}
// @end
