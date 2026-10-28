package com.learnova;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Runs only in the dedicated PostgreSQL CI job. The JDBC metadata assertions
 * make an accidental H2 fallback fail the job instead of appearing as PG CI.
 */
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "SPRING_PROFILES_ACTIVE", matches = ".*postgres-test.*")
class PostgresDatabaseIntegrationTest {

    @Autowired
    private DataSource dataSource;

    @Autowired
    private Flyway flyway;

    @Autowired
    private Environment environment;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void productionProfileMigratesAndUsesTheRestrictedPostgresRuntimeRole() throws SQLException {
        String runtimeUsername = environment.getRequiredProperty("DB_USERNAME");
        String migratorUsername = environment.getRequiredProperty("DB_MIGRATOR_USERNAME");

        assertNotEquals(migratorUsername, runtimeUsername,
                "Flyway migration and application runtime credentials must be separate");
        assertEquals(migratorUsername, flyway.getConfiguration().getUser(),
                "Flyway must use the configured migration identity");
        assertEquals("validate", environment.getRequiredProperty("spring.jpa.hibernate.ddl-auto"),
                "The production profile must validate, not create or update, the schema");
        assertEquals("false", environment.getRequiredProperty("spring.flyway.baseline-on-migrate"),
                "A non-empty unknown database must not be silently baselined");

        try (Connection connection = dataSource.getConnection()) {
            assertEquals("PostgreSQL", connection.getMetaData().getDatabaseProductName());
            assertTrue(connection.getMetaData().getURL().startsWith("jdbc:postgresql:"));
            assertEquals(runtimeUsername, connection.getMetaData().getUserName(),
                    "Application queries must use the runtime identity");
        }

        MigrationInfo currentMigration = flyway.info().current();
        assertNotNull(currentMigration, "Flyway should have applied the PostgreSQL schema migration");
        assertEquals("1", currentMigration.getVersion().getVersion());
        assertNotNull(currentMigration.getInstalledOn());

        // This query executes through the runtime DataSource after Hibernate
        // validated the migrated schema during application context startup.
        assertTrue(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM users", Long.class) > 0,
                "The runtime role should be able to query the seeded CI fixtures");
        assertFalse(jdbcTemplate.queryForObject(
                        "SELECT rolsuper OR rolcreatedb OR rolcreaterole FROM pg_roles WHERE rolname = current_user",
                        Boolean.class),
                "The runtime role must not have PostgreSQL administrative privileges");
        assertFalse(jdbcTemplate.queryForObject(
                        "SELECT has_schema_privilege(current_user, 'public', 'CREATE')", Boolean.class),
                "The runtime role must not be able to create or alter schema objects");
    }
}
