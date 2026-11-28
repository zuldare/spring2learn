package com.spring2learn.box.rest;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Component;

@Component
public class BookingStore {
    static final int CAPACITY = 2;
    private final Map<Long, Booking> bookings = new ConcurrentHashMap<>();
    private final AtomicLong ids = new AtomicLong();

    public Booking add(String athlete, String wod) {
        if (bookings.values().stream().filter(b -> b.wod().equals(wod)).count() >= CAPACITY) {
            throw new ClassFullException(wod);
        }
        long id = ids.incrementAndGet();
        Booking booking = new Booking(id, athlete, wod);
        bookings.put(id, booking);
        return booking;
    }

    public Optional<Booking> find(long id) {
        return Optional.ofNullable(bookings.get(id));
    }

    public Collection<Booking> all() {
        return bookings.values();
    }

    public Booking replace(long id, String athlete, String wod) {
        if (!bookings.containsKey(id)) throw new BookingNotFoundException(id);
        Booking booking = new Booking(id, athlete, wod);
        bookings.put(id, booking);
        return booking;
    }

    public void remove(long id) {
        if (bookings.remove(id) == null) throw new BookingNotFoundException(id);
    }
}
