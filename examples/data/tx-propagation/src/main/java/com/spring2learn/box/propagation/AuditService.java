package com.spring2learn.box.propagation;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {
    private final JdbcTemplate jdbc;

    public AuditService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // @step:required
    @Transactional // propagation = REQUIRED (the default): join the caller's transaction if there is one
    public void logRequired(String message) {
        jdbc.update("INSERT INTO audit (message) VALUES (?)", message);
    }
    // @end

    // @step:requires-new
    @Transactional(propagation = Propagation.REQUIRES_NEW) // suspend the caller's, run in a NEW one
    public void logRequiresNew(String message) {
        jdbc.update("INSERT INTO audit (message) VALUES (?)", message);
    }                                                       // commits here, whatever the caller does later
    // @end
}
