package com.spring2learn.box.client;

import java.net.URI;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.restclient.RestTemplateBuilder;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class LegacyWodClient {
    private final RestTemplate rest;

    public LegacyWodClient(RestTemplateBuilder builder, @Value("${whiteboard.url}") String baseUrl) {
        this.rest = builder.rootUri(baseUrl).build();             // Boot's builder: converters already set
    }

    // @step:read
    public Wod today() {
        return rest.getForObject("/wods/today", Wod.class);       // just the body, JSON → Wod
    }

    public ResponseEntity<Wod> todayWithHeaders() {
        return rest.getForEntity("/wods/today", Wod.class);       // status + headers + body
    }

    public Wod byName(String name) {
        return rest.getForObject("/wods/{name}", Wod.class, name); // URI template variables
    }
    // @end

    // @step:write
    public URI publish(Wod wod) {
        return rest.postForLocation("/wods", wod);                // POST, returns the Location header
    }

    public void rename(String name, Wod wod) {
        rest.put("/wods/{name}", wod, name);                      // PUT, returns nothing
    }

    public void remove(String name) {
        rest.delete("/wods/{name}", name);
    }

    public List<Wod> history() {
        return rest.exchange("/wods", HttpMethod.GET, null,       // the general-purpose method
            new ParameterizedTypeReference<List<Wod>>() { }).getBody(); // generic type survives erasure
    }
    // @end
}
