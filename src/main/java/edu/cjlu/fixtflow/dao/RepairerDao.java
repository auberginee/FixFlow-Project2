package edu.cjlu.fixtflow.dao;

import edu.cjlu.fixtflow.domain.Repairer;
import edu.cjlu.fixtflow.domain.Skill;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Persistence operations for repairers.
 */
public interface RepairerDao {

    List<Repairer> findAll();

    Optional<Repairer> findById(String repairerId);

    List<Repairer> findBySkill(Skill skill);

    void replaceAll(Collection<Repairer> repairers);
}
