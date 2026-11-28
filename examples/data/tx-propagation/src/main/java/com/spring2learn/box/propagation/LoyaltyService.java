package com.spring2learn.box.propagation;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LoyaltyService {
    private final JdbcTemplate jdbc;

    public LoyaltyService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional // REQUIRED
    public void addPoints(String athlete) {
        jdbc.update("MERGE INTO points KEY (athlete) VALUES (?, 10)", athlete);
        throw new LoyaltyDownException();   // marks the SHARED transaction rollback-only
    }

    // @step:nested
    @Transactional(propagation = Propagation.NESTED) // a savepoint inside the caller's transaction
    public void addPointsNested(String athlete) {
        jdbc.update("MERGE INTO points KEY (athlete) VALUES (?, 10)", athlete);
        throw new LoyaltyDownException();   // rolls back to the savepoint only
    }
    // @end
}
