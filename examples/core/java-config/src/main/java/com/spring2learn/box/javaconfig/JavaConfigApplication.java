package com.spring2learn.box.javaconfig;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;

// Scans only the web package: the configuration comes in through @Import, so LitePricingConfig stays out.
@SpringBootApplication(scanBasePackages = "com.spring2learn.box.javaconfig.web")
@Import(BoxConfig.class)
public class JavaConfigApplication {
    public static void main(String[] args) {
        SpringApplication.run(JavaConfigApplication.class, args);
    }
}
