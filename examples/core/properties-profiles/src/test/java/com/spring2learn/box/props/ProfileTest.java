package com.spring2learn.box.props;

import static org.assertj.core.api.Assertions.assertThat;

import com.spring2learn.box.props.mail.AuditMailListener;
import com.spring2learn.box.props.mail.ConsoleMailer;
import com.spring2learn.box.props.mail.SmtpMailer;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

class ProfileTest {

    @Test
    void withNoActiveProfileTheDefaultProfileApplies() {
        try (var ctx = new AnnotationConfigApplicationContext(PropsConfig.class)) {
            assertThat(ctx.getEnvironment().getActiveProfiles()).isEmpty();
            assertThat(ctx.getBean(WelcomeService.class).welcome("Ana")).startsWith("console");
            assertThat(ctx.getBeansOfType(AuditMailListener.class)).hasSize(1); // "!prod"
        }
    }

    // @step:activate
    @Test
    void activatingProdSwapsTheMailer() {
        try (var ctx = new AnnotationConfigApplicationContext()) {
            ctx.getEnvironment().setActiveProfiles("prod");     // BEFORE register/refresh
            ctx.register(PropsConfig.class);
            ctx.refresh();

            assertThat(ctx.getBean(WelcomeService.class).welcome("Ana")).startsWith("smtp");
            assertThat(ctx.getBeansOfType(ConsoleMailer.class)).isEmpty();      // "dev", "default": off
            assertThat(ctx.getBeansOfType(AuditMailListener.class)).isEmpty();  // "!prod": off
            assertThat(ctx.getBean(SmtpMailer.class)).isNotNull();
        }
    }
    // @end
}
