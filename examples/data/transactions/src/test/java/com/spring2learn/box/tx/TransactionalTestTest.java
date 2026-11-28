package com.spring2learn.box.tx;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.transaction.annotation.Transactional;

// @step:test-rollback
@SpringBootTest
@Transactional // every test method runs in a transaction that is ROLLED BACK at the end
class TransactionalTestTest {
    @Autowired JdbcTemplate jdbc;

    @Test
    void changesAreRolledBackAfterTheTest() {
        jdbc.update("INSERT INTO wallet (athlete, balance) VALUES ('Zoe', 10)");

        assertThat(TestTransaction.isActive()).isTrue();
        assertThat(TestTransaction.isFlaggedForRollback()).isTrue(); // @Commit or @Rollback(false) to keep it
    }
}
// @end
