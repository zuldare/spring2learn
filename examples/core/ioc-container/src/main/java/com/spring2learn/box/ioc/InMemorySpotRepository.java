package com.spring2learn.box.ioc;

import java.util.HashMap;
import java.util.Map;

public class InMemorySpotRepository implements SpotRepository {
    private final Map<String, Integer> spots = new HashMap<>();
    private final int capacity;

    public InMemorySpotRepository(int capacity) {
        this.capacity = capacity;
    }

    @Override
    public synchronized int takeSpot(String wod) {
        int left = spots.getOrDefault(wod, capacity);
        if (left == 0) {
            return -1;
        }
        spots.put(wod, left - 1);
        return left - 1;
    }
}
