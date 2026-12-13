package edu.cjlu.fixtflow.repository;

import edu.cjlu.fixtflow.domain.RepairJob;
import edu.cjlu.fixtflow.domain.RepairStatus;
import java.util.List;
import java.util.Map;

/**
 * Persistence boundary used by the business service.
 */
public interface RepairRepository {

    RepairSnapshot load();

    void save(RepairSnapshot snapshot);

    List<RepairJob> searchJobs(String criteria);

    Map<RepairStatus, Integer> countJobsByStatus();
}
