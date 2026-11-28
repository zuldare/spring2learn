package com.spring2learn.box.mvc.web;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.spring2learn.box.mvc.ScheduleService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ScheduleController.class)   // only the web layer for this controller
@Import(ScheduleService.class)
class ScheduleControllerTest {
    @Autowired
    MockMvc mvc;

    // @step:view
    @Test
    void returnsAViewWithAModel() throws Exception {
        mvc.perform(get("/schedule").param("day", "mon"))
            .andExpect(status().isOk())
            .andExpect(view().name("schedule"))                          // the logical name
            .andExpect(model().attribute("classes", hasSize(2)))         // what the view receives
            .andExpect(content().string(org.hamcrest.Matchers.containsString("07:00 Fran (Marta)")));
    }
    // @end

    @Test
    void bindsPathVariablesParamsAndHeaders() throws Exception {
        mvc.perform(get("/schedule/classes/2").header("X-Box", "Sur"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.wod").value("Murph"));
        mvc.perform(get("/schedule/classes/2").param("coach", "Marta"))
            .andExpect(status().isNotFound());
    }

    // @step:errors
    @Test
    void bindingProblemsAre400s() throws Exception {
        mvc.perform(get("/schedule/week"))                       // required @RequestParam missing
            .andExpect(status().isBadRequest());
        mvc.perform(get("/schedule/classes/two"))                // "two" can't become a long
            .andExpect(status().isBadRequest());
        mvc.perform(get("/schedule/classes/99"))                 // ResponseStatusException
            .andExpect(status().isNotFound());
        mvc.perform(get("/schedule/week").param("weekNumber", "48"))
            .andExpect(redirectedUrl("/schedule?day=mon"));
    }
    // @end
}
