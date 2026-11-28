package com.spring2learn.box.tx;

/** A CHECKED exception: by default it does NOT roll the transaction back. */
public class InvoiceException extends Exception {
    public InvoiceException(String message) {
        super(message);
    }
}
