package edu.cjlu.fixtflow.dao;

import edu.cjlu.fixtflow.domain.AppointmentType;
import edu.cjlu.fixtflow.domain.RepairStatus;
import java.util.Objects;

/**
 * Flat database representation of one repair job.
 */
public record JobRow(
        String jobId,
        String visitorId,
        String sessionId,
        String itemType,
        String itemId,
        String description,
        String faultDescription,
        String extra1,
        boolean extra2,
        AppointmentType appointmentType,
        RepairStatus status,
        String repairerId,
        String outcomeNote
) {
    public JobRow {
        Objects.requireNonNull(jobId, "jobId must not be null");
        Objects.requireNonNull(visitorId, "visitorId must not be null");
        Objects.requireNonNull(sessionId, "sessionId must not be null");
        Objects.requireNonNull(itemType, "itemType must not be null");
        Objects.requireNonNull(itemId, "itemId must not be null");
        Objects.requireNonNull(description, "description must not be null");
        Objects.requireNonNull(faultDescription, "faultDescription must not be null");
        Objects.requireNonNull(extra1, "extra1 must not be null");
        Objects.requireNonNull(appointmentType, "appointmentType must not be null");
        Objects.requireNonNull(status, "status must not be null");
        outcomeNote = outcomeNote == null ? "" : outcomeNote;
    }
}
