package com.spring2learn.box.javaconfig;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

class ImportAndNamingTest {

    @Test
    void oneEntryPointBringsInTheImportedClasses() {
        try (var ctx = new AnnotationConfigApplicationContext(BoxConfig.class)) {
            assertThat(ctx.getBeanDefinitionNames())
                .contains("priceList", "membershipService", "dropInService", "boxClock");
            assertThat(ctx.getBean(MembershipService.class).monthlyFee()).isEqualByComparingTo("79.00");
        }
    }

    @Test
    void theNameAndTheAliasPointToTheSameBean() {
        try (var ctx = new AnnotationConfigApplicationContext(ClockConfig.class)) {
            assertThat(ctx.getBean("boxClock")).isSameAs(ctx.getBean("clock"));
            assertThat(ctx.getAliases("boxClock")).containsExactly("clock");
            assertThat(ctx.containsBean("systemClock")).isFalse(); // the method name is not used
            assertThat(ctx.getBean(Clock.class)).isNotNull();
        }
    }
}
