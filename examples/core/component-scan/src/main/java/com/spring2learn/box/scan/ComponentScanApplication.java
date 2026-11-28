package com.spring2learn.box.scan;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.context.TypeExcludeFilter;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;

/**
 * What @SpringBootApplication expands to, spelled out so the scan can carry an extra filter:
 * the legacy class and the "before" package stay out of the context.
 */
@SpringBootConfiguration
@EnableAutoConfiguration
@ComponentScan(excludeFilters = {
    @ComponentScan.Filter(type = FilterType.CUSTOM, classes = TypeExcludeFilter.class),
    @ComponentScan.Filter(type = FilterType.REGEX, pattern = {".*Legacy.*", ".*\\.before\\..*"})})
public class ComponentScanApplication {
    public static void main(String[] args) {
        SpringApplication.run(ComponentScanApplication.class, args);
    }
}
