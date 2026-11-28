package com.spring2learn.box.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withCreatedEntity;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.net.URI;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.restclient.test.autoconfigure.RestClientTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.client.MockRestServiceServer;

// @step:mock-server
@RestClientTest(WodClient.class)            // slice: the client, Jackson and a MockRestServiceServer
@TestPropertySource(properties = "whiteboard.url=http://whiteboard")
class WodClientTest {
    @Autowired WodClient client;
    @Autowired MockRestServiceServer server; // answers instead of the real whiteboard

    @Test
    void readsTheWodOfTheDay() {
        server.expect(requestTo("http://whiteboard/wods/today"))
            .andRespond(withSuccess("""
                {"name": "Fran", "type": "for time", "minutes": 10}""", MediaType.APPLICATION_JSON));

        assertThat(client.today()).isEqualTo(new Wod("Fran", "for time", 10));
        server.verify();                     // every expected request was made
    }
    // @end

    @Test
    void readsAGenericList() {
        server.expect(requestTo("http://whiteboard/wods"))
            .andRespond(withSuccess("""
                [{"name": "Fran", "type": "for time", "minutes": 10},
                 {"name": "Cindy", "type": "amrap", "minutes": 20}]""", MediaType.APPLICATION_JSON));

        assertThat(client.history()).extracting(Wod::name).containsExactly("Fran", "Cindy");
    }

    @Test
    void postsJsonAndReadsTheLocation() {
        server.expect(requestTo("http://whiteboard/wods"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(content().json("""
                {"name": "Murph", "type": "for time", "minutes": 60}"""))
            .andRespond(withCreatedEntity(URI.create("http://whiteboard/wods/Murph")));

        assertThat(client.publish(new Wod("Murph", "for time", 60))).hasPath("/wods/Murph");
    }

    @Test
    void mapsA404ToOurOwnException() {
        server.expect(requestTo("http://whiteboard/wods/Nope")).andRespond(withResourceNotFound());

        assertThatThrownBy(() -> client.byName("Nope")).isInstanceOf(WodNotFoundException.class);
    }
}
