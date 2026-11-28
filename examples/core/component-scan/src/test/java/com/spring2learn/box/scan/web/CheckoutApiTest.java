package com.spring2learn.box.scan.web;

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
class CheckoutApiTest {
    @Autowired
    MockMvc mvc;

    @Test
    void paysWithTheDefaultMethod() throws Exception {
        mvc.perform(post("/api/checkout").param("athlete", "Ana").param("amount", "79.00"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.receipt").value("card:Ana:79.00"));
    }

    @Test
    void paysWithAMethodPickedByBeanName() throws Exception {
        mvc.perform(post("/api/checkout").param("athlete", "Leo").param("method", "bizum").param("amount", "15"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.receipt").value("bizum:Leo:15"));
    }

    @Test
    void rejectsStrangers() throws Exception {
        mvc.perform(post("/api/checkout").param("athlete", "Zoe").param("amount", "15"))
            .andExpect(status().isBadRequest());
    }
}
