package com.spring2learn.box.bootintro;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.server.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;

class SpringApplicationTest {

    // @step:run
    @Test
    void runStartsTheServerAndTheRunnersAndReturnsTheContext() {
        try (ConfigurableApplicationContext ctx = new SpringApplicationBuilder(BoxApplication.class)
                .properties("server.port=0")                       // any free port
                .run("--box=norte", "extra")) {
            assertThat(ctx).isInstanceOf(WebServerApplicationContext.class); // webmvc on the classpath → servlet app
            assertThat(((WebServerApplicationContext) ctx).getWebServer().getPort()).isPositive();
            assertThat(ctx.getBean(StartupLog.class).lines())
                .containsExactly("seed: 2 args", "open: box=[norte]", "ready"); // runners in @Order, then ready
        }
    }
    // @end

    // @step:customize
    @Test
    void theApplicationTypeCanBeForced() {
        try (var ctx = new SpringApplicationBuilder(BoxApplication.class)
                .web(WebApplicationType.NONE)        // no server: a plain ApplicationContext
                .properties("spring.main.banner-mode=off")
                .run()) {
            assertThat(ctx).isNotInstanceOf(WebServerApplicationContext.class);
            assertThat(ctx.getBean(StartupLog.class).lines()).contains("ready");
        }
    }
    // @end
}
