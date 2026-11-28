package com.spring2learn.box.scopes;

import jakarta.annotation.PreDestroy;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

// @step:prototype
@Component
@Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE) // = @Scope("prototype"): a new timer every time one is asked for
public class WodTimer {
    public static final AtomicInteger CREATED = new AtomicInteger();
    public static final AtomicInteger DESTROYED = new AtomicInteger();

    private final int number = CREATED.incrementAndGet();
    private long startedAt;                // state that belongs to ONE athlete

    public void start(long nowMillis) {
        startedAt = nowMillis;
    }

    public Duration stop(long nowMillis) {
        return Duration.ofMillis(nowMillis - startedAt);
    }

    public int number() {
        return number;
    }

    @PreDestroy
    void cleanUp() {
        DESTROYED.incrementAndGet();       // never called for prototypes
    }
}
// @end
