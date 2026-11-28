package com.spring2learn.box.props.web;

import com.spring2learn.box.props.BoxSettings;
import com.spring2learn.box.props.WelcomeService;
import java.util.Map;
import org.springframework.context.annotation.PropertySource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@PropertySource("classpath:box.properties")
public class BoxController {
    private final BoxSettings settings;
    private final WelcomeService welcome;

    public BoxController(BoxSettings settings, WelcomeService welcome) {
        this.settings = settings;
        this.welcome = welcome;
    }

    @GetMapping("/api/box")
    public Map<String, Object> box() {
        return Map.of("name", settings.name(), "capacity", settings.capacity(), "plans", settings.plans());
    }

    @PostMapping("/api/welcome")
    public Map<String, String> welcome(@RequestParam String athlete) {
        return Map.of("sent", welcome.welcome(athlete));
    }
}
