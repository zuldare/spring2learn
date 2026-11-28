package com.spring2learn.box.lifecycle.web;

import com.spring2learn.box.lifecycle.DoorController;
import com.spring2learn.box.lifecycle.LifecycleLog;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class LifecycleController {
    private final DoorController door;

    public LifecycleController(DoorController door) {
        this.door = door;
    }

    @GetMapping("/api/lifecycle")
    public Map<String, Object> lifecycle() {
        List<String> events = LifecycleLog.events();
        return Map.of("open", door.isOpen(), "capacity", door.capacity(), "events", events);
    }
}
