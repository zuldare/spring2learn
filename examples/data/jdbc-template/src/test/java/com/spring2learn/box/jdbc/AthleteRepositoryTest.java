package com.spring2learn.box.jdbc;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;

@JdbcTest                       // only the JDBC slice: DataSource (embedded H2), JdbcTemplate, schema.sql + data.sql
@Import(AthleteRepository.class)
class AthleteRepositoryTest {   // each test runs in a transaction that is rolled back
    @Autowired
    AthleteRepository athletes;

    @Test
    void singleValuesAndMappedRows() {
        assertThat(athletes.count()).isEqualTo(3);
        assertThat(athletes.divisionOf("Marta")).contains("SCALED");
        assertThat(athletes.divisionOf("Nobody")).isEmpty();
        assertThat(athletes.findByDivision("RX")).extracting(Athlete::name).containsExactly("Ana", "Leo");
        assertThat(athletes.rawRows().getFirst()).containsEntry("NAME", "Ana"); // H2 upper-cases column labels
    }

    @Test
    void updatesReturnRowCountsAndKeys() {
        long id = athletes.add("Iván", "SCALED");
        assertThat(athletes.findById(id)).map(Athlete::name).contains("Iván");
        assertThat(athletes.promoteAll("SCALED", "RX")).isEqualTo(2);       // Marta and Iván
    }

    @Test
    void extractorAndCallbackHandler() {
        assertThat(athletes.bestTimes("Fran")).containsExactly(
            org.assertj.core.api.Assertions.entry("Ana", 231),
            org.assertj.core.api.Assertions.entry("Leo", 262),
            org.assertj.core.api.Assertions.entry("Marta", 410));
        StringWriter csv = new StringWriter();
        athletes.exportCsv(new PrintWriter(csv, true));
        assertThat(csv.toString().lines()).containsExactly("Ana;RX", "Leo;RX", "Marta;SCALED");
    }

    @Test
    void namedParametersExpandLists() {
        assertThat(athletes.findByNames(List.of("Marta", "Ana"))).extracting(Athlete::name)
            .containsExactly("Ana", "Marta");
    }
}
