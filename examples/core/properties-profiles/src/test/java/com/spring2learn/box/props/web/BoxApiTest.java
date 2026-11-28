package com.spring2learn.box.props.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("prod")
class BoxApiTest {
    @Autowired
    MockMvc mvc;

    @Test
    void readsThePropertiesFile() throws Exception {
        mvc.perform(get("/api/box"))
            .andExpect(jsonPath("$.name").value("CrossFit Norte"))
            .andExpect(jsonPath("$.capacity").value(12))
            .andExpect(jsonPath("$.plans[1]").value("ten-pack"));
    }

    @Test
    void theProdProfileSendsBySmtp() throws Exception {
        mvc.perform(post("/api/welcome").param("athlete", "Ana"))
            .andExpect(jsonPath("$.sent").value("smtp → Ana: Welcome to CrossFit Norte"));
    }
}
