package com.spring2learn.box.scan;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;

// @step:scan
@Configuration
@ComponentScan(
    basePackages = {"com.spring2learn.box.scan.payments", "com.spring2learn.box.scan.members"},
    excludeFilters = @ComponentScan.Filter(type = FilterType.REGEX, pattern = ".*Legacy.*"))
public class BoxScanConfig {
}
// @end
