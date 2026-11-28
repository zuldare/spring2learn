package com.spring2learn.box.jpa;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import(AthleteService.class)
class DirtyCheckingTest {
    @Autowired AthleteService service;
    @Autowired AthleteRepository athletes;
    @Autowired TestEntityManager em;

    @Test
    void aManagedEntityIsSavedWithoutCallingSave() {
        long id = athletes.findByName("Leo").orElseThrow().getId();

        service.rename(id, "Leonardo");
        em.flush();   // push pending changes to the database…
        em.clear();   // …and forget the cached entities, to really read from the database

        assertThat(athletes.findById(id)).map(Athlete::getName).contains("Leonardo");
    }
}
