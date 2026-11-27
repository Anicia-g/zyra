package com.zyra.guard;

import java.sql.Connection;
import java.sql.SQLException;

import javax.sql.DataSource;

import org.springframework.boot.test.context.TestConfiguration;

import jakarta.annotation.PostConstruct;

/**
 * Safety Guard for Test Database Isolation.
 * <p>
 * Enforces explicit verification that the connected database catalog
 * strictly equals "zyra_test". Rejects null, unknown, or any other database
 * identity by throwing an IllegalStateException before tests can proceed.
 */
@TestConfiguration
public class TestDatabaseSafetyGuard {

    public static final String REQUIRED_TEST_DATABASE = "zyra_test";

    private final DataSource dataSource;

    public TestDatabaseSafetyGuard(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @PostConstruct
    public void verifyTestDatabase() {
        if (dataSource == null) {
            throw new IllegalStateException("Database safety verification failed: DataSource is null.");
        }

        String catalog;
        try (Connection conn = dataSource.getConnection()) {
            if (conn == null) {
                throw new IllegalStateException("Database safety verification failed: Connection is null.");
            }
            catalog = conn.getCatalog();
        } catch (SQLException e) {
            throw new IllegalStateException("Database safety verification failed: Unable to verify database identity.",
                    e);
        }

        if (catalog == null || !REQUIRED_TEST_DATABASE.equals(catalog.trim())) {
            throw new IllegalStateException(
                    String.format(
                            "Database safety verification failed: Connected to '%s', but only '%s' is permitted for tests.",
                            catalog,
                            REQUIRED_TEST_DATABASE));
        }
    }
}
