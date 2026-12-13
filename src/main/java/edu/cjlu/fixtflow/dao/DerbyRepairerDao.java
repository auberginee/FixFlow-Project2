package edu.cjlu.fixtflow.dao;

import edu.cjlu.fixtflow.domain.Repairer;
import edu.cjlu.fixtflow.domain.Skill;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * JDBC repairer data-access implementation.
 */
public final class DerbyRepairerDao implements RepairerDao {

    private final Connection connection;

    public DerbyRepairerDao(Connection connection) {
        this.connection = connection;
    }

    @Override
    public List<Repairer> findAll() {
        String sql = "SELECT repairer_id, name, contact, skills, available "
                + "FROM repairers ORDER BY name";
        return JdbcQuery.queryMany(
                connection,
                sql,
                DerbyRepairerDao::map,
                "Could not load repairers"
        );
    }

    @Override
    public Optional<Repairer> findById(String repairerId) {
        String sql = "SELECT repairer_id, name, contact, skills, available "
                + "FROM repairers WHERE repairer_id = ?";
        return JdbcQuery.queryOne(
                connection,
                sql,
                statement -> statement.setString(1, repairerId),
                DerbyRepairerDao::map,
                "Could not find repairer " + repairerId
        );
    }

    @Override
    public void upsertAll(Collection<Repairer> repairers) {
        String updateSql = "UPDATE repairers SET name = ?, contact = ?, skills = ?, "
                + "available = ? WHERE repairer_id = ?";
        JdbcQuery.batchUpdate(
                connection,
                updateSql,
                repairers,
                (statement, repairer) -> {
                    statement.setString(1, repairer.getName());
                    statement.setString(2, repairer.getContact());
                    statement.setString(3, encodeSkills(repairer));
                    statement.setBoolean(4, repairer.isAvailable());
                    statement.setString(5, repairer.getRepairerId());
                },
                "Could not update repairers"
        );

        String insertIfMissingSql = "INSERT INTO repairers "
                + "(repairer_id, name, contact, skills, available) "
                + "SELECT ?, ?, ?, ?, ? FROM SYSIBM.SYSDUMMY1 "
                + "WHERE NOT EXISTS (SELECT 1 FROM repairers WHERE repairer_id = ?)";
        JdbcQuery.batchUpdate(
                connection,
                insertIfMissingSql,
                repairers,
                (statement, repairer) -> {
                    statement.setString(1, repairer.getRepairerId());
                    statement.setString(2, repairer.getName());
                    statement.setString(3, repairer.getContact());
                    statement.setString(4, encodeSkills(repairer));
                    statement.setBoolean(5, repairer.isAvailable());
                    statement.setString(6, repairer.getRepairerId());
                },
                "Could not insert repairers"
        );
    }

    @Override
    public void deleteAllNotIn(Collection<String> retainedIds) {
        JdbcQuery.deleteAllNotIn(
                connection,
                "repairers",
                "repairer_id",
                retainedIds,
                "Could not delete stale repairers"
        );
    }

    private static String encodeSkills(Repairer repairer) {
        return repairer.getSkills().stream()
                .map(Skill::name)
                .sorted()
                .collect(Collectors.joining("|"));
    }

    private static Repairer map(ResultSet rows) throws SQLException {
        String skillsText = rows.getString("skills");
        Set<Skill> skills = Arrays.stream(skillsText.split("\\|"))
                .filter(value -> !value.isBlank())
                .map(Skill::valueOf)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(Skill.class)));
        return new Repairer(
                rows.getString("repairer_id"),
                rows.getString("name"),
                rows.getString("contact"),
                skills,
                rows.getBoolean("available")
        );
    }
}
