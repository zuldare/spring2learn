package com.spring2learn.box.client;

import java.net.URI;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class WodClient {
    private final RestClient rest;

    // @step:builder
    public WodClient(RestClient.Builder builder, @Value("${whiteboard.url}") String baseUrl) {
        this.rest = builder.baseUrl(baseUrl).build();  // prototype builder from Boot, with message converters
    }
    // @end

    // @step:fluent
    public Wod today() {
        return rest.get()
            .uri("/wods/today")
            .accept(MediaType.APPLICATION_JSON)
            .retrieve()                                // send it and look at the response
            .body(Wod.class);                          // JSON → Wod (4xx/5xx → RestClientResponseException)
    }

    public List<Wod> history() {
        return rest.get().uri("/wods").retrieve()
            .body(new ParameterizedTypeReference<List<Wod>>() { });
    }

    public URI publish(Wod wod) {
        return rest.post().uri("/wods")
            .contentType(MediaType.APPLICATION_JSON)
            .body(wod)                                 // Wod → JSON
            .retrieve()
            .toBodilessEntity()
            .getHeaders().getLocation();
    }
    // @end

    // @step:on-status
    public Wod byName(String name) {
        return rest.get().uri("/wods/{name}", name)
            .retrieve()
            .onStatus(status -> status.isSameCodeAs(HttpStatus.NOT_FOUND),   // map a status to YOUR exception
                (request, response) -> { throw new WodNotFoundException(name); })
            .body(Wod.class);
    }
    // @end
}
