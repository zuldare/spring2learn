package com.spring2learn.box.boottest;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.boot.test.json.JacksonTester;

// @step:json-slice
@JsonTest                                   // only JSON: the ObjectMapper/JsonMapper as configured by Boot
class MembershipJsonTest {
    @Autowired
    JacksonTester<Membership> json;

    @Test
    void datesAreWrittenAsIsoStrings() throws Exception {
        var membership = new Membership("Ana", "monthly", LocalDate.of(2026, 12, 28));

        assertThat(json.write(membership)).extractingJsonPathStringValue("$.validUntil").isEqualTo("2026-12-28");
        assertThat(json.parseObject("""
            {"athlete": "Ana", "plan": "monthly", "validUntil": "2026-12-28"}""")).isEqualTo(membership);
    }
}
// @end
