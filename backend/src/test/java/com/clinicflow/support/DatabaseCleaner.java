package com.clinicflow.support;

import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Empties every application table, so each test starts from an empty database and its rows are
 * really committed (no {@code @Transactional} rollback: CF-21's concurrency test needs real
 * commits). Only runs inside the test context, whose database name {@link TestDatabaseConfig}
 * has already checked.
 */
public final class DatabaseCleaner {

    /** All tables in the current schema except Flyway's history, quoted and comma separated. */
    private static final String APPLICATION_TABLES = """
            SELECT string_agg(format('%I.%I', schemaname, tablename), ', ')
            FROM pg_tables
            WHERE schemaname = current_schema() AND tablename <> 'flyway_schema_history'
            """;

    private DatabaseCleaner() {
    }

    public static void truncateApplicationTables(JdbcTemplate jdbcTemplate) {
        String tables = jdbcTemplate.queryForObject(APPLICATION_TABLES, String.class);
        if (tables != null) {
            jdbcTemplate.execute("TRUNCATE TABLE " + tables + " RESTART IDENTITY CASCADE");
        }
    }
}
