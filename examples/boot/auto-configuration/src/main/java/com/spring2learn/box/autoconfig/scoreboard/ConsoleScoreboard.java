package com.spring2learn.box.autoconfig.scoreboard;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class ConsoleScoreboard implements Scoreboard {
    private final String title;
    private final List<String> lines = new CopyOnWriteArrayList<>();

    public ConsoleScoreboard(String title) {
        this.title = title;
    }

    @Override
    public String title() {
        return title;
    }

    @Override
    public void post(String athlete, String result) {
        lines.add(athlete + " " + result);
    }

    @Override
    public List<String> lines() {
        return List.copyOf(lines);
    }
}
