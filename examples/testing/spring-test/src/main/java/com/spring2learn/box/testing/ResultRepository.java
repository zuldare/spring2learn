package com.spring2learn.box.testing;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;

public class ResultRepository {
    private final JdbcTemplate jdbc;

    public ResultRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void save(String athlete, String wod, int seconds) {
        jdbc.update("INSERT INTO result (athlete, wod, seconds) VALUES (?, ?, ?)", athlete, wod, seconds);
    }

    public List<String> fastest(String wod, int limit) {
        return jdbc.queryForList(
            "SELECT athlete FROM result WHERE wod = ? ORDER BY seconds LIMIT ?", String.class, wod, limit);
    }
}
