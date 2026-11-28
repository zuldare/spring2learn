package com.spring2learn.box.rest;

public class BookingNotFoundException extends RuntimeException {
    public BookingNotFoundException(long id) {
        super("no booking " + id);
    }
}
