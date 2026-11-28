package com.spring2learn.box.bootintro;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.AnnotatedElementUtils;

class SpringBootApplicationTest {

    // @step:meta
    @Test
    void springBootApplicationIsThreeAnnotationsInOne() {
        assertThat(AnnotatedElementUtils.hasAnnotation(BoxApplication.class, SpringBootConfiguration.class)).isTrue();
        assertThat(AnnotatedElementUtils.hasAnnotation(BoxApplication.class, Configuration.class)).isTrue(); // via @SpringBootConfiguration
        assertThat(AnnotatedElementUtils.hasAnnotation(BoxApplication.class, EnableAutoConfiguration.class)).isTrue();
        assertThat(AnnotatedElementUtils.hasAnnotation(BoxApplication.class, ComponentScan.class)).isTrue();
    }
    // @end
}
