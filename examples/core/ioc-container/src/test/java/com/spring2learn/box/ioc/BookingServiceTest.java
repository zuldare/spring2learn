package com.spring2learn.box.ioc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class BookingServiceTest {

    // @step:plain-test
    @Test
    void booksWithFakesAndNoSpringAtAll() {
        List<String> sent = new ArrayList<>();
        SpotRepository oneSpotLeft = wod -> 0;          // a fake: the last spot
        Notifier recorder = (athlete, msg) -> sent.add(athlete);

        BookingService service = new BookingService(oneSpotLeft, recorder);

        assertThat(service.book("Ana", "Fran").spotsLeft()).isZero();
        assertThat(sent).containsExactly("Ana");
    }
    // @end

    @Test
    void aFullClassThrowsAndSendsNothing() {
        List<String> sent = new ArrayList<>();
        BookingService service = new BookingService(wod -> -1, (a, m) -> sent.add(a));

        assertThatThrownBy(() -> service.book("Ana", "Fran")).isInstanceOf(ClassFullException.class);
        assertThat(sent).isEmpty();
    }
}
