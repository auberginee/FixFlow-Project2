package edu.cjlu.fixtflow.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Small JDBC helper that removes connection-handling boilerplate from DAOs.
 */
final class JdbcQuery {

    private JdbcQuery() {
    }

    @FunctionalInterface
    interface ParameterBinder {
        void bind(PreparedStatement statement) throws SQLException;
    }

    @FunctionalInterface
    interface RowMapper<T> {
        T map(ResultSet rows) throws SQLException;
    }

    @FunctionalInterface
    interface ItemBinder<T> {
        void bind(PreparedStatement statement, T item) throws SQLException;
    }

    static <T> List<T> queryMany(
            Connection connection,
            String sql,
            RowMapper<T> mapper,
            String errorMessage
    ) {
        return queryMany(connection, sql, statement -> { }, mapper, errorMessage);
    }

    static <T> List<T> queryMany(
            Connection connection,
            String sql,
            ParameterBinder binder,
            RowMapper<T> mapper,
            String errorMessage
    ) {
        List<T> values = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            binder.bind(statement);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    values.add(mapper.map(rows));
                }
            }
            return values;
        } catch (SQLException error) {
            throw new IllegalStateException(errorMessage, error);
        }
    }

    static <T> Optional<T> queryOne(
            Connection connection,
            String sql,
            ParameterBinder binder,
            RowMapper<T> mapper,
            String errorMessage
    ) {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            binder.bind(statement);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(mapper.map(rows)) : Optional.empty();
            }
        } catch (SQLException error) {
            throw new IllegalStateException(errorMessage, error);
        }
    }

    static void execute(
            Connection connection,
            String sql,
            String errorMessage
    ) {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.executeUpdate();
        } catch (SQLException error) {
            throw new IllegalStateException(errorMessage, error);
        }
    }

    static <T> void batchUpdate(
            Connection connection,
            String sql,
            Collection<T> items,
            ItemBinder<T> binder,
            String errorMessage
    ) {
        if (items.isEmpty()) {
            return;
        }
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (T item : items) {
                binder.bind(statement, item);
                statement.addBatch();
            }
            statement.executeBatch();
        } catch (SQLException error) {
            throw new IllegalStateException(errorMessage, error);
        }
    }

    static void deleteAllNotIn(
            Connection connection,
            String table,
            String idColumn,
            Collection<String> retainedIds,
            String errorMessage
    ) {
        if (retainedIds.isEmpty()) {
            execute(connection, "DELETE FROM " + table, errorMessage);
            return;
        }

        String placeholders = String.join(",", java.util.Collections.nCopies(
                retainedIds.size(),
                "?"
        ));
        String sql = "DELETE FROM " + table + " WHERE " + idColumn
                + " NOT IN (" + placeholders + ")";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            int parameter = 1;
            for (String id : retainedIds) {
                statement.setString(parameter++, id);
            }
            statement.executeUpdate();
        } catch (SQLException error) {
            throw new IllegalStateException(errorMessage, error);
        }
    }
}
