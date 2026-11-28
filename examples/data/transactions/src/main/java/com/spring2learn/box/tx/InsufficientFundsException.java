package com.spring2learn.box.tx;

public class InsufficientFundsException extends RuntimeException {
    public InsufficientFundsException(String athlete) {
        super("not enough money in " + athlete + "'s wallet");
    }
}
