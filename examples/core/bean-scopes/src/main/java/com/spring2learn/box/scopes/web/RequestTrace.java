package com.spring2learn.box.scopes.web;

import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.RequestScope;

// @step:request-scope
@Component
@RequestScope // = @Scope(value = "request", proxyMode = ScopedProxyMode.TARGET_CLASS)
public class RequestTrace {
    private final String id = UUID.randomUUID().toString(); // one per HTTP request

    public String id() {
        return id;
    }
}
// @end
