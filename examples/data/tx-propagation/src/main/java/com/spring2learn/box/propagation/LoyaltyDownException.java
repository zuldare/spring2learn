package com.spring2learn.box.propagation;

public class LoyaltyDownException extends RuntimeException {
    public LoyaltyDownException() {
        super("loyalty service is down");
    }
}
