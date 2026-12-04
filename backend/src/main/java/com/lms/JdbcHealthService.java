package com.lms;

import org.flywaydb.core.Flyway;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.Map;

/** Direct JDBC connectivity and schema-version check, independent of the JPA repositories. */
@Service
class JdbcHealthService {
    private final JdbcTemplate jdbc;
    private final Flyway flyway;

    JdbcHealthService(JdbcTemplate jdbc, Flyway flyway) {
        this.jdbc = jdbc;
        this.flyway = flyway;
    }

    Map<String, Object> check() {
        Map<String, Object> status = new LinkedHashMap<>();
        try {
            Integer result = jdbc.queryForObject("SELECT 1", Integer.class);
            status.put("database", "UP");
            status.put("jdbcCheck", Integer.valueOf(1).equals(result));
        } catch (DataAccessException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Database unavailable");
        }
        status.put("schemaVersion", latestMigration());
        return status;
    }

    private String latestMigration() {
        try {
            var current = flyway.info().current();
            return current == null || current.getVersion() == null
                    ? "none"
                    : current.getVersion().getVersion();
        } catch (RuntimeException ex) {
            return "unknown";
        }
    }
}
