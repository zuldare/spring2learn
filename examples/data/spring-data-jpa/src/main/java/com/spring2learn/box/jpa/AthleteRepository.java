package com.spring2learn.box.jpa;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// @step:repository
public interface AthleteRepository extends JpaRepository<Athlete, Long> { // entity type, id type
    // save, findById, findAll, count, deleteById, existsById… come for free
    // @end

    // @step:derived
    Optional<Athlete> findByName(String name);                       // where name = ?

    List<Athlete> findByDivisionOrderByNameAsc(String division);     // where division = ? order by name

    long countByDivision(String division);

    boolean existsByNameIgnoreCase(String name);

    List<Athlete> findByNameContainingIgnoreCase(String fragment);  // like %fragment%
    // @end

    // @step:query
    @Query("select a from Athlete a where size(a.results) >= :min")  // JPQL: entities and fields
    List<Athlete> regulars(@Param("min") int min);

    @Query(value = "SELECT * FROM athlete WHERE division = ?1", nativeQuery = true) // plain SQL
    List<Athlete> nativeByDivision(String division);

    @Modifying                                                         // an UPDATE/DELETE, not a select
    @Query("update Athlete a set a.division = :to where a.division = :from")
    int moveAll(@Param("from") String from, @Param("to") String to);
    // @end

    Page<Athlete> findByDivision(String division, Pageable pageable);
}
