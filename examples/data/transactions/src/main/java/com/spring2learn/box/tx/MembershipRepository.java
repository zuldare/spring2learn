package com.spring2learn.box.tx;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class MembershipRepository {
    private final JdbcTemplate jdbc;

    public MembershipRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void extend(String athlete, int months) {
        jdbc.update("UPDATE membership SET months = months + ? WHERE athlete = ?", months, athlete);
    }

    public int months(String athlete) {
        return jdbc.queryForObject("SELECT months FROM membership WHERE athlete = ?", Integer.class, athlete);
    }
}
