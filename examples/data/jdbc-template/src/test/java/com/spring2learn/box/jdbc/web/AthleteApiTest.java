package com.spring2learn.box.jdbc.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
class AthleteApiTest {
    @Autowired
    MockMvc mvc;

    @Test
    void readsAndRejectsDuplicates() throws Exception {
        mvc.perform(get("/api/athletes").param("division", "RX"))
            .andExpect(jsonPath("$[0].name").value("Ana"));
        mvc.perform(get("/api/fran")).andExpect(jsonPath("$.Ana").value(231));
        mvc.perform(post("/api/athletes").param("name", "Leo").param("division", "RX"))
            .andExpect(status().isConflict());
    }
}
