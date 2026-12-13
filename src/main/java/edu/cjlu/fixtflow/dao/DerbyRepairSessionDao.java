package edu.cjlu.fixtflow.dao;

import edu.cjlu.fixtflow.domain.RepairSession;
import java.sql.Connection;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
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
        String sql = "SELECT session_id, session_date, start_time, end_time, location, "
                + "capacity, is_open FROM repair_sessions ORDER BY session_date, start_time";
        return JdbcQuery.queryMany(
                connection,
                sql,
                DerbyRepairSessionDao::map,
                "Could not load repair sessions"
        );
    }

    @Override
    public Optional<RepairSession> findById(String sessionId) {
        String sql = "SELECT session_id, session_date, start_time, end_time, location, "
                + "capacity, is_open FROM repair_sessions WHERE session_id = ?";
        return JdbcQuery.queryOne(
                connection,
                sql,
                statement -> statement.setString(1, sessionId),
                DerbyRepairSessionDao::map,
                "Could not find session " + sessionId
        );
    }

    @Override
    public void upsertAll(Collection<RepairSession> sessions) {
        String updateSql = "UPDATE repair_sessions SET session_date = ?, start_time = ?, "
                + "end_time = ?, location = ?, capacity = ?, is_open = ? "
                + "WHERE session_id = ?";
        JdbcQuery.batchUpdate(
                connection,
                updateSql,
                sessions,
                (statement, session) -> {
                    statement.setDate(1, Date.valueOf(session.getDate()));
                    statement.setTime(2, Time.valueOf(session.getStartTime()));
                    statement.setTime(3, Time.valueOf(session.getEndTime()));
                    statement.setString(4, session.getLocation());
                    statement.setInt(5, session.getCapacity());
                    statement.setBoolean(6, session.isOpen());
                    statement.setString(7, session.getSessionId());
                },
                "Could not update repair sessions"
        );

        String insertSql = "INSERT INTO repair_sessions "
                + "(session_id, session_date, start_time, end_time, location, capacity, is_open) "
                + "SELECT ?, ?, ?, ?, ?, ?, ? FROM SYSIBM.SYSDUMMY1 "
                + "WHERE NOT EXISTS (SELECT 1 FROM repair_sessions WHERE session_id = ?)";
        JdbcQuery.batchUpdate(
                connection,
                insertSql,
                sessions,
                (statement, session) -> {
                    statement.setString(1, session.getSessionId());
                    statement.setDate(2, Date.valueOf(session.getDate()));
                    statement.setTime(3, Time.valueOf(session.getStartTime()));
                    statement.setTime(4, Time.valueOf(session.getEndTime()));
                    statement.setString(5, session.getLocation());
                    statement.setInt(6, session.getCapacity());
                    statement.setBoolean(7, session.isOpen());
                    statement.setString(8, session.getSessionId());
                },
                "Could not insert repair sessions"
        );
    }

    @Override
    public void deleteAllNotIn(Collection<String> retainedIds) {
        JdbcQuery.deleteAllNotIn(
                connection,
                "repair_sessions",
                "session_id",
                retainedIds,
                "Could not delete stale repair sessions"
        );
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
