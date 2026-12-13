package edu.cjlu.fixtflow.service;

import edu.cjlu.fixtflow.domain.Repairer;
import java.util.List;

/**
 * Strategy for selecting the final eligible repairers for a repair job.
 */
public interface RepairerMatcher {

    /**
     * Applies the complete matching policy using the supplied clinic context.
     *
     * <p>The returned list is final: callers do not apply additional eligibility rules.
     */
    List<Repairer> findEligible(RepairerMatchingContext context);
}
