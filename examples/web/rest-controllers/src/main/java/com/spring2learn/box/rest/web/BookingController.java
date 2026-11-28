package com.spring2learn.box.rest.web;

import com.spring2learn.box.rest.Booking;
import com.spring2learn.box.rest.BookingNotFoundException;
import com.spring2learn.box.rest.BookingRequest;
import com.spring2learn.box.rest.BookingStore;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.Collection;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

// @step:resource
@RestController                                  // @Controller + @ResponseBody on every method
@RequestMapping(path = "/api/bookings", produces = MediaType.APPLICATION_JSON_VALUE)
public class BookingController {
    private final BookingStore store;

    public BookingController(BookingStore store) {
        this.store = store;
    }

    @GetMapping("/{id}")                         // GET /api/bookings/7 → one resource
    public Booking one(@PathVariable long id) {
        return store.find(id).orElseThrow(() -> new BookingNotFoundException(id));
    }

    @GetMapping                                  // GET /api/bookings → the collection
    public Collection<Booking> all() {
        return store.all();
    }
    // @end

    // @step:create
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Booking> create(@Valid @RequestBody BookingRequest request) { // JSON → record
        Booking created = store.add(request.athlete(), request.wod());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);  // 201 + Location header + body
    }
    // @end

    // @step:update-delete
    @PutMapping(path = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Booking replace(@PathVariable long id, @Valid @RequestBody BookingRequest request) {
        return store.replace(id, request.athlete(), request.wod());  // idempotent: same result every time
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)                          // 204, empty body
    public void cancel(@PathVariable long id) {
        store.remove(id);
    }
    // @end
}
