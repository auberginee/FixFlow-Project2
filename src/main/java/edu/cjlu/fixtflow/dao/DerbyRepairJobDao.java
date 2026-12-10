package edu.cjlu.fixtflow.dao;

import edu.cjlu.fixtflow.domain.AppointmentType;
import edu.cjlu.fixtflow.domain.RepairStatus;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * JDBC repair job data-access implementation.
 */
public final class DerbyRepairJobDao implements RepairJobDao {

    private static final String SELECT_COLUMNS = """
            SELECT j.job_id AS job_id, j.visitor_id AS visitor_id,
                   j.session_id AS session_id, j.item_type AS item_type,
                   j.item_id AS item_id, j.description AS description,
                   j.fault_description AS fault_description, j.extra1 AS extra1,
                   j.extra2 AS extra2, j.appointment_type AS appointment_type,
                   j.status AS status, j.repairer_id AS repairer_id,
                   j.outcome_note AS outcome_note
            FROM jobs j
            JOIN visitors v ON v.visitor_id = j.visitor_id
            """;

    private final Connection connection;

    public DerbyRepairJobDao(Connection connection) {
        this.connection = connection;
    }

    @Override
    public List<JobRow> findAll() {
        return query(SELECT_COLUMNS + " ORDER BY job_id");
    }

    @Override
    public Optional<JobRow> findById(String jobId) {
        String sql = SELECT_COLUMNS + " WHERE job_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, jobId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(map(rows)) : Optional.empty();
            }
        } catch (SQLException error) {
            throw new IllegalStateException("Could not find job " + jobId, error);
        }
    }

    @Override
    public List<JobRow> search(String criteria) {
        String value = criteria == null ? "" : criteria.trim().toLowerCase(Locale.ROOT);
        String wildcard = "%" + value + "%";
        String sql = SELECT_COLUMNS + """
                 WHERE LOWER(j.job_id) LIKE ?
                    OR LOWER(j.visitor_id) LIKE ?
                    OR LOWER(v.name) LIKE ?
                    OR LOWER(j.description) LIKE ?
                    OR LOWER(j.fault_description) LIKE ?
                    OR LOWER(j.status) LIKE ?
                 ORDER BY j.job_id
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int index = 1; index <= 6; index++) {
                statement.setString(index, wildcard);
            }
            List<JobRow> jobs = new ArrayList<>();
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    jobs.add(map(rows));
                }
            }
            return jobs;
        } catch (SQLException error) {
            throw new IllegalStateException("Could not search repair jobs", error);
        }
    }

    @Override
    public List<JobRow> findByStatus(RepairStatus status) {
        String sql = SELECT_COLUMNS + " WHERE j.status = ? ORDER BY j.job_id";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.name());
            List<JobRow> jobs = new ArrayList<>();
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    jobs.add(map(rows));
                }
            }
            return jobs;
        } catch (SQLException error) {
            throw new IllegalStateException("Could not load jobs with status " + status, error);
        }
    }

    @Override
    public Map<RepairStatus, Integer> countByStatus() {
        Map<RepairStatus, Integer> counts = emptyCounts();
        String sql = "SELECT status, COUNT(*) AS status_count FROM jobs GROUP BY status";
        try (PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                counts.put(
                        RepairStatus.valueOf(rows.getString("status")),
                        rows.getInt("status_count")
                );
            }
            return counts;
        } catch (SQLException error) {
            throw new IllegalStateException("Could not count jobs by status", error);
        }
    }

    @Override
    public void replaceAll(Collection<JobRow> jobs) {
        try {
            try (PreparedStatement delete = connection.prepareStatement("DELETE FROM jobs")) {
                delete.executeUpdate();
            }
            String sql = "INSERT INTO jobs "
                    + "(job_id, visitor_id, session_id, item_type, item_id, description, "
                    + "fault_description, extra1, extra2, appointment_type, status, "
                    + "repairer_id, outcome_note) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement insert = connection.prepareStatement(sql)) {
                for (JobRow job : jobs) {
                    insert.setString(1, job.jobId());
                    insert.setString(2, job.visitorId());
                    insert.setString(3, job.sessionId());
                    insert.setString(4, job.itemType());
                    insert.setString(5, job.itemId());
                    insert.setString(6, job.description());
                    insert.setString(7, job.faultDescription());
                    insert.setString(8, job.extra1());
                    insert.setBoolean(9, job.extra2());
                    insert.setString(10, job.appointmentType().name());
                    insert.setString(11, job.status().name());
                    if (job.repairerId() == null || job.repairerId().isBlank()) {
                        insert.setNull(12, java.sql.Types.VARCHAR);
                    } else {
                        insert.setString(12, job.repairerId());
                    }
                    insert.setString(13, job.outcomeNote());
                    insert.addBatch();
                }
                insert.executeBatch();
            }
        } catch (SQLException error) {
            throw new IllegalStateException("Could not save repair jobs", error);
        }
    }

    private List<JobRow> query(String sql) {
        List<JobRow> jobs = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                jobs.add(map(rows));
            }
            return jobs;
        } catch (SQLException error) {
            throw new IllegalStateException("Could not load repair jobs", error);
        }
    }

    private static JobRow map(ResultSet rows) throws SQLException {
        return new JobRow(
                rows.getString("job_id"),
                rows.getString("visitor_id"),
                rows.getString("session_id"),
                rows.getString("item_type"),
                rows.getString("item_id"),
                rows.getString("description"),
                rows.getString("fault_description"),
                rows.getString("extra1"),
                rows.getBoolean("extra2"),
                AppointmentType.valueOf(rows.getString("appointment_type")),
                RepairStatus.valueOf(rows.getString("status")),
                rows.getString("repairer_id"),
                rows.getString("outcome_note")
        );
    }
}
