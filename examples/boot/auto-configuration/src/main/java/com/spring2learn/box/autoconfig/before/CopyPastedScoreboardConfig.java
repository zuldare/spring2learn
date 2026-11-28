package com.spring2learn.box.autoconfig.before;

import com.spring2learn.box.autoconfig.scoreboard.ConsoleScoreboard;
import com.spring2learn.box.autoconfig.scoreboard.Scoreboard;
import com.spring2learn.box.autoconfig.scoreboard.ScoreboardController;
import org.springframework.context.annotation.Bean;

// @step:copy-paste
/** Before: every box app copied this class, and nobody could switch the scoreboard off or replace it. */
public class CopyPastedScoreboardConfig {
    @Bean
    Scoreboard scoreboard() {
        return new ConsoleScoreboard("CrossFit Norte");  // hard-coded, always created
    }

    @Bean
    ScoreboardController scoreboardController(Scoreboard scoreboard) {
        return new ScoreboardController(scoreboard);     // even in apps without a web layer
    }
}
// @end
