package com.spring2learn.box.scopes.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class RequestScopeTest {
    @Autowired
    MockMvc mvc;

    @Test
    void oneTracePerRequestThroughAProxy() throws Exception {
        String one = mvc.perform(get("/api/trace")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String two = mvc.perform(get("/api/trace")).andReturn().getResponse().getContentAsString();

        String first = JsonPath.read(one, "$.first");
        assertThat((String) JsonPath.read(one, "$.second")).isEqualTo(first);        // same request: same bean
        assertThat((String) JsonPath.read(two, "$.first")).isNotEqualTo(first);      // next request: new bean
        assertThat((String) JsonPath.read(one, "$.proxy")).contains("$$SpringCGLIB$$"); // the controller holds a proxy
    }
}
