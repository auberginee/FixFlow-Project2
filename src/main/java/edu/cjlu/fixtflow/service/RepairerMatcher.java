package edu.cjlu.fixtflow.service;

import edu.cjlu.fixtflow.domain.RepairJob;
import edu.cjlu.fixtflow.domain.Repairer;
import java.util.List;

/**
 * Strategy for selecting repairers who can handle a repair job.
 */
public interface RepairerMatcher {

    List<Repairer> findEligible(RepairJob job, List<Repairer> repairers);
}
