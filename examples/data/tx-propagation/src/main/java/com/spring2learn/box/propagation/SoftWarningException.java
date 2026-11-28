package com.spring2learn.box.propagation;

public class SoftWarningException extends RuntimeException {
    public SoftWarningException() {
        super("waiver not signed yet");
    }
}
