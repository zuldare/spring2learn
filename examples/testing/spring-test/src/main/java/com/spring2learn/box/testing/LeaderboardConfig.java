package com.spring2learn.box.testing;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/** Plain Spring configuration (no Boot magic), so the tests show the TestContext framework on its own. */
@Configuration
@EnableTransactionManagement
public class LeaderboardConfig {

    @Bean
    public DataSource dataSource() {
        return new EmbeddedDatabaseBuilder().setType(EmbeddedDatabaseType.H2)
            .generateUniqueName(true).addScript("leaderboard-schema.sql").build();
    }

    @Bean
    public JdbcTemplate jdbcTemplate(DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }

    @Bean
    public PlatformTransactionManager transactionManager(DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }

    @Bean
    public ResultRepository resultRepository(JdbcTemplate jdbc) {
        return new ResultRepository(jdbc);
    }

    @Bean
    public LeaderboardService leaderboardService(ResultRepository results, Clock clock,
                                                 @Value("${leaderboard.size:3}") int size) {
        return new LeaderboardService(results, clock, size);
    }

    @Bean
    @Profile("!test")
    public Clock systemClock() {
        return Clock.systemDefaultZone();
    }

    @Bean
    @Profile("test")                                  // a fixed date, so tests don't depend on "today"
    public Clock fixedClock() {
        return Clock.fixed(Instant.parse("2026-11-28T10:00:00Z"), ZoneOffset.UTC);
    }
}
