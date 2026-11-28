package com.spring2learn.box.autoconfig;

import static org.assertj.core.api.Assertions.assertThat;

import com.spring2learn.box.autoconfig.scoreboard.ConsoleScoreboard;
import com.spring2learn.box.autoconfig.scoreboard.Scoreboard;
import com.spring2learn.box.autoconfig.scoreboard.ScoreboardAutoConfiguration;
import com.spring2learn.box.autoconfig.scoreboard.ScoreboardController;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.DispatcherServlet;

class ScoreboardAutoConfigurationTest {

    // @step:runner
    private final ApplicationContextRunner runner = new ApplicationContextRunner()   // a tiny context per test
        .withConfiguration(AutoConfigurations.of(ScoreboardAutoConfiguration.class));

    @Test
    void byDefaultTheConsoleScoreboardIsCreated() {
        runner.withPropertyValues("box.scoreboard.title=Norte")
            .run(ctx -> {
                assertThat(ctx).hasSingleBean(Scoreboard.class);
                assertThat(ctx.getBean(Scoreboard.class)).isInstanceOf(ConsoleScoreboard.class);
                assertThat(ctx.getBean(Scoreboard.class).title()).isEqualTo("Norte");
            });
    }
    // @end

    // @step:back-off
    @Configuration
    static class MyOwnScoreboard {
        @Bean
        Scoreboard tvScoreboard() {                      // the app's own bean…
            return new Scoreboard() {
                public String title() { return "TV"; }
                public void post(String a, String r) { }
                public List<String> lines() { return List.of(); }
            };
        }
    }

    @Test
    void theAutoConfigurationBacksOffWhenTheAppHasItsOwnBean() {
        runner.withUserConfiguration(MyOwnScoreboard.class)
            .run(ctx -> {
                assertThat(ctx).hasSingleBean(Scoreboard.class);           // …so only ONE Scoreboard
                assertThat(ctx.getBean(Scoreboard.class).title()).isEqualTo("TV");
            });
    }

    @Test
    void aPropertySwitchesItOff() {
        runner.withPropertyValues("box.scoreboard.enabled=false")
            .run(ctx -> assertThat(ctx).doesNotHaveBean(Scoreboard.class));
    }
    // @end

    // @step:classpath
    @Test
    void classpathConditions() {
        new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ScoreboardAutoConfiguration.class))
            .run(ctx -> assertThat(ctx).hasSingleBean(ScoreboardController.class)); // web app + Spring MVC

        new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ScoreboardAutoConfiguration.class))
            .withClassLoader(new FilteredClassLoader(DispatcherServlet.class))      // pretend MVC is absent
            .run(ctx -> assertThat(ctx).doesNotHaveBean(ScoreboardController.class));

        runner.run(ctx -> {
            assertThat(ctx).doesNotHaveBean(ScoreboardController.class);         // not a web app
            assertThat(ctx).doesNotHaveBean("jdbcScoreboardTable");              // no JdbcTemplate class
        });
    }
    // @end
}
