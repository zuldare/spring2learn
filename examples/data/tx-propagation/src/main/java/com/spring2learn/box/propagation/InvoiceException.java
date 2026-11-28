package com.spring2learn.box.propagation;

public class InvoiceException extends Exception {
    public InvoiceException() {
        super("invoice could not be printed");
    }
}
