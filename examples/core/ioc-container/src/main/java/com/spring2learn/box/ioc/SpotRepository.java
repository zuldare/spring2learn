package com.spring2learn.box.ioc;

// @step:contracts
public interface SpotRepository {
    /** Takes one spot in the class; returns the spots left, or -1 if it was full. */
    int takeSpot(String wod);
}
// @end
