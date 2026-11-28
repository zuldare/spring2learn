package com.spring2learn.box.bootintro;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// @step:main
@SpringBootApplication   // = @SpringBootConfiguration + @EnableAutoConfiguration + @ComponentScan
public class BoxApplication {

    public static void main(String[] args) {
        SpringApplication.run(BoxApplication.class, args); // creates the context, starts Tomcat, runs runners
    }
}
// @end
