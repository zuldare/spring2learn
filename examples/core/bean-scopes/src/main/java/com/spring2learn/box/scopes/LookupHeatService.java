package com.spring2learn.box.scopes;

import org.springframework.beans.factory.annotation.Lookup;
import org.springframework.stereotype.Service;

// @step:lookup
@Service
public abstract class LookupHeatService {

    @Lookup // Spring overrides this method (CGLIB) to return getBean(WodTimer.class)
    protected abstract WodTimer newTimer();

    public WodTimer timerForNextAthlete() {
        return newTimer();
    }
}
// @end
