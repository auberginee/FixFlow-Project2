package edu.cjlu.fixtflow.dao;

import edu.cjlu.fixtflow.domain.RepairSession;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * JDBC repair session data-access implementation.
 */
public final class DerbyRepairSessionDao implements RepairSessionDao {

    private final Connection connection;

    public DerbyRepairSessionDao(Connection connection) {
        this.connection = connection;
    }

    @Override
    public List<RepairSession> findAll() {
        return query("SELECT session_id, session_date, start_time, end_time, location, "
                + "capacity, is_open FROM repair_sessions ORDER BY session_date, start_time");
    }

    @Override
    public Optional<RepairSession> findById(String sessionId) {
        String sql = "SELECT session_id, session_date, start_time, end_time, location, "
                + "capacity, is_open FROM repair_sessions WHERE session_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, sessionId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(map(rows)) : Optional.empty();
            }
        } catch (SQLException error) {
            throw new IllegalStateException("Could not find session " + sessionId, error);
        }
    }

    @Override
    public List<RepairSession> findOpen() {
        return query("SELECT session_id, session_date, start_time, end_time, location, "
                + "capacity, is_open FROM repair_sessions WHERE is_open = TRUE "
                + "ORDER BY session_date, start_time");
    }

    @Override
    public void replaceAll(Collection<RepairSession> sessions) {
        try {
            try (PreparedStatement delete =
                    connection.prepareStatement("DELETE FROM repair_sessions")) {
                delete.executeUpdate();
            }
            String sql = "INSERT INTO repair_sessions "
                    + "(session_id, session_date, start_time, end_time, location, capacity, is_open) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement insert = connection.prepareStatement(sql)) {
                for (RepairSession session : sessions) {
                    insert.setString(1, session.getSessionId());
                    insert.setDate(2, Date.valueOf(session.getDate()));
                    insert.setTime(3, Time.valueOf(session.getStartTime()));
                    insert.setTime(4, Time.valueOf(session.getEndTime()));
                    insert.setString(5, session.getLocation());
                    insert.setInt(6, session.getCapacity());
                    insert.setBoolean(7, session.isOpen());
                    insert.addBatch();
                }
                insert.executeBatch();
            }
        } catch (SQLException error) {
            throw new IllegalStateException("Could not save repair sessions", error);
        }
    }

    private List<RepairSession> query(String sql) {
        List<RepairSession> sessions = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                sessions.add(map(rows));
            }
            return sessions;
        } catch (SQLException error) {
            throw new IllegalStateException("Could not load repair sessions", error);
        }
    }

    private static RepairSession map(ResultSet rows) throws SQLException {
        RepairSession session = new RepairSession(
                rows.getString("session_id"),
                rows.getDate("session_date").toLocalDate(),
                rows.getTime("start_time").toLocalTime(),
                rows.getTime("end_time").toLocalTime(),
                rows.getString("location"),
                rows.getInt("capacity")
        );
        if (!rows.getBoolean("is_open")) {
            session.close();
        }
        return session;
    }
}
