package com.spring2learn.box.scopes;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

// @step:singleton
@Component // singleton by default: ONE leaderboard shared by every athlete and every thread
public class Leaderboard {
    private final Map<String, Duration> best = new ConcurrentHashMap<>(); // shared state: thread-safe map

    public void record(String athlete, Duration time) {
        best.merge(athlete, time, (a, b) -> a.compareTo(b) <= 0 ? a : b);
    }

    public Map<String, Duration> standings() {
        return Map.copyOf(best);
    }
}
// @end
