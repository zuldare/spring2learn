package com.spring2learn.box.lifecycle;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.spring2learn.box.lifecycle.before.EagerDoor;
import java.time.Clock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.BeanCreationException;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

class LifecycleOrderTest {

    @BeforeEach
    void reset() {
        LifecycleLog.clear();
    }

    // @step:order
    @Test
    void theCallbacksRunInTheDocumentedOrder() {
        var ctx = new AnnotationConfigApplicationContext(LifecycleConfig.class);
        DoorController door = ctx.getBean(DoorController.class);
        assertThat(door.isOpen()).isTrue();
        assertThat(door.capacity()).isEqualTo(20);   // changed in the recipe by the BFPP

        ctx.close();
        assertThat(LifecycleLog.events()).containsExactly(
            "0 BeanFactoryPostProcessor",
            "1 constructor",
            "2 inject clock", "2 inject capacity=20",
            "3 BeanNameAware doorController",
            "4 BPP before init",
            "5 @PostConstruct", "6 afterPropertiesSet", "7 initMethod",
            "8 BPP after init",
            "10 @PreDestroy", "11 DisposableBean.destroy", "12 destroyMethod");
    }
    // @end

    @Configuration
    static class EagerConfig {
        @Bean
        Clock clock() {
            return Clock.systemUTC();
        }

        @Bean
        EagerDoor eagerDoor() {
            return new EagerDoor();
        }
    }

    @Test
    void workInTheConstructorRunsBeforeInjection() {
        assertThatThrownBy(() -> new AnnotationConfigApplicationContext(EagerConfig.class))
            .isInstanceOf(BeanCreationException.class)
            .hasRootCauseInstanceOf(NullPointerException.class);
    }
}
