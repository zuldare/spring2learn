package com.spring2learn.box.ioc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.NoSuchBeanDefinitionException;
import org.springframework.beans.factory.NoUniqueBeanDefinitionException;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

class ContainerTest {

    // @step:container
    @Test
    void theContainerBuildsAndWiresTheBeans() {
        try (var context = new AnnotationConfigApplicationContext(BoxConfig.class)) {
            BookingService service = context.getBean(BookingService.class);      // by type
            Notifier notifier = context.getBean("notifier", Notifier.class);       // by name + type

            service.book("Ana", "Fran");

            assertThat(((EmailNotifier) notifier).outbox()).containsExactly("Ana: See you at Fran");
            assertThat(context.getBean(BookingService.class)).isSameAs(service); // singleton by default
        }
    }
    // @end

    // @step:lookup-errors
    @Test
    void lookupsFailLoudly() {
        try (var context = new AnnotationConfigApplicationContext(BoxConfig.class, ExtraNotifier.class)) {
            assertThatThrownBy(() -> context.getBean(Notifier.class))
                .isInstanceOf(NoUniqueBeanDefinitionException.class);   // two Notifier beans
            assertThatThrownBy(() -> context.getBean("coach"))
                .isInstanceOf(NoSuchBeanDefinitionException.class);     // no bean with that name
        }
    }
    // @end

    @Test
    void beanNamesAreTheMethodNames() {
        try (var context = new AnnotationConfigApplicationContext(BoxConfig.class)) {
            assertThat(context.getBeanDefinitionNames())
                .contains("boxConfig", "spotRepository", "notifier", "bookingService");
        }
    }

    @Configuration
    static class ExtraNotifier {
        @Bean
        Notifier smsNotifier() {
            return (athlete, message) -> { };
        }
    }
}
