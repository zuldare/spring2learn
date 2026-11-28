package com.spring2learn.box.bootprops.web;

import com.spring2learn.box.bootprops.BoxInfoService;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BoxController {
    private final BoxInfoService info;

    public BoxController(BoxInfoService info) {
        this.info = info;
    }

    @GetMapping("/api/box")
    public Map<String, String> box() {
        return Map.of("summary", info.summary());
    }
}
