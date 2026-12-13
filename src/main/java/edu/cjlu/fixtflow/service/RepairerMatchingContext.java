package edu.cjlu.fixtflow.service;

import edu.cjlu.fixtflow.domain.RepairJob;
import edu.cjlu.fixtflow.domain.Repairer;
import java.util.List;
import java.util.Objects;

/**
 * Immutable data supplied to a repairer matching strategy.
 */
public record RepairerMatchingContext(
        RepairJob job,
        List<Repairer> repairers,
        List<RepairJob> jobs
) {

    public RepairerMatchingContext {
        Objects.requireNonNull(job, "job must not be null");
        Objects.requireNonNull(repairers, "repairers must not be null");
        Objects.requireNonNull(jobs, "jobs must not be null");
        repairers = List.copyOf(repairers);
        jobs = List.copyOf(jobs);
    }
}
