package com.spring2learn.box.javaconfig;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.parsing.BeanDefinitionParsingException;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

class FinalConfigTest {

    // @step:final
    @Configuration
    static final class FinalConfig {      // CGLIB cannot subclass a final class
        @Bean
        PriceList priceList() {
            return new PriceList();
        }
    }

    @Test
    void aFinalConfigurationClassIsRejected() {
        assertThatThrownBy(() -> new AnnotationConfigApplicationContext(FinalConfig.class))
            .isInstanceOf(BeanDefinitionParsingException.class)
            .hasMessageContaining("may not be final");
    }
    // @end
}
