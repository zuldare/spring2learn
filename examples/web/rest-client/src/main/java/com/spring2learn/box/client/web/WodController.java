package com.spring2learn.box.client.web;

import com.spring2learn.box.client.Wod;
import com.spring2learn.box.client.WodClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class WodController {
    private final WodClient whiteboard;

    public WodController(WodClient whiteboard) {
        this.whiteboard = whiteboard;
    }

    @GetMapping("/api/wod-of-the-day")
    public Wod today() {
        return whiteboard.today();
    }
}
