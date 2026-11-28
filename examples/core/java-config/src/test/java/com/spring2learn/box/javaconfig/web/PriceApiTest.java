package com.spring2learn.box.javaconfig.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class PriceApiTest {
    @Autowired
    MockMvc mvc;

    @Test
    void listsThePrices() throws Exception {
        mvc.perform(get("/api/prices"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.monthly").value(79.00))
            .andExpect(jsonPath("$['drop-in']").value(15.00));
    }
}
