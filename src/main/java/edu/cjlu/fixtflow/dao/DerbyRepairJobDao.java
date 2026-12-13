package edu.cjlu.fixtflow.dao;

import edu.cjlu.fixtflow.domain.AppointmentType;
import edu.cjlu.fixtflow.domain.RepairStatus;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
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
        return JdbcQuery.queryMany(
                connection,
                SELECT_COLUMNS + " ORDER BY job_id",
                DerbyRepairJobDao::map,
                "Could not load repair jobs"
        );
    }

    @Override
    public Optional<JobRow> findById(String jobId) {
        String sql = SELECT_COLUMNS + " WHERE job_id = ?";
        return JdbcQuery.queryOne(
                connection,
                sql,
                statement -> statement.setString(1, jobId),
                DerbyRepairJobDao::map,
                "Could not find job " + jobId
        );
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
        return JdbcQuery.queryMany(
                connection,
                sql,
                statement -> {
                    for (int index = 1; index <= 6; index++) {
                        statement.setString(index, wildcard);
                    }
                },
                DerbyRepairJobDao::map,
                "Could not search repair jobs"
        );
    }

    @Override
    public List<JobRow> findByStatus(RepairStatus status) {
        String sql = SELECT_COLUMNS + " WHERE j.status = ? ORDER BY j.job_id";
        return JdbcQuery.queryMany(
                connection,
                sql,
                statement -> statement.setString(1, status.name()),
                DerbyRepairJobDao::map,
                "Could not load jobs with status " + status
        );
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
    public void upsertAll(Collection<JobRow> jobs) {
        String updateSql = "UPDATE jobs SET visitor_id = ?, session_id = ?, item_type = ?, "
                + "item_id = ?, description = ?, fault_description = ?, extra1 = ?, "
                + "extra2 = ?, appointment_type = ?, status = ?, repairer_id = ?, "
                + "outcome_note = ? WHERE job_id = ?";
        JdbcQuery.batchUpdate(
                connection,
                updateSql,
                jobs,
                (statement, job) -> bindJob(statement, job, true),
                "Could not update repair jobs"
        );

        String insertSql = "INSERT INTO jobs "
                + "(job_id, visitor_id, session_id, item_type, item_id, description, "
                + "fault_description, extra1, extra2, appointment_type, status, "
                + "repairer_id, outcome_note) "
                + "SELECT ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ? FROM SYSIBM.SYSDUMMY1 "
                + "WHERE NOT EXISTS (SELECT 1 FROM jobs WHERE job_id = ?)";
        JdbcQuery.batchUpdate(
                connection,
                insertSql,
                jobs,
                (statement, job) -> bindJob(statement, job, false),
                "Could not insert repair jobs"
        );
    }

    @Override
    public void deleteAllNotIn(Collection<String> retainedIds) {
        JdbcQuery.deleteAllNotIn(
                connection,
                "jobs",
                "job_id",
                retainedIds,
                "Could not delete stale repair jobs"
        );
    }

    private static void bindJob(
            PreparedStatement statement,
            JobRow job,
            boolean update
    ) throws SQLException {
        int parameter = 1;
        if (!update) {
            statement.setString(parameter++, job.jobId());
        }
        statement.setString(parameter++, job.visitorId());
        statement.setString(parameter++, job.sessionId());
        statement.setString(parameter++, job.itemType());
        statement.setString(parameter++, job.itemId());
        statement.setString(parameter++, job.description());
        statement.setString(parameter++, job.faultDescription());
        statement.setString(parameter++, job.extra1());
        statement.setBoolean(parameter++, job.extra2());
        statement.setString(parameter++, job.appointmentType().name());
        statement.setString(parameter++, job.status().name());
        if (job.repairerId() == null || job.repairerId().isBlank()) {
            statement.setNull(parameter++, java.sql.Types.VARCHAR);
        } else {
            statement.setString(parameter++, job.repairerId());
        }
        statement.setString(parameter++, job.outcomeNote());
        statement.setString(parameter, job.jobId());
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
