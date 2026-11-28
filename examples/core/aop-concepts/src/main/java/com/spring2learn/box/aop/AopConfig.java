package com.spring2learn.box.aop;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

// @step:enable
@Configuration
@EnableAspectJAutoProxy   // plain Spring: turn on @Aspect processing (Spring Boot does it for you)
@ComponentScan(basePackages = {"com.spring2learn.box.aop.service", "com.spring2learn.box.aop.aspect"})
public class AopConfig {
}
// @end
