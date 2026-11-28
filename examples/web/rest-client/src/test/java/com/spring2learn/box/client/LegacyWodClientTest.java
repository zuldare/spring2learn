package com.spring2learn.box.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withCreatedEntity;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.net.URI;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.restclient.test.autoconfigure.RestClientTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;

@RestClientTest(LegacyWodClient.class)
@TestPropertySource(properties = "whiteboard.url=http://whiteboard")
class LegacyWodClientTest {   // with rootUri(...), expectations use the relative path
    @Autowired LegacyWodClient client;
    @Autowired MockRestServiceServer server;

    static final String FRAN = """
        {"name": "Fran", "type": "for time", "minutes": 10}""";

    @Test
    void getForObjectAndGetForEntity() {
        server.expect(requestTo("/wods/today")).andRespond(withSuccess(FRAN, MediaType.APPLICATION_JSON));
        server.expect(requestTo("/wods/today")).andRespond(withSuccess(FRAN, MediaType.APPLICATION_JSON));

        assertThat(client.today().name()).isEqualTo("Fran");
        assertThat(client.todayWithHeaders().getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void postForLocationPutAndDelete() {
        server.expect(requestTo("/wods")).andExpect(method(HttpMethod.POST))
            .andRespond(withCreatedEntity(URI.create("http://whiteboard/wods/Murph")));
        server.expect(requestTo("/wods/Murph")).andExpect(method(HttpMethod.PUT))
            .andRespond(withNoContent());
        server.expect(requestTo("/wods/Murph")).andExpect(method(HttpMethod.DELETE))
            .andRespond(withNoContent());

        assertThat(client.publish(new Wod("Murph", "for time", 60))).hasPath("/wods/Murph");
        client.rename("Murph", new Wod("Murph", "hero", 60));
        client.remove("Murph");
        server.verify();
    }

    // @step:errors
    @Test
    void errorStatusesBecomeExceptions() {
        server.expect(requestTo("/wods/Nope")).andRespond(withResourceNotFound());
        server.expect(requestTo("/wods/Boom")).andRespond(withServerError());

        assertThatThrownBy(() -> client.byName("Nope"))
            .isInstanceOf(HttpClientErrorException.NotFound.class);    // 4xx → HttpClientErrorException
        assertThatThrownBy(() -> client.byName("Boom"))
            .isInstanceOf(HttpServerErrorException.class);             // 5xx → HttpServerErrorException
    }
    // @end
}
