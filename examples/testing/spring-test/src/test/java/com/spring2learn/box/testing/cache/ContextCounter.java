package com.spring2learn.box.testing.cache;

import java.util.concurrent.atomic.AtomicInteger;

/** A bean that counts how many times a context containing it has been created. */
public class ContextCounter {
    public static final AtomicInteger CREATED = new AtomicInteger();

    public ContextCounter() {
        CREATED.incrementAndGet();
    }
}
