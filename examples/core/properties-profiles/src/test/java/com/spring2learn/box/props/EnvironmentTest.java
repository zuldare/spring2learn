package com.spring2learn.box.props;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.Environment;

class EnvironmentTest {

    @AfterEach
    void clear() {
        System.clearProperty("box.name");
    }

    // @step:precedence
    @Test
    void aSystemPropertyBeatsThePropertiesFile() {
        System.setProperty("box.name", "CrossFit Sur");          // like -Dbox.name=… on the command line
        try (var ctx = new AnnotationConfigApplicationContext(PropsConfig.class)) {
            Environment env = ctx.getEnvironment();

            assertThat(env.getProperty("box.name")).isEqualTo("CrossFit Sur");
            assertThat(ctx.getBean(BoxSettings.class).name()).isEqualTo("CrossFit Sur");
            assertThat(env.getProperty("box.capacity", Integer.class)).isEqualTo(12); // typed lookup
            assertThatThrownBy(() -> env.getRequiredProperty("box.owner"))
                .isInstanceOf(IllegalStateException.class);       // required + missing = exception
        }
    }
    // @end
}
