package edu.cjlu.fixtflow.repository;

import edu.cjlu.fixtflow.domain.RepairStatus;
import java.util.Map;

/**
 * Persistence boundary used by the business service.
 */
public interface RepairRepository {

    RepairSnapshot load();

    void save(RepairSnapshot snapshot);

    Map<RepairStatus, Integer> countJobsByStatus();
}
