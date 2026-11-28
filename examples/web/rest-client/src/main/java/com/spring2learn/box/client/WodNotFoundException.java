package com.spring2learn.box.client;

public class WodNotFoundException extends RuntimeException {
    public WodNotFoundException(String name) {
        super("no WOD called " + name);
    }
}
