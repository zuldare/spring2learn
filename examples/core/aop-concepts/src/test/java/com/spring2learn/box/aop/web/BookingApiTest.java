package com.spring2learn.box.aop.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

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
    void theBookingIsAudited() throws Exception {
        mvc.perform(post("/api/bookings").param("athlete", "Ana").param("wod", "Fran"));
        mvc.perform(get("/api/audit")).andExpect(jsonPath("$[-1:]").value("BookingService.book[Ana, Fran]"));
    }
}
