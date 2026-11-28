package com.spring2learn.box.jdbc;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.dao.IncorrectResultSizeDataAccessException;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.jdbc.core.JdbcTemplate;

@JdbcTest
@Import(AthleteRepository.class)
class JdbcTrapsTest {
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    AthleteRepository athletes;

    // @step:single-row
    @Test
    void queryForObjectWantsExactlyOneRow() {
        assertThatThrownBy(() -> jdbc.queryForObject(
                "SELECT name FROM athlete WHERE division = 'MASTERS'", String.class))
            .isInstanceOf(EmptyResultDataAccessException.class);           // 0 rows
        assertThatThrownBy(() -> jdbc.queryForObject(
                "SELECT name FROM athlete WHERE division = 'RX'", String.class))
            .isInstanceOf(IncorrectResultSizeDataAccessException.class);   // 2 rows
    }
    // @end

    // @step:translation
    @Test
    void sqlExceptionsBecomeDataAccessExceptions() {
        assertThatThrownBy(() -> athletes.add("Ana", "RX"))                // UNIQUE(name) violated
            .isInstanceOf(DuplicateKeyException.class)
            .isInstanceOf(DataAccessException.class);                       // unchecked, vendor-neutral
        assertThatThrownBy(() -> jdbc.queryForList("SELEC * FROM athlete"))
            .isInstanceOf(BadSqlGrammarException.class);
    }
    // @end
}
