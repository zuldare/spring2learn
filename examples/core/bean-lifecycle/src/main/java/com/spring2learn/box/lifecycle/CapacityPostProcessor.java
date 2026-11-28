package com.spring2learn.box.lifecycle;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;

// @step:bfpp
/** Runs once, before any regular bean exists, and edits the RECIPES (bean definitions), not beans. */
public class CapacityPostProcessor implements BeanFactoryPostProcessor {
    @Override
    public void postProcessBeanFactory(ConfigurableListableBeanFactory factory) {
        BeanDefinition door = factory.getBeanDefinition("doorController");
        door.getPropertyValues().add("capacity", 20); // Spring will call setCapacity(20)
        LifecycleLog.add("0 BeanFactoryPostProcessor");
    }
}
// @end
