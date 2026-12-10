package edu.cjlu.fixtflow.database;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;

/**
 * Owns the embedded Derby database lifecycle and initial schema.
 *
 * <p>The production instance is a Singleton. A public constructor is provided
 * so tests can use unique in-memory database URLs without sharing state.</p>
 */
public final class DatabaseManager {

    public static final DatabaseManager INSTANCE = new DatabaseManager(defaultUrl());

    private final String jdbcUrl;
    private boolean initialized;

    public DatabaseManager(String jdbcUrl) {
        this.jdbcUrl = Objects.requireNonNull(jdbcUrl, "jdbcUrl must not be null");
        if (!jdbcUrl.startsWith("jdbc:derby:")) {
            throw new IllegalArgumentException("Only an embedded Derby URL is supported");
        }
    }

    public synchronized void initialize() {
        if (initialized) {
            return;
        }

        try (Connection connection = getConnection();
                Statement statement = connection.createStatement()) {
            createTable(statement, """
                    CREATE TABLE visitors (
                        visitor_id VARCHAR(32) PRIMARY KEY,
                        name VARCHAR(120) NOT NULL,
                        email VARCHAR(180) NOT NULL,
                        phone VARCHAR(40) NOT NULL
                    )
                    """);
            createTable(statement, """
                    CREATE TABLE repairers (
                        repairer_id VARCHAR(32) PRIMARY KEY,
                        name VARCHAR(120) NOT NULL,
                        contact VARCHAR(180) NOT NULL,
                        skills VARCHAR(255) NOT NULL,
                        available BOOLEAN NOT NULL
                    )
                    """);
            createTable(statement, """
                    CREATE TABLE repair_sessions (
                        session_id VARCHAR(32) PRIMARY KEY,
                        session_date DATE NOT NULL,
                        start_time TIME NOT NULL,
                        end_time TIME NOT NULL,
                        location VARCHAR(180) NOT NULL,
                        capacity INTEGER NOT NULL,
                        is_open BOOLEAN NOT NULL
                    )
                    """);
            createTable(statement, """
                    CREATE TABLE jobs (
                        job_id VARCHAR(32) PRIMARY KEY,
                        visitor_id VARCHAR(32) NOT NULL,
                        session_id VARCHAR(32) NOT NULL,
                        item_type VARCHAR(24) NOT NULL,
                        item_id VARCHAR(32) NOT NULL,
                        description VARCHAR(180) NOT NULL,
                        fault_description VARCHAR(500) NOT NULL,
                        extra1 VARCHAR(120) NOT NULL,
                        extra2 BOOLEAN NOT NULL,
                        appointment_type VARCHAR(24) NOT NULL,
                        status VARCHAR(32) NOT NULL,
                        repairer_id VARCHAR(32),
                        outcome_note VARCHAR(1000) NOT NULL,
                        CONSTRAINT fk_jobs_visitor FOREIGN KEY (visitor_id)
                            REFERENCES visitors(visitor_id),
                        CONSTRAINT fk_jobs_session FOREIGN KEY (session_id)
                            REFERENCES repair_sessions(session_id),
                        CONSTRAINT fk_jobs_repairer FOREIGN KEY (repairer_id)
                            REFERENCES repairers(repairer_id)
                    )
                    """);
            initialized = true;
        } catch (SQLException error) {
            throw new IllegalStateException("Could not initialize the Derby database", error);
        }
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(jdbcUrl);
    }

    public String getJdbcUrl() {
        return jdbcUrl;
    }

    public synchronized void shutdown() {
        if (!initialized) {
            return;
        }
        try (Connection ignored = DriverManager.getConnection(jdbcUrl + ";shutdown=true")) {
            initialized = false;
        } catch (SQLException error) {
            if ("08006".equals(error.getSQLState()) || error.getErrorCode() == 45000) {
                initialized = false;
                return;
            }
            throw new IllegalStateException("Could not shut down Derby cleanly", error);
        }
    }

    private void createTable(Statement statement, String sql) throws SQLException {
        try {
            statement.executeUpdate(sql);
        } catch (SQLException error) {
            if (!"X0Y32".equals(error.getSQLState())) {
                throw error;
            }
        }
    }

    private static String defaultUrl() {
        Path databasePath = Path.of("data", "fixflow").toAbsolutePath().normalize();
        return "jdbc:derby:" + databasePath.toString().replace('\\', '/') + ";create=true";
    }
}
