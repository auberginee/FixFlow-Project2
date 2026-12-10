package edu.cjlu.fixtflow.domain;

/**
 * Lifecycle state of a repair job.
 */
public enum RepairStatus {
    REGISTERED,
    TRIAGED,
    QUEUED,
    WAITLISTED,
    ASSIGNED,
    IN_REPAIR,
    WAITING_FOR_PART,
    COMPLETED,
    UNREPAIRABLE,
    REFERRED,
    COLLECTED;

    public boolean isFinalOutcome() {
        return this == COMPLETED || this == UNREPAIRABLE || this == REFERRED;
    }

    public boolean requiresOutcomeNote() {
        return isFinalOutcome() || this == COLLECTED;
    }
}
