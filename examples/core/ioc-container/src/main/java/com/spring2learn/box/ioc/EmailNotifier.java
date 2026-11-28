package com.spring2learn.box.ioc;

import java.util.ArrayList;
import java.util.List;

/** Pretends to send e-mails: keeps them in memory so the demo and the tests can read them. */
public class EmailNotifier implements Notifier {
    private final List<String> outbox = new ArrayList<>();

    @Override
    public void send(String athlete, String message) {
        outbox.add(athlete + ": " + message);
    }

    public List<String> outbox() {
        return List.copyOf(outbox);
    }
}
