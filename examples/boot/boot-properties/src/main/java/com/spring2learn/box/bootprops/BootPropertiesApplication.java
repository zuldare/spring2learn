package com.spring2learn.box.bootprops;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan // registers every @ConfigurationProperties class in this package and below
public class BootPropertiesApplication {
    public static void main(String[] args) {
        SpringApplication.run(BootPropertiesApplication.class, args);
    }
}
