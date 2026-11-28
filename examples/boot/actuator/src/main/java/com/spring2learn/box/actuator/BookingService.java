package com.spring2learn.box.actuator;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Service;

// @step:metrics
@Service
public class BookingService {
    private final MeterRegistry registry;   // Micrometer: the metrics facade
    private final Timer bookingTime;

    public BookingService(MeterRegistry registry) {
        this.registry = registry;
        this.bookingTime = Timer.builder("box.booking.time").register(registry);
    }

    public String book(String athlete, String wod) {
        return bookingTime.record(() -> {
            Counter.builder("box.bookings").tag("wod", wod)  // one counter per tag value
                .register(registry).increment();
            return athlete + " → " + wod;
        });
    }
}
// @end
