package com.spring2learn.box.testing;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

public class LeaderboardService {
    private final ResultRepository results;
    private final Clock clock;
    private final int size;

    public LeaderboardService(ResultRepository results, Clock clock, int size) {
        this.results = results;
        this.clock = clock;
        this.size = size;
    }

    public void record(String athlete, String wod, int seconds) {
        if (seconds <= 0) {
            throw new IllegalArgumentException("time must be positive");
        }
        results.save(athlete, wod, seconds);
    }

    public List<String> podium(String wod) {
        return results.fastest(wod, size);
    }

    public String title(String wod) {
        return wod + " leaderboard, " + LocalDate.now(clock);
    }
}
