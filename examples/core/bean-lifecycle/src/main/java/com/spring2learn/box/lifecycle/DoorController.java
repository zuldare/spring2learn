package com.spring2learn.box.lifecycle;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.time.Clock;
import java.time.LocalTime;
import org.springframework.beans.factory.BeanNameAware;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;

/** The box's door controller: it opens the doors once it's fully configured and locks them at shutdown. */
public class DoorController implements BeanNameAware, InitializingBean, DisposableBean {
    private Clock clock;
    private int capacity = 12;
    private LocalTime openedAt;
    private boolean open;

    // @step:build
    public DoorController() {
        LifecycleLog.add("1 constructor");
    }

    @Autowired
    public void setClock(Clock clock) {             // dependency injection
        this.clock = clock;
        LifecycleLog.add("2 inject clock");
    }

    public void setCapacity(int capacity) {         // value set by the BeanFactoryPostProcessor
        this.capacity = capacity;
        LifecycleLog.add("2 inject capacity=" + capacity);
    }

    @Override
    public void setBeanName(String name) {          // Aware callbacks come after injection
        LifecycleLog.add("3 BeanNameAware " + name);
    }
    // @end

    // @step:init
    @PostConstruct
    void postConstruct() {
        openedAt = LocalTime.now(clock);           // safe: every dependency is set
        LifecycleLog.add("5 @PostConstruct");
    }

    @Override
    public void afterPropertiesSet() {
        LifecycleLog.add("6 afterPropertiesSet");
    }

    public void openDoors() {                       // @Bean(initMethod = "openDoors")
        open = true;
        LifecycleLog.add("7 initMethod");
    }
    // @end

    // @step:destroy
    @PreDestroy
    void preDestroy() {
        LifecycleLog.add("10 @PreDestroy");
    }

    @Override
    public void destroy() {
        LifecycleLog.add("11 DisposableBean.destroy");
    }

    public void lockDoors() {                       // @Bean(destroyMethod = "lockDoors")
        open = false;
        LifecycleLog.add("12 destroyMethod");
    }
    // @end

    public boolean isOpen() { return open; }
    public int capacity() { return capacity; }
    public LocalTime openedAt() { return openedAt; }
}
