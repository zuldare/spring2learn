package com.spring2learn.box.tx;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest
class ProgrammaticRenewalTest {
    @Autowired ProgrammaticRenewalService service;
    @Autowired MembershipRepository memberships;
    @Autowired JdbcTemplate jdbc;

    @Test
    void setRollbackOnlyUndoesTheWorkWithoutAnException() {
        jdbc.update("UPDATE membership SET months = 0 WHERE athlete = 'Leo'");
        assertThat(service.tryRenew("Leo", 1, new BigDecimal("79.00"))).isFalse();
        assertThat(memberships.months("Leo")).isZero();
    }
}
