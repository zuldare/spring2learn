package com.spring2learn.box.lifecycle.before;

import java.time.Clock;
import java.time.LocalTime;
import org.springframework.beans.factory.annotation.Autowired;

// @step:eager
/** Before: start-up work in the constructor, where setter-injected dependencies are still null. */
public class EagerDoor {
    private Clock clock;
    private LocalTime openedAt;

    public EagerDoor() {
        this.openedAt = LocalTime.now(clock); // NullPointerException: clock is not injected yet
    }

    @Autowired
    public void setClock(Clock clock) {
        this.clock = clock;
    }
}
// @end
