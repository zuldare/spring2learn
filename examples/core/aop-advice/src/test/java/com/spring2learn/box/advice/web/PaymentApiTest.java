package com.spring2learn.box.advice.web;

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
class PaymentApiTest {
    @Autowired
    MockMvc mvc;

    @Test
    void paysDeclinesAndValidates() throws Exception {
        mvc.perform(post("/api/payments").param("athlete", "Ana").param("amount", "79"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.receipt").value("receipt:Ana:79"));
        mvc.perform(post("/api/payments").param("athlete", "Zoe").param("amount", "79"))
            .andExpect(status().isPaymentRequired());
        mvc.perform(post("/api/payments").param("athlete", "Ana").param("amount", "-5"))
            .andExpect(status().isBadRequest());
    }
}
