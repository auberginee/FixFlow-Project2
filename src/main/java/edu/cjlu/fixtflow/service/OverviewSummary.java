package edu.cjlu.fixtflow.service;

import edu.cjlu.fixtflow.domain.RepairJob;
import java.util.List;

/**
 * Aggregated operational data required by the Overview screen.
 */
public record OverviewSummary(
        int totalVisitors,
        int availableRepairers,
        int openSessions,
        int pendingJobs,
        int pendingStatusJobs,
        int inProgressJobs,
        int completedJobs,
        int unassignedJobs,
        int sessionsNearCapacity,
        List<RepairJob> recentJobs
) {
    public OverviewSummary {
        recentJobs = List.copyOf(recentJobs);
    }

    public int totalJobs() {
        return pendingStatusJobs + inProgressJobs + completedJobs;
    }
}
