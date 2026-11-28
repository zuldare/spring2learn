package com.spring2learn.box.props;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.context.support.PropertySourcesPlaceholderConfigurer;

// @step:property-source
@Configuration
@ComponentScan(basePackageClasses = PropsConfig.class, excludeFilters =
    @ComponentScan.Filter(type = org.springframework.context.annotation.FilterType.REGEX, pattern = ".*\\.web\\..*"))
@PropertySource("classpath:box.properties") // adds the file to the Environment
public class PropsConfig {

    @Bean // static: it is a BeanFactoryPostProcessor and must exist before the other beans
    public static PropertySourcesPlaceholderConfigurer placeholders() {
        return new PropertySourcesPlaceholderConfigurer(); // strict: an unknown ${…} fails at startup
    }
}
// @end
