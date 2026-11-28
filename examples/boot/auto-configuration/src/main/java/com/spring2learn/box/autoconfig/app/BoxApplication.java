package com.spring2learn.box.autoconfig.app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** The app scans only its own package: the scoreboard arrives through auto-configuration. */
@SpringBootApplication
public class BoxApplication {
    public static void main(String[] args) {
        SpringApplication.run(BoxApplication.class, args);
    }
}
