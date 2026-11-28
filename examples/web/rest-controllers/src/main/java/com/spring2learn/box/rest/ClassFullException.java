package com.spring2learn.box.rest;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

// @step:status-exception
@ResponseStatus(HttpStatus.CONFLICT) // thrown from a handler → 409, no handler code needed
public class ClassFullException extends RuntimeException {
    public ClassFullException(String wod) {
        super(wod + " is full");
    }
}
// @end
