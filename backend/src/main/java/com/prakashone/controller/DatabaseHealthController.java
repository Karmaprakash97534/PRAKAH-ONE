package com.prakashone.controller;

import java.time.Instant;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Lightweight database connectivity check.
 * Does not expose credentials, host details, or raw database errors.
 */
@RestController
public class DatabaseHealthController {

    private final JdbcTemplate jdbcTemplate;

    public DatabaseHealthController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/api/health/database")
    public Map<String, Object> databaseHealth() {
        try {
            String database = jdbcTemplate.queryForObject(
                "SELECT current_database()", String.class
            );
            return Map.of(
                "status", "UP",
                "database", database == null ? "connected" : database,
                "timestamp", Instant.now().toString()
            );
        } catch (Exception exception) {
            return Map.of(
                "status", "DOWN",
                "message", "Database connection is unavailable",
                "timestamp", Instant.now().toString()
            );
        }
    }
}
