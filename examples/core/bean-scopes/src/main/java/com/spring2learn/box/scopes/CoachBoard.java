package com.spring2learn.box.scopes;

import org.springframework.stereotype.Component;

// @step:prototype-in-singleton
@Component
public class CoachBoard {
    private final WodTimer timer; // injected ONCE, when the singleton is created

    public CoachBoard(WodTimer timer) {
        this.timer = timer;
    }

    public WodTimer timerForNextAthlete() {
        return timer;             // ⚠ always the same "prototype"
    }
}
// @end
