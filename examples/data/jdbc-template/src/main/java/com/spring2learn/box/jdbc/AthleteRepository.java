package com.spring2learn.box.jdbc;

import java.io.PrintWriter;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class AthleteRepository {
    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate named;

    // @step:template
    public AthleteRepository(JdbcTemplate jdbc, NamedParameterJdbcTemplate named) { // auto-configured by Boot
        this.jdbc = jdbc;
        this.named = named;
    }

    public int count() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM athlete", Integer.class); // one row, one column
    }

    public Optional<String> divisionOf(String name) {
        try {
            return Optional.of(jdbc.queryForObject(
                "SELECT division FROM athlete WHERE name = ?", String.class, name));    // "?" placeholders
        } catch (EmptyResultDataAccessException none) {                                 // zero rows
            return Optional.empty();
        }
    }
    // @end

    // @step:row-mapper
    private static final RowMapper<Athlete> ATHLETE = (rs, rowNum) ->              // one row → one object
        new Athlete(rs.getLong("id"), rs.getString("name"), rs.getString("division"));

    public List<Athlete> findByDivision(String division) {
        return jdbc.query("SELECT * FROM athlete WHERE division = ? ORDER BY name", ATHLETE, division);
    }

    public Optional<Athlete> findById(long id) {
        return jdbc.query("SELECT * FROM athlete WHERE id = ?", ATHLETE, id).stream().findFirst();
    }

    public List<Map<String, Object>> rawRows() {
        return jdbc.queryForList("SELECT name, division FROM athlete ORDER BY id"); // no mapper: maps
    }
    // @end

    // @step:update
    public long add(String name, String division) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                "INSERT INTO athlete (name, division) VALUES (?, ?)", Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, name);
            ps.setString(2, division);
            return ps;
        }, keys);
        return keys.getKey().longValue();                              // the generated id
    }

    public int promoteAll(String from, String to) {
        return jdbc.update("UPDATE athlete SET division = ? WHERE division = ?", to, from); // rows changed
    }
    // @end

    // @step:callbacks
    public Map<String, Integer> bestTimes(String wod) {                // ResultSetExtractor: whole result → one object
        ResultSetExtractor<Map<String, Integer>> best = rs -> {
            Map<String, Integer> times = new LinkedHashMap<>();
            while (rs.next()) {                                        // YOU iterate
                times.putIfAbsent(rs.getString("name"), rs.getInt("seconds"));
            }
            return times;
        };
        return jdbc.query("""
            SELECT a.name, r.seconds FROM wod_result r JOIN athlete a ON a.id = r.athlete_id
            WHERE r.wod = ? ORDER BY r.seconds""", best, wod);
    }

    public void exportCsv(PrintWriter out) {                           // RowCallbackHandler: returns nothing
        RowCallbackHandler line = rs ->                                // called once per row, Spring iterates
            out.println(rs.getString("name") + ";" + rs.getString("division"));
        jdbc.query("SELECT name, division FROM athlete ORDER BY id", line);
    }
    // @end

    // @step:named
    public List<Athlete> findByNames(List<String> names) {
        var params = new MapSqlParameterSource("names", names);       // :names expands to (?, ?, …)
        return named.query("SELECT * FROM athlete WHERE name IN (:names) ORDER BY name", params, ATHLETE);
    }
    // @end
}
