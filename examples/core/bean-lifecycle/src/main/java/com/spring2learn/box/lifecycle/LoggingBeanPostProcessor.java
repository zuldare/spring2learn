package com.spring2learn.box.lifecycle;

import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.PriorityOrdered;

// @step:bpp
/** Called for EVERY bean, around its initialization callbacks. */
public class LoggingBeanPostProcessor implements BeanPostProcessor, PriorityOrdered {
    @Override
    public Object postProcessBeforeInitialization(Object bean, String name) {
        if (bean instanceof DoorController) LifecycleLog.add("4 BPP before init");
        return bean;
    }

    @Override
    public Object postProcessAfterInitialization(Object bean, String name) {
        if (bean instanceof DoorController) LifecycleLog.add("8 BPP after init");
        return bean; // could return a different object, e.g. a proxy
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE; // before the processor that runs @PostConstruct
    }
}
// @end
