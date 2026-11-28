package com.spring2learn.box.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class AuthenticationTest {
    @Autowired
    MockMvc mvc;

    // @step:request
    @Test
    void basicAuthenticationThroughTheFilterChain() throws Exception {
        mvc.perform(get("/api/public/timetable"))
            .andExpect(status().isOk());                                  // permitAll: no login
        mvc.perform(get("/api/me"))
            .andExpect(status().isUnauthorized());                        // 401: who are you?
        mvc.perform(get("/api/me").with(httpBasic("marta", "wrong")))
            .andExpect(status().isUnauthorized());                        // bad credentials: 401 too
        mvc.perform(get("/api/me").with(httpBasic("marta", "wod123")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("marta"))
            .andExpect(jsonPath("$.authorities[0]").value("ROLE_COACH"))  // roles("COACH") → ROLE_COACH
            .andExpect(jsonPath("$.sameObject").value(true));
    }
    // @end

    // @step:with-mock-user
    @Test
    @WithMockUser(username = "ana", roles = "ATHLETE")  // skips authentication: a ready-made SecurityContext
    void withMockUserFakesAnAuthenticatedUser() throws Exception {
        mvc.perform(get("/api/me"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.authorities[0]").value("ROLE_ATHLETE"));
    }
    // @end
}
