package com.spring2learn.box.actuator.before;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// @step:hand-made
/** Before: a hand-made status page. Always "OK", always 200, and nothing about the database or the metrics. */
@RestController
public class StatusController {
    @GetMapping("/legacy/status")
    public Map<String, String> status() {
        return Map.of("status", "OK");     // even when the rowers are broken
    }
}
// @end
