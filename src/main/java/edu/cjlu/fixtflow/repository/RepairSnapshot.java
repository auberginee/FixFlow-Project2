package edu.cjlu.fixtflow.repository;

import edu.cjlu.fixtflow.domain.RepairJob;
import edu.cjlu.fixtflow.domain.RepairSession;
import edu.cjlu.fixtflow.domain.Repairer;
import edu.cjlu.fixtflow.domain.Visitor;
import java.util.List;
import java.util.Objects;

/**
 * Consistent in-memory view of all persisted FixFlow data.
 */
public record RepairSnapshot(
        List<Visitor> visitors,
        List<Repairer> repairers,
        List<RepairSession> sessions,
        List<RepairJob> jobs
) {
    public RepairSnapshot {
        visitors = List.copyOf(Objects.requireNonNull(visitors));
        repairers = List.copyOf(Objects.requireNonNull(repairers));
        sessions = List.copyOf(Objects.requireNonNull(sessions));
        jobs = List.copyOf(Objects.requireNonNull(jobs));
    }
}
