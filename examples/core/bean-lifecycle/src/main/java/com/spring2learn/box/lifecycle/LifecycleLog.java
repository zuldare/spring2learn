package com.spring2learn.box.lifecycle;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Every lifecycle callback writes a line here, so the tests can check the exact order. */
public final class LifecycleLog {
    private static final List<String> EVENTS = new CopyOnWriteArrayList<>();

    private LifecycleLog() {
    }

    public static void add(String event) {
        EVENTS.add(event);
    }

    public static List<String> events() {
        return List.copyOf(EVENTS);
    }

    public static void clear() {
        EVENTS.clear();
    }
}
