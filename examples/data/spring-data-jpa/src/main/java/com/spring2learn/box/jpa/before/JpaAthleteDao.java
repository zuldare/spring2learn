package com.spring2learn.box.jpa.before;

import com.spring2learn.box.jpa.Athlete;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Optional;

// @step:dao
/** Before: one hand-written method per query, all of them alike. */
public class JpaAthleteDao {
    private final EntityManager em;

    public JpaAthleteDao(EntityManager em) {
        this.em = em;
    }

    public Optional<Athlete> findById(long id) {
        return Optional.ofNullable(em.find(Athlete.class, id));
    }

    public List<Athlete> findByDivision(String division) {
        return em.createQuery("select a from Athlete a where a.division = :d order by a.name", Athlete.class)
            .setParameter("d", division)
            .getResultList();
    }

    public Athlete save(Athlete athlete) {
        em.persist(athlete);
        return athlete;
    }
    // … count, delete, exists, paging, sorting: by hand, for every entity
}
// @end
