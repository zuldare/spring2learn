package com.spring2learn.box.ioc.before;

import com.spring2learn.box.ioc.Booking;
import com.spring2learn.box.ioc.ClassFullException;
import com.spring2learn.box.ioc.EmailNotifier;
import com.spring2learn.box.ioc.InMemorySpotRepository;

// @step:newing
/** Before: the service builds its own collaborators, so nobody can swap them. */
public class NewingBookingService {
    private final InMemorySpotRepository spots = new InMemorySpotRepository(12);
    private final EmailNotifier notifier = new EmailNotifier();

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
