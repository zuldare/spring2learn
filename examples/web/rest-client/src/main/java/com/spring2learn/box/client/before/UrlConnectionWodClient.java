package com.spring2learn.box.client.before;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;

// @step:raw
/** Before: plain HttpURLConnection. Connection, status, stream and JSON, all by hand. */
public class UrlConnectionWodClient {
    private final String baseUrl;

    public UrlConnectionWodClient(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String todayAsJson() throws IOException {
        HttpURLConnection con = (HttpURLConnection) URI.create(baseUrl + "/wods/today").toURL().openConnection();
        con.setRequestMethod("GET");
        con.setRequestProperty("Accept", "application/json");
        if (con.getResponseCode() != 200) {                                   // status by hand
            throw new IOException("whiteboard answered " + con.getResponseCode());
        }
        try (InputStream in = con.getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);     // …and the JSON is still a String
        } finally {
            con.disconnect();
        }
    }
}
// @end
