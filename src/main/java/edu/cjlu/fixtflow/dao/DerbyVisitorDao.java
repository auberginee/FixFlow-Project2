package edu.cjlu.fixtflow.dao;

import edu.cjlu.fixtflow.domain.Visitor;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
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
        List<Visitor> visitors = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                visitors.add(map(rows));
            }
            return visitors;
        } catch (SQLException error) {
            throw new IllegalStateException("Could not load visitors", error);
        }
    }

    @Override
    public Optional<Visitor> findById(String visitorId) {
        String sql = "SELECT visitor_id, name, email, phone "
                + "FROM visitors WHERE visitor_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, visitorId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(map(rows)) : Optional.empty();
            }
        } catch (SQLException error) {
            throw new IllegalStateException("Could not find visitor " + visitorId, error);
        }
    }

    @Override
    public void replaceAll(Collection<Visitor> visitors) {
        try {
            try (PreparedStatement delete = connection.prepareStatement("DELETE FROM visitors")) {
                delete.executeUpdate();
            }
            String sql = "INSERT INTO visitors (visitor_id, name, email, phone) "
                    + "VALUES (?, ?, ?, ?)";
            try (PreparedStatement insert = connection.prepareStatement(sql)) {
                for (Visitor visitor : visitors) {
                    insert.setString(1, visitor.getVisitorId());
                    insert.setString(2, visitor.getName());
                    insert.setString(3, visitor.getEmail());
                    insert.setString(4, visitor.getPhone());
                    insert.addBatch();
                }
                insert.executeBatch();
            }
        } catch (SQLException error) {
            throw new IllegalStateException("Could not save visitors", error);
        }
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
