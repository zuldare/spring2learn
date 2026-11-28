package com.spring2learn.box.lifecycle;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// @step:config
@Configuration
public class LifecycleConfig {

    @Bean // static: post-processors are created before every other bean
    public static CapacityPostProcessor capacityPostProcessor() {
        return new CapacityPostProcessor();
    }

    @Bean
    public static LoggingBeanPostProcessor loggingBeanPostProcessor() {
        return new LoggingBeanPostProcessor();
    }

    @Bean
    public static AuditingPostProcessor auditingPostProcessor() {
        return new AuditingPostProcessor();
    }

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean(initMethod = "openDoors", destroyMethod = "lockDoors")
    public DoorController doorController() {
        return new DoorController();
    }

    @Bean
    public CheckInDesk checkInDesk() {
        return new CheckInDesk();
    }
}
// @end
