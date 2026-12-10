package edu.cjlu.fixtflow.dao;

import edu.cjlu.fixtflow.domain.Repairer;
import edu.cjlu.fixtflow.domain.Skill;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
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
        List<Repairer> repairers = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                repairers.add(map(rows));
            }
            return repairers;
        } catch (SQLException error) {
            throw new IllegalStateException("Could not load repairers", error);
        }
    }

    @Override
    public Optional<Repairer> findById(String repairerId) {
        String sql = "SELECT repairer_id, name, contact, skills, available "
                + "FROM repairers WHERE repairer_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, repairerId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(map(rows)) : Optional.empty();
            }
        } catch (SQLException error) {
            throw new IllegalStateException("Could not find repairer " + repairerId, error);
        }
    }

    @Override
    public List<Repairer> findBySkill(Skill skill) {
        return findAll().stream()
                .filter(repairer -> repairer.hasSkill(skill))
                .toList();
    }

    @Override
    public void replaceAll(Collection<Repairer> repairers) {
        try {
            try (PreparedStatement delete = connection.prepareStatement("DELETE FROM repairers")) {
                delete.executeUpdate();
            }
            String sql = "INSERT INTO repairers "
                    + "(repairer_id, name, contact, skills, available) VALUES (?, ?, ?, ?, ?)";
            try (PreparedStatement insert = connection.prepareStatement(sql)) {
                for (Repairer repairer : repairers) {
                    insert.setString(1, repairer.getRepairerId());
                    insert.setString(2, repairer.getName());
                    insert.setString(3, repairer.getContact());
                    insert.setString(4, repairer.getSkills().stream()
                            .map(Skill::name)
                            .sorted()
                            .collect(Collectors.joining("|")));
                    insert.setBoolean(5, repairer.isAvailable());
                    insert.addBatch();
                }
                insert.executeBatch();
            }
        } catch (SQLException error) {
            throw new IllegalStateException("Could not save repairers", error);
        }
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
