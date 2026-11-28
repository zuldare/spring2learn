package com.spring2learn.box.rest.web;

import static org.hamcrest.Matchers.endsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.spring2learn.box.rest.BookingStore;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(BookingController.class)     // controller + @RestControllerAdvice + Jackson + validation
@Import(BookingStore.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD) // fresh in-memory store
class BookingApiTest {
    @Autowired
    MockMvc mvc;

    static final String ANA = """
        {"athlete": "Ana", "wod": "Fran"}""";

    // @step:created-test
    @Test
    void postCreatesAResourceWith201AndLocation() throws Exception {
        mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(ANA))
            .andExpect(status().isCreated())                                   // 201
            .andExpect(header().string("Location", endsWith("/api/bookings/1")))
            .andExpect(jsonPath("$.athlete").value("Ana"));
        mvc.perform(get("/api/bookings/1")).andExpect(status().isOk());
        mvc.perform(delete("/api/bookings/1")).andExpect(status().isNoContent()); // 204
        mvc.perform(get("/api/bookings/1"))
            .andExpect(status().isNotFound())                                 // 404 from the advice
            .andExpect(jsonPath("$.detail").value("no booking 1"));
    }
    // @end

    // @step:validation-test
    @Test
    void invalidBodiesAre400WithTheFieldErrors() throws Exception {
        mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON)
                .content("{\"athlete\": \"\", \"wod\": \"Fran\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fields.athlete").exists());
    }
    // @end

    @Test
    void aFullClassIs409ThanksToResponseStatus() throws Exception {
        for (int i = 0; i < 2; i++) {
            mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(ANA));
        }
        mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(ANA))
            .andExpect(status().isConflict());
    }

    @Test
    void putReplacesTheWholeResource() throws Exception {
        mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(ANA));
        mvc.perform(put("/api/bookings/1").contentType(MediaType.APPLICATION_JSON)
                .content("{\"athlete\": \"Ana\", \"wod\": \"Murph\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.wod").value("Murph"));
    }

    // @step:negotiation
    @Test
    void contentNegotiationErrors() throws Exception {
        mvc.perform(post("/api/bookings").contentType(MediaType.TEXT_PLAIN).content("Ana, Fran"))
            .andExpect(status().isUnsupportedMediaType());      // 415: body type not in "consumes"
        mvc.perform(get("/api/bookings").accept(MediaType.APPLICATION_XML))
            .andExpect(status().isNotAcceptable());             // 406: can't produce what Accept asks
        mvc.perform(delete("/api/bookings"))
            .andExpect(status().isMethodNotAllowed());          // 405: path exists, verb doesn't
    }
    // @end

    @Test
    void theSliceLoadsOnlyTheNamedController() throws Exception {
        // not loaded by this slice: @WebMvcTest(BookingController.class) only
        mvc.perform(get("/legacy/getBooking/2")).andExpect(status().isNotFound());
    }
}
