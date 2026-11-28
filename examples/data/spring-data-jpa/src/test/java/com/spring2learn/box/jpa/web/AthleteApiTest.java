package com.spring2learn.box.jpa.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class AthleteApiTest {
    @Autowired
    MockMvc mvc;

    @Test
    void listsAndPodium() throws Exception {
        mvc.perform(get("/api/athletes").param("division", "RX")).andExpect(jsonPath("$[0]").value("Ana"));
        mvc.perform(get("/api/podium")).andExpect(jsonPath("$[0].seconds").value(231));
    }
}
