package com.spring2learn.box.scopes;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

class PrototypeInSingletonTest {

    @Test
    void constructorInjectionFreezesThePrototype() {
        try (var ctx = new AnnotationConfigApplicationContext(WodTimer.class, CoachBoard.class)) {
            CoachBoard board = ctx.getBean(CoachBoard.class);
            assertThat(board.timerForNextAthlete()).isSameAs(board.timerForNextAthlete());
        }
    }

    @Test
    void objectProviderAndLookupGiveANewOneEachTime() {
        try (var ctx = new AnnotationConfigApplicationContext(WodTimer.class, HeatService.class, LookupHeatService.class)) {
            HeatService heats = ctx.getBean(HeatService.class);
            LookupHeatService lookups = ctx.getBean(LookupHeatService.class);

            assertThat(heats.timerForNextAthlete()).isNotSameAs(heats.timerForNextAthlete());
            assertThat(lookups.timerForNextAthlete()).isNotSameAs(lookups.timerForNextAthlete());
        }
    }
}
