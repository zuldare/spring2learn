package com.spring2learn.box.javaconfig;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.util.Objects;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.BeanDefinitionOverrideException;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

class OverridingTest {

    @Configuration
    static class FirstConfig {
        @Bean
        String greeting() {
            return "first";
        }
    }

    @Configuration
    static class SecondConfig {
        @Bean
        String greeting() {
            return "second";
        }
    }

    // @step:overriding
    @Test
    void plainSpringLetsTheLastDefinitionWin() {
        try (var ctx = new AnnotationConfigApplicationContext(FirstConfig.class, SecondConfig.class)) {
            assertThat(ctx.getBean("greeting")).isEqualTo("second"); // silently replaced
        }
    }

    @Test
    void springBootRefusesToOverrideByDefault() {
        Throwable error = catchThrowable(() -> new SpringApplicationBuilder(FirstConfig.class, SecondConfig.class)
            .web(WebApplicationType.NONE).run().close());

        assertThat(Stream.iterate(error, Objects::nonNull, Throwable::getCause))
            .anyMatch(BeanDefinitionOverrideException.class::isInstance);
    }
    // @end
}
