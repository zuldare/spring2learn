package com.spring2learn.box.ioc;

// @step:constructor-injection
public class BookingService {
    private final SpotRepository spots;
    private final Notifier notifier;

    // The dependencies come in from outside: the class no longer chooses them.
    public BookingService(SpotRepository spots, Notifier notifier) {
        this.spots = spots;
        this.notifier = notifier;
    }

    public Booking book(String athlete, String wod) {
        int left = spots.takeSpot(wod);
        if (left < 0) {
            throw new ClassFullException(wod);
        }
        notifier.send(athlete, "See you at " + wod);
        return new Booking(athlete, wod, left);
    }
}
// @end
