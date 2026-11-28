package com.spring2learn.box.ioc;

public class ClassFullException extends RuntimeException {
    public ClassFullException(String wod) {
        super("class is full: " + wod);
    }
}
