package com.spring2learn.box.props;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.BeanCreationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.support.PropertySourcesPlaceholderConfigurer;

class PlaceholderTest {

    /** Not a @Component (PropsConfig's scan must not find it): the tests register it by class. */
    static class Owner {
        final String owner;

        Owner(@Value("${box.owner}") String owner) {   // nobody defines box.owner
            this.owner = owner;
        }
    }

    // @step:placeholder-trap
    @Test
    void withoutAPlaceholderConfigurerAnUnknownKeyStaysLiteral() {
        try (var ctx = new AnnotationConfigApplicationContext(Owner.class)) {
            assertThat(ctx.getBean(Owner.class).owner).isEqualTo("${box.owner}"); // lenient fallback
        }
    }

    @Test
    void withPropertySourcesPlaceholderConfigurerItFailsAtStartup() {
        assertThatThrownBy(() -> new AnnotationConfigApplicationContext(
                Owner.class, PropertySourcesPlaceholderConfigurer.class))
            .isInstanceOf(BeanCreationException.class)
            .hasStackTraceContaining("Could not resolve placeholder 'box.owner'");
    }
    // @end
}
