package com.spring2learn.box.jdbc.before;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.sql.DataSource;

// @step:raw
/** Before: plain JDBC. One line of SQL, a dozen lines of plumbing. */
public class RawJdbcAthleteDao {
    private final DataSource dataSource;

    public RawJdbcAthleteDao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public String findName(long id) {
        try (Connection con = dataSource.getConnection();                       // open
             PreparedStatement ps = con.prepareStatement("SELECT name FROM athlete WHERE id = ?")) {
            ps.setLong(1, id);                                                  // bind
            try (ResultSet rs = ps.executeQuery()) {                            // execute
                return rs.next() ? rs.getString("name") : null;                 // iterate + map
            }
        } catch (SQLException e) {                                              // checked, vendor-specific
            throw new RuntimeException("query failed", e);                      // translate by hand
        }
    }
}
// @end
