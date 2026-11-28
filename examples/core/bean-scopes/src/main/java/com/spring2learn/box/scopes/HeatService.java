package com.spring2learn.box.scopes;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

// @step:provider
@Service
public class HeatService {
    private final ObjectProvider<WodTimer> timers; // a factory handle, not a timer

    public HeatService(ObjectProvider<WodTimer> timers) {
        this.timers = timers;
    }

    public WodTimer timerForNextAthlete() {
        return timers.getObject();                 // asks the container each time: a new prototype
    }
}
// @end
