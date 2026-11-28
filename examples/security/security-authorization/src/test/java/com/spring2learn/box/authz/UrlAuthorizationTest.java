package com.spring2learn.box.authz;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class UrlAuthorizationTest {
    @Autowired
    MockMvc mvc;

    // @step:url-test
    @Test
    void rolesPerUrlAndMethod() throws Exception {
        mvc.perform(get("/api/public/wods/today")).andExpect(status().isOk());              // permitAll
        mvc.perform(get("/api/wods")).andExpect(status().isUnauthorized());                 // 401: anonymous
        mvc.perform(get("/api/wods").with(httpBasic("ana", "fran321"))).andExpect(status().isOk());
        mvc.perform(post("/api/wods").param("name", "Cindy").with(httpBasic("ana", "fran321")).with(csrf()))
            .andExpect(status().isForbidden());                                             // 403: not a COACH
        mvc.perform(post("/api/wods").param("name", "Cindy").with(httpBasic("marta", "wod123")).with(csrf()))
            .andExpect(status().isOk());
        mvc.perform(delete("/api/wods/Cindy").with(httpBasic("marta", "wod123")).with(csrf()))
            .andExpect(status().isForbidden());                                             // DELETE needs ADMIN
        mvc.perform(delete("/api/wods/Cindy").with(httpBasic("root", "admin1")).with(csrf()))
            .andExpect(status().isOk());
    }
    // @end

    // @step:csrf-test
    @Test
    @WithMockUser(roles = "COACH")
    void csrfProtectsStateChangingRequests() throws Exception {
        mvc.perform(post("/api/wods").param("name", "Cindy"))
            .andExpect(status().isForbidden());                     // no CSRF token: rejected
        mvc.perform(post("/api/wods").param("name", "Cindy").with(csrf()))
            .andExpect(status().isOk());                            // valid token
        mvc.perform(get("/api/wods")).andExpect(status().isOk());   // GET is never checked
    }
    // @end

    @Test
    @WithMockUser(roles = "ADMIN")
    void hasAuthorityWithThePrefixEqualsHasRole() throws Exception {
        mvc.perform(get("/api/admin/stats")).andExpect(status().isForbidden()); // URL ok, but countAll() needs ROLE_COACH
    }

    @Test
    @WithMockUser(roles = {"ADMIN", "COACH"})
    void adminAndCoachSeeTheStats() throws Exception {
        mvc.perform(get("/api/admin/stats")).andExpect(status().isOk());
    }
}
