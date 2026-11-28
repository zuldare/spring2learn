package com.spring2learn.box.jpa;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Proxy;
import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.support.SimpleJpaRepository;

@DataJpaTest // JPA slice: entities, repositories, embedded H2; every test rolled back
class AthleteRepositoryTest {
    @Autowired AthleteRepository athletes;
    @Autowired WodResultRepository results;

    // @step:proxy
    @Test
    void theRepositoryIsAGeneratedProxy() {
        assertThat(Proxy.isProxyClass(athletes.getClass())).isTrue();          // a JDK proxy of the interface
        assertThat(AopUtils.getTargetClass(athletes)).isEqualTo(SimpleJpaRepository.class); // does the work
        assertThat(athletes.count()).isEqualTo(4);                              // inherited CRUD
        Athlete saved = athletes.save(new Athlete("Zoe", "RX"));
        assertThat(saved.getId()).isNotNull();
    }
    // @end

    @Test
    void derivedQueries() {
        assertThat(athletes.findByName("Ana")).isPresent();
        assertThat(athletes.findByDivisionOrderByNameAsc("SCALED")).extracting(Athlete::getName)
            .containsExactly("Iván", "Marta");
        assertThat(athletes.countByDivision("RX")).isEqualTo(2);
        assertThat(athletes.existsByNameIgnoreCase("ana")).isTrue();
        assertThat(athletes.findByNameContainingIgnoreCase("AR")).extracting(Athlete::getName).containsExactly("Marta");
        assertThat(results.findTop3ByWodOrderBySecondsAsc("Fran")).extracting(WodResult::getSeconds)
            .containsExactly(231, 262, 388);
    }

    @Test
    void annotatedQueries() {
        assertThat(athletes.regulars(2)).extracting(Athlete::getName).containsExactly("Ana");
        assertThat(athletes.nativeByDivision("SCALED")).hasSize(2);
        assertThat(athletes.moveAll("SCALED", "RX")).isEqualTo(2);
    }

    // @step:paging
    @Test
    void pagingAndSorting() {
        Page<Athlete> page = athletes.findByDivision("RX",
            PageRequest.of(0, 1, Sort.by("name").descending()));   // page 0, size 1, name desc

        assertThat(page.getContent()).extracting(Athlete::getName).containsExactly("Leo");
        assertThat(page.getTotalElements()).isEqualTo(2);          // an extra count query
        assertThat(page.getTotalPages()).isEqualTo(2);
        assertThat(athletes.findAll(Sort.by("name"))).first().extracting(Athlete::getName).isEqualTo("Ana");
    }
    // @end
}
