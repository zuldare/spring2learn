package com.spring2learn.box.bootprops;

import org.springframework.stereotype.Service;

@Service
public class BoxInfoService {
    private final BoxProperties box;

    public BoxInfoService(BoxProperties box) {   // injected like any other bean
        this.box = box;
    }

    public String summary() {
        return box.name() + " (" + box.address().city() + "): " + box.maxAthletes() + " athletes, "
            + box.classDuration().toMinutes() + " min classes";
    }
}
