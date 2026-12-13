package edu.cjlu.fixtflow.dao;

import edu.cjlu.fixtflow.domain.Visitor;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Persistence operations for visitors.
 */
public interface VisitorDao {

    List<Visitor> findAll();

    Optional<Visitor> findById(String visitorId);

    void upsertAll(Collection<Visitor> visitors);

    void deleteAllNotIn(Collection<String> retainedIds);
}
