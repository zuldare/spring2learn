package com.spring2learn.box.propagation;

public class ClassFullException extends RuntimeException {
    public ClassFullException() {
        super("the class is full");
    }
}
