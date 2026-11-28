package com.spring2learn.box.bootprops;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;

class PrecedenceAndValidationTest {

    @AfterEach
    void clear() {
        System.clearProperty("box.max-athletes");
    }

    private SpringApplicationBuilder app() {
        return new SpringApplicationBuilder(BootPropertiesApplication.class).web(WebApplicationType.NONE);
    }

    // @step:precedence
    @Test
    void commandLineBeatsSystemPropertiesWhichBeatTheFiles() {
        System.setProperty("box.max-athletes", "30");                       // -Dbox.max-athletes=30
        try (var ctx = app().profiles("prod").run()) {
            assertThat(ctx.getBean(BoxProperties.class).maxAthletes()).isEqualTo(30); // beats both yml files
        }
        try (var ctx = app().profiles("prod").run("--box.max-athletes=40")) {
            assertThat(ctx.getBean(BoxProperties.class).maxAthletes()).isEqualTo(40); // command line wins
        }
    }
    // @end

    // @step:validation
    @Test
    void invalidValuesStopTheApplicationAtStartup() {
        assertThatThrownBy(() -> app().run("--box.max-athletes=0").close())  // @Min(1)
            .hasStackTraceContaining("box.maxAthletes")
            .hasStackTraceContaining("must be greater than or equal to 1");
    }
    // @end
}
