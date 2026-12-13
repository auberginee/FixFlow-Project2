package edu.cjlu.fixtflow.repository;

import edu.cjlu.fixtflow.database.DatabaseManager;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;
import java.util.function.Function;

/**
 * Executes repository work in one Derby transaction.
 */
final class DerbyTransactionExecutor {

    private final DatabaseManager databaseManager;

    DerbyTransactionExecutor(DatabaseManager databaseManager) {
        this.databaseManager = Objects.requireNonNull(
                databaseManager,
                "databaseManager must not be null"
        );
    }

    <T> T execute(Function<Connection, T> work) {
        Objects.requireNonNull(work, "work must not be null");
        try (Connection connection = databaseManager.getConnection()) {
            connection.setAutoCommit(false);
            try {
                T result = work.apply(connection);
                connection.commit();
                return result;
            } catch (RuntimeException error) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    error.addSuppressed(rollbackError);
                }
                throw error;
            }
        } catch (SQLException error) {
            throw new IllegalStateException("Database transaction failed", error);
        }
    }
}
