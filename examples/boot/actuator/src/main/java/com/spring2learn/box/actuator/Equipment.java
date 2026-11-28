package com.spring2learn.box.actuator;

import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.stereotype.Component;

/** The box's rowing machines: some may be out of order. */
@Component
public class Equipment {
    private final AtomicInteger workingRowers = new AtomicInteger(6);

    public int workingRowers() {
        return workingRowers.get();
    }

    public void setWorkingRowers(int rowers) {
        workingRowers.set(rowers);
    }
}
