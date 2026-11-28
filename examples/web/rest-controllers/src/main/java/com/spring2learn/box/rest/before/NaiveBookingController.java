package com.spring2learn.box.rest.before;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

// @step:naive
/** Before: always 200, errors hidden inside the body, verbs in the URL. */
@RestController
public class NaiveBookingController {
    @GetMapping("/legacy/getBooking/{id}")                       // a verb in the URL
    public Map<String, Object> get(@PathVariable long id) {
        if (id != 1) {
            return Map.of("ok", false, "error", "not found");    // a 200 that is really a 404
        }
        return Map.of("ok", true, "athlete", "Ana");
    }
}
// @end
