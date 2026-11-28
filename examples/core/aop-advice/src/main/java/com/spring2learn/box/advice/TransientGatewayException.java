package com.spring2learn.box.advice;

public class TransientGatewayException extends RuntimeException {
    public TransientGatewayException() {
        super("payment gateway timed out");
    }
}
