package com.spring2learn.box.ioc;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.BeanCurrentlyInCreationException;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.stereotype.Component;

class CircularDependencyTest {

    // @step:cycle
    @Component
    static class Coach {
        Coach(Schedule schedule) { }
    }

    @Component
    static class Schedule {
        Schedule(Coach coach) { }   // Coach needs Schedule, Schedule needs Coach
    }

    @Test
    void constructorCyclesCannotBeResolved() {
        assertThatThrownBy(() -> new AnnotationConfigApplicationContext(Coach.class, Schedule.class))
            .hasRootCauseInstanceOf(BeanCurrentlyInCreationException.class);
    }
    // @end
}
