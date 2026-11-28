package com.spring2learn.box.props;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

class ValueTest {

    @Test
    void placeholdersDefaultsAndSpel() {
        try (var ctx = new AnnotationConfigApplicationContext(PropsConfig.class)) {
            BoxSettings s = ctx.getBean(BoxSettings.class);

            assertThat(s.name()).isEqualTo("CrossFit Norte");
            assertThat(s.capacity()).isEqualTo(12);                        // the file wins over the default
            assertThat(s.plans()).containsExactly("monthly", "ten-pack", "drop-in");
            assertThat(s.waitlist()).isEqualTo(24);                        // #{12 * 2}
            assertThat(s.classesPerDay()).isEqualTo(18);                   // 3 coaches * 6
            assertThat(s.timezone()).isEqualTo("Europe/Madrid");           // Elvis fallback
        }
    }
}
