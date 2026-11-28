package com.spring2learn.box.actuator;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ActuatorTest {
    @Autowired MockMvc mvc;
    @Autowired Equipment equipment;

    @AfterEach
    void repairRowers() {
        equipment.setWorkingRowers(6);
    }

    // @step:health-test
    @Test
    void healthAggregatesEveryIndicator() throws Exception {
        mvc.perform(get("/actuator/health"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"))
            .andExpect(jsonPath("$.components.equipment.details.workingRowers").value(6));

        equipment.setWorkingRowers(1);
        mvc.perform(get("/actuator/health"))
            .andExpect(status().isServiceUnavailable())                // DOWN → 503 for load balancers
            .andExpect(jsonPath("$.status").value("DOWN"));
    }
    // @end

    // @step:exposure-test
    @Test
    void onlyExposedEndpointsAreReachable() throws Exception {
        mvc.perform(get("/actuator")).andExpect(jsonPath("$._links.health").exists()); // discovery page
        mvc.perform(get("/actuator/beans")).andExpect(status().isNotFound());          // exists, not exposed
        mvc.perform(get("/actuator/info"))
            .andExpect(jsonPath("$.app.name").value("spring2learn box"))              // info.* properties
            .andExpect(jsonPath("$.box.openFrom").value("06:00"));                    // InfoContributor
    }
    // @end

    // @step:metrics-test
    @Test
    void customMetricsShowUpUnderMetrics() throws Exception {
        mvc.perform(post("/api/bookings").param("athlete", "Ana").param("wod", "Fran"));
        mvc.perform(post("/api/bookings").param("athlete", "Leo").param("wod", "Fran"));

        mvc.perform(get("/actuator/metrics/box.bookings").param("tag", "wod:Fran"))   // drill down by tag
            .andExpect(jsonPath("$.measurements[0].statistic").value("COUNT"))
            .andExpect(jsonPath("$.measurements[0].value").value(2.0));
        mvc.perform(get("/actuator/metrics/jvm.memory.used")).andExpect(status().isOk()); // built-in metrics
    }
    // @end

    @Test
    void theCustomEndpointReadsAndWrites() throws Exception {
        mvc.perform(post("/actuator/boxstatus").contentType(MediaType.APPLICATION_JSON).content("{\"rowers\": 4}"))
            .andExpect(status().isNoContent());
        mvc.perform(get("/actuator/boxstatus")).andExpect(jsonPath("$.workingRowers").value(4));
    }
}
