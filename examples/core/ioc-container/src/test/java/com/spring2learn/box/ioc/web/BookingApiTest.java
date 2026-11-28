package com.spring2learn.box.ioc.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class BookingApiTest {
    @Autowired
    MockMvc mvc;

    @Test
    void booksASpot() throws Exception {
        mvc.perform(post("/api/bookings").param("athlete", "Ana").param("wod", "Murph"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.athlete").value("Ana"))
            .andExpect(jsonPath("$.spotsLeft").value(11));
    }
}
