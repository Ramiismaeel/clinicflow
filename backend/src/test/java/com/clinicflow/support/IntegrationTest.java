package com.clinicflow.support;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc; // Boot 4 package
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

/**
 * Base class for all integration tests. Keep this configuration identical for
 * every subclass: Spring then reuses one application context, so the clean +
 * migrate in TestDatabaseConfig runs only once per test run.
 * <p>
 * Every test starts with empty application tables (see {@link DatabaseCleaner}).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestDatabaseConfig.class)
public abstract class IntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void truncateApplicationTables() {
        DatabaseCleaner.truncateApplicationTables(jdbcTemplate);
    }
}
