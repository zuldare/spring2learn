package com.spring2learn.box.bootintro.web;

import java.util.List;
import com.spring2learn.box.bootintro.StartupLog;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HelloController {
    private final StartupLog log;

    public HelloController(StartupLog log) {
        this.log = log;
    }

    @GetMapping("/api/startup")
    public List<String> startup() {
        return log.lines();
    }
}
