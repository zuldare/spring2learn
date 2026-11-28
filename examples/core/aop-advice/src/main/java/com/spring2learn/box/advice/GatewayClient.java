package com.spring2learn.box.advice;

import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.stereotype.Component;

/** A flaky payment gateway: the first two calls of every three time out. */
@Component
public class GatewayClient {
    private final AtomicInteger calls = new AtomicInteger();

    public String send(String payload) {
        if (calls.incrementAndGet() % 3 != 0) {
            throw new TransientGatewayException();
        }
        return "ok:" + payload;
    }

    public int calls() {
        return calls.get();
    }
}
