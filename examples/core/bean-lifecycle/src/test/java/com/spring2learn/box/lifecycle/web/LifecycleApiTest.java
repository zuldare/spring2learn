package com.spring2learn.box.lifecycle.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class LifecycleApiTest {
    @Autowired
    MockMvc mvc;

    @Test
    void theDoorIsOpenWithTheCapacityFromThePostProcessor() throws Exception {
        mvc.perform(get("/api/lifecycle"))
            .andExpect(jsonPath("$.open").value(true))
            .andExpect(jsonPath("$.capacity").value(20));
    }
}
