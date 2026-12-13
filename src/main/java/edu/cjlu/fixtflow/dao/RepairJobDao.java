package edu.cjlu.fixtflow.dao;

import edu.cjlu.fixtflow.domain.RepairStatus;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Persistence operations for repair jobs.
 */
public interface RepairJobDao {

    List<JobRow> findAll();

    Optional<JobRow> findById(String jobId);

    List<JobRow> search(String criteria);

    List<JobRow> findByStatus(RepairStatus status);

    Map<RepairStatus, Integer> countByStatus();

    void upsertAll(Collection<JobRow> jobs);

    void deleteAllNotIn(Collection<String> retainedIds);

    default Map<RepairStatus, Integer> emptyCounts() {
        Map<RepairStatus, Integer> counts = new EnumMap<>(RepairStatus.class);
        for (RepairStatus status : RepairStatus.values()) {
            counts.put(status, 0);
        }
        return counts;
    }
}
