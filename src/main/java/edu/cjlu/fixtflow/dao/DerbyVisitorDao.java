package edu.cjlu.fixtflow.dao;

import edu.cjlu.fixtflow.domain.Visitor;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * JDBC visitor data-access implementation.
 */
public final class DerbyVisitorDao implements VisitorDao {

    private final Connection connection;

    public DerbyVisitorDao(Connection connection) {
        this.connection = connection;
    }

    @Override
    public List<Visitor> findAll() {
        String sql = "SELECT visitor_id, name, email, phone FROM visitors ORDER BY name";
        return JdbcQuery.queryMany(
                connection,
                sql,
                DerbyVisitorDao::map,
                "Could not load visitors"
        );
    }

    @Override
    public Optional<Visitor> findById(String visitorId) {
        String sql = "SELECT visitor_id, name, email, phone "
                + "FROM visitors WHERE visitor_id = ?";
        return JdbcQuery.queryOne(
                connection,
                sql,
                statement -> statement.setString(1, visitorId),
                DerbyVisitorDao::map,
                "Could not find visitor " + visitorId
        );
    }

    @Override
    public void upsertAll(Collection<Visitor> visitors) {
        String updateSql = "UPDATE visitors SET name = ?, email = ?, phone = ? "
                + "WHERE visitor_id = ?";
        JdbcQuery.batchUpdate(
                connection,
                updateSql,
                visitors,
                (statement, visitor) -> {
                    statement.setString(1, visitor.getName());
                    statement.setString(2, visitor.getEmail());
                    statement.setString(3, visitor.getPhone());
                    statement.setString(4, visitor.getVisitorId());
                },
                "Could not update visitors"
        );

        String insertSql = "INSERT INTO visitors (visitor_id, name, email, phone) "
                + "SELECT ?, ?, ?, ? FROM SYSIBM.SYSDUMMY1 "
                + "WHERE NOT EXISTS (SELECT 1 FROM visitors WHERE visitor_id = ?)";
        JdbcQuery.batchUpdate(
                connection,
                insertSql,
                visitors,
                (statement, visitor) -> {
                    statement.setString(1, visitor.getVisitorId());
                    statement.setString(2, visitor.getName());
                    statement.setString(3, visitor.getEmail());
                    statement.setString(4, visitor.getPhone());
                    statement.setString(5, visitor.getVisitorId());
                },
                "Could not insert visitors"
        );
    }

    @Override
    public void deleteAllNotIn(Collection<String> retainedIds) {
        JdbcQuery.deleteAllNotIn(
                connection,
                "visitors",
                "visitor_id",
                retainedIds,
                "Could not delete stale visitors"
        );
    }

    private static Visitor map(ResultSet rows) throws SQLException {
        return new Visitor(
                rows.getString("visitor_id"),
                rows.getString("name"),
                rows.getString("email"),
                rows.getString("phone")
        );
    }
}
