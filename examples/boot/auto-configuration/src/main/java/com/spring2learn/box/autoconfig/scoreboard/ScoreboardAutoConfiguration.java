package com.spring2learn.box.autoconfig.scoreboard;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// @step:auto
@AutoConfiguration                                       // listed in META-INF/spring/…AutoConfiguration.imports
@ConditionalOnProperty(prefix = "box.scoreboard", name = "enabled",
                       havingValue = "true", matchIfMissing = true)  // on unless box.scoreboard.enabled=false
public class ScoreboardAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean                            // back off if the app defines its own Scoreboard
    public Scoreboard scoreboard(@Value("${box.scoreboard.title:Scoreboard}") String title) {
        return new ConsoleScoreboard(title);
    }
    // @end

    // @step:web
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnWebApplication                         // only in a web application…
    @ConditionalOnClass(name = "org.springframework.web.servlet.DispatcherServlet") // …with Spring MVC around
    static class ScoreboardWebConfiguration {
        @Bean
        ScoreboardController scoreboardController(Scoreboard scoreboard) {
            return new ScoreboardController(scoreboard);
        }
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(name = "org.springframework.jdbc.core.JdbcTemplate") // not on this classpath
    static class JdbcScoreboardConfiguration {
        @Bean
        String jdbcScoreboardTable() {
            return "scoreboard";
        }
    }
    // @end
}
