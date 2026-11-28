package com.spring2learn.box.autoconfig.scoreboard;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ScoreboardController {
    private final Scoreboard scoreboard;

    public ScoreboardController(Scoreboard scoreboard) {
        this.scoreboard = scoreboard;
    }

    @GetMapping("/scoreboard")
    public Map<String, Object> show() {
        return Map.of("title", scoreboard.title(), "lines", scoreboard.lines());
    }
}
