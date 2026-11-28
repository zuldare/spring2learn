package com.spring2learn.box.boottest;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

// @step:real-server
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT) // a real Tomcat, free port
@AutoConfigureTestRestTemplate
@Import(RealServerTest.FakeBank.class)
class RealServerTest {
    @LocalServerPort int port;               // the port that was picked
    @Autowired TestRestTemplate http;        // already points at http://localhost:{port}

    @TestConfiguration                      // extra beans for this test only, not picked up by scanning
    static class FakeBank {
        @Bean @Primary                      // wins over BankPaymentGateway
        PaymentGateway alwaysApproves() {
            return (athlete, amount) -> amount.compareTo(new BigDecimal("100")) < 0;
        }
    }

    @Test
    void aRealHttpRoundTrip() {
        ResponseEntity<String> renewed = http.postForEntity("/api/memberships/Leo/renew", null, String.class);
        ResponseEntity<String> missing = http.getForEntity("/api/memberships/Nobody", String.class);

        assertThat(port).isPositive();
        assertThat(renewed.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(missing.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }
}
// @end
