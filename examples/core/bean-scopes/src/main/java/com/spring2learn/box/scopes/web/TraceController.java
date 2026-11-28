package com.spring2learn.box.scopes.web;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TraceController {
    private final RequestTrace trace; // a singleton holding a request-scoped bean: it gets the proxy

    public TraceController(RequestTrace trace) {
        this.trace = trace;
    }

    @GetMapping("/api/trace")
    public Map<String, String> trace() {
        return Map.of("first", trace.id(), "second", trace.id(), "proxy", trace.getClass().getSimpleName());
    }
}
