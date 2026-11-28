package com.spring2learn.box.advice;

public class CardDeclinedException extends RuntimeException {
    public CardDeclinedException(String athlete) {
        super("card declined for " + athlete);
    }
}
