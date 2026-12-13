package edu.cjlu.fixtflow.dao;

import edu.cjlu.fixtflow.domain.Repairer;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Persistence operations for repairers.
 */
public interface RepairerDao {

    List<Repairer> findAll();

    Optional<Repairer> findById(String repairerId);

    void upsertAll(Collection<Repairer> repairers);

    void deleteAllNotIn(Collection<String> retainedIds);
}
