package com.spring2learn.box.boottest;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

// @step:full-context
@SpringBootTest                 // the whole application context (finds @SpringBootApplication)…
@AutoConfigureMockMvc           // …plus MockMvc: no real server (webEnvironment = MOCK, the default)
class MockMvcFullContextTest {
    @Autowired
    MockMvc mvc;

    @MockitoBean                // replaces ONLY the bank gateway; the service and controller are real
    PaymentGateway payments;

    @Test
    void renewsThroughTheRealServiceWithAMockedBank() throws Exception {
        given(payments.charge(eq("Ana"), any())).willReturn(true);

        mvc.perform(post("/api/memberships/Ana/renew"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.plan").value("monthly"));
    }
}
// @end
