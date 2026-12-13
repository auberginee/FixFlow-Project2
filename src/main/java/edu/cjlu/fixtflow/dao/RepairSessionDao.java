package edu.cjlu.fixtflow.dao;

import edu.cjlu.fixtflow.domain.RepairSession;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Persistence operations for repair clinic sessions.
 */
public interface RepairSessionDao {

    List<RepairSession> findAll();

    Optional<RepairSession> findById(String sessionId);

    void upsertAll(Collection<RepairSession> sessions);

    void deleteAllNotIn(Collection<String> retainedIds);
}
