package com.spring2learn.box.testing.web;

import com.spring2learn.box.testing.LeaderboardService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class LeaderboardController {
    private final LeaderboardService leaderboard;

    public LeaderboardController(LeaderboardService leaderboard) {
        this.leaderboard = leaderboard;
    }

    @GetMapping("/api/podium")
    public List<String> podium(@RequestParam(defaultValue = "Fran") String wod) {
        return leaderboard.podium(wod);
    }
}
