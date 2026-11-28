package com.spring2learn.box.autoconfig.app;

import static org.assertj.core.api.Assertions.assertThat;

import com.spring2learn.box.autoconfig.scoreboard.Scoreboard;
import com.spring2learn.box.autoconfig.scoreboard.ScoreboardAutoConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.condition.ConditionEvaluationReport;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ConfigurableApplicationContext;

@SpringBootTest
class BootIntegrationTest {
    @Autowired
    ConfigurableApplicationContext context;

    @Test
    void theRealAppGetsTheScoreboardFromTheImportsFile() {
        assertThat(context.getBean(Scoreboard.class).title()).isEqualTo("CrossFit Norte"); // application.properties
    }

    // @step:report
    @Test
    void theConditionReportExplainsEveryDecision() {
        ConditionEvaluationReport report = ConditionEvaluationReport.get(context.getBeanFactory());

        assertThat(report.getConditionAndOutcomesBySource())        // what debug=true prints at startup
            .containsKey(ScoreboardAutoConfiguration.class.getName())
            .hasEntrySatisfying(ScoreboardAutoConfiguration.class.getName() + "#scoreboard",
                outcomes -> assertThat(outcomes.isFullMatch()).isTrue());
        assertThat(context.containsBean("dataSource")).isFalse();    // no JDBC on the classpath: no DataSource
    }
    // @end

    // @step:exclude
    @Test
    void anAutoConfigurationCanBeExcluded() {
        try (var ctx = new SpringApplicationBuilder(BoxApplication.class)
                .web(WebApplicationType.NONE)
                .properties("spring.autoconfigure.exclude=" + ScoreboardAutoConfiguration.class.getName())
                .run()) {
            assertThat(ctx.getBeansOfType(Scoreboard.class)).isEmpty();
        }
    }
    // @end
}
