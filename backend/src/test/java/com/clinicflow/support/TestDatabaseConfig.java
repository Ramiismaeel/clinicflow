package com.clinicflow.support;

import org.flywaydb.core.Flyway;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy; // Boot 4 package
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Test-only Flyway strategy: wipes and re-migrates the test database once per
 * Spring test context, so every test run starts from a known schema.
 * Refuses to run against any database whose name does not end with "_test".
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestDatabaseConfig {

    private static final String TEST_DB_SUFFIX = "_test";

    @Bean
    FlywayMigrationStrategy cleanAndMigrateTestDatabase() {
        return flyway -> {
            assertIsTestDatabase(flyway);
            flyway.clean();
            flyway.migrate();
        };
    }

    private static void assertIsTestDatabase(Flyway flyway) {
        DataSource dataSource = flyway.getConfiguration().getDataSource();
        try (Connection connection = dataSource.getConnection()) {
            String databaseName = connection.getCatalog();
            if (databaseName == null || !databaseName.endsWith(TEST_DB_SUFFIX)) {
                throw new IllegalStateException(
                        "Refusing to clean database '" + databaseName
                                + "': the test database name must end with '" + TEST_DB_SUFFIX
                                + "'. Check TEST_DB_URL.");
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not verify the test database name", e);
        }
    }
}