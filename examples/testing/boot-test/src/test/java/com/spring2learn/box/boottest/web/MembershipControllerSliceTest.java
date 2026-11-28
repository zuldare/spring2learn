package com.spring2learn.box.boottest.web;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.spring2learn.box.boottest.Membership;
import com.spring2learn.box.boottest.MembershipService;
import com.spring2learn.box.boottest.PaymentDeclinedException;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

// @step:web-slice
@WebMvcTest(MembershipController.class)   // only the web layer: this controller, advice, Jackson, MockMvc
class MembershipControllerSliceTest {
    @Autowired
    MockMvc mvc;

    @MockitoBean                           // a Mockito mock REGISTERED AS A BEAN in the test context
    MembershipService memberships;

    @Test
    void returnsTheMembership() throws Exception {
        given(memberships.find("Ana"))
            .willReturn(Optional.of(new Membership("Ana", "monthly", LocalDate.of(2026, 12, 28))));

        mvc.perform(get("/api/memberships/Ana"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.validUntil").value("2026-12-28"));
    }
    // @end

    @Test
    void unknownAthleteIs404() throws Exception {
        given(memberships.find("Zoe")).willReturn(Optional.empty());

        mvc.perform(get("/api/memberships/Zoe")).andExpect(status().isNotFound());
    }

    @Test
    void aDeclinedPaymentIs402() throws Exception {
        given(memberships.renew("Leo")).willThrow(new PaymentDeclinedException("Leo"));

        mvc.perform(post("/api/memberships/Leo/renew")).andExpect(status().isPaymentRequired());
        verify(memberships).renew("Leo");
    }
}
