package edu.cjlu.fixtflow.domain;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * A repair request and its controlled lifecycle.
 */
public final class RepairJob {

    private static final Map<RepairStatus, Set<RepairStatus>> ALLOWED_TRANSITIONS =
            createTransitions();

    private final String jobId;
    private final Visitor visitor;
    private final RepairSession session;
    private final RepairItem item;
    private final AppointmentType appointmentType;
    private RepairStatus status = RepairStatus.REGISTERED;
    private Repairer assignedRepairer;
    private String outcomeNote = "";

    public RepairJob(
            String jobId,
            Visitor visitor,
            RepairSession session,
            RepairItem item,
            AppointmentType appointmentType
    ) {
        this.jobId = requireText(jobId, "jobId");
        this.visitor = Objects.requireNonNull(visitor, "visitor must not be null");
        this.session = Objects.requireNonNull(session, "session must not be null");
        this.item = Objects.requireNonNull(item, "item must not be null");
        this.appointmentType =
                Objects.requireNonNull(appointmentType, "appointmentType must not be null");
    }

    public static RepairJob restore(
            String jobId,
            Visitor visitor,
            RepairSession session,
            RepairItem item,
            AppointmentType appointmentType,
            RepairStatus status,
            Repairer assignedRepairer,
            String outcomeNote
    ) {
        RepairJob job = new RepairJob(jobId, visitor, session, item, appointmentType);
        RepairStatus restoredStatus = Objects.requireNonNull(status, "status must not be null");
        String restoredNote = outcomeNote == null ? "" : outcomeNote.trim();

        boolean assignmentRequired = restoredStatus == RepairStatus.ASSIGNED
                || restoredStatus == RepairStatus.IN_REPAIR
                || restoredStatus == RepairStatus.WAITING_FOR_PART
                || restoredStatus.isFinalOutcome()
                || restoredStatus == RepairStatus.COLLECTED;
        if (assignmentRequired && assignedRepairer == null) {
            throw new IllegalArgumentException(
                    "Status " + restoredStatus + " requires an assigned repairer"
            );
        }
        if (!assignmentRequired && assignedRepairer != null) {
            throw new IllegalArgumentException(
                    "Status " + restoredStatus + " must not have an assigned repairer"
            );
        }
        if (restoredStatus.requiresOutcomeNote() && restoredNote.isBlank()) {
            throw new IllegalArgumentException(
                    "Status " + restoredStatus + " requires an outcome note"
            );
        }

        job.status = restoredStatus;
        job.assignedRepairer = assignedRepairer;
        job.outcomeNote = restoredNote;
        return job;
    }

    public String getJobId() {
        return jobId;
    }

    public Visitor getVisitor() {
        return visitor;
    }

    public RepairSession getSession() {
        return session;
    }

    public RepairItem getItem() {
        return item;
    }

    public AppointmentType getAppointmentType() {
        return appointmentType;
    }

    public RepairStatus getStatus() {
        return status;
    }

    public Optional<Repairer> getAssignedRepairer() {
        return Optional.ofNullable(assignedRepairer);
    }

    public String getOutcomeNote() {
        return outcomeNote;
    }

    public Set<RepairStatus> getAllowedNextStatuses() {
        return Set.copyOf(ALLOWED_TRANSITIONS.getOrDefault(status, Set.of()));
    }

    public void changeStatus(RepairStatus nextStatus) {
        Objects.requireNonNull(nextStatus, "nextStatus must not be null");
        if (nextStatus == status) {
            throw new IllegalArgumentException("Job is already in status " + status);
        }
        if (!getAllowedNextStatuses().contains(nextStatus)) {
            throw new IllegalStateException(
                    "Invalid transition from " + status + " to " + nextStatus
            );
        }
        if (nextStatus == RepairStatus.ASSIGNED && assignedRepairer == null) {
            throw new IllegalStateException("A repairer must be assigned first");
        }
        if (nextStatus.requiresOutcomeNote() && outcomeNote.isBlank()) {
            throw new IllegalStateException("A final status requires an outcome note");
        }
        status = nextStatus;
    }

    public void assignRepairer(Repairer repairer) {
        Objects.requireNonNull(repairer, "repairer must not be null");
        if (status != RepairStatus.QUEUED) {
            throw new IllegalStateException("A repairer can only be assigned to a queued job");
        }
        if (assignedRepairer != null) {
            throw new IllegalStateException("The job already has a repairer");
        }
        if (!repairer.isAvailable()) {
            throw new IllegalArgumentException("The repairer is not available");
        }
        if (!repairer.hasSkill(item.getRequiredSkill())) {
            throw new IllegalArgumentException(
                    "The repairer does not have the required skill: "
                            + item.getRequiredSkill()
            );
        }
        assignedRepairer = repairer;
    }

    public void recordOutcome(String note) {
        if (status == RepairStatus.REGISTERED || status == RepairStatus.TRIAGED) {
            throw new IllegalStateException("An outcome cannot be recorded before queuing");
        }
        outcomeNote = requireText(note, "outcomeNote");
    }

    public boolean isTerminal() {
        return status == RepairStatus.COLLECTED;
    }

    public String describe() {
        String repairerName = assignedRepairer == null
                ? "unassigned"
                : assignedRepairer.getName();
        return jobId + " | " + item.getSummary()
                + " | " + status
                + " | repairer=" + repairerName;
    }

    private static Map<RepairStatus, Set<RepairStatus>> createTransitions() {
        Map<RepairStatus, Set<RepairStatus>> transitions = new EnumMap<>(RepairStatus.class);
        transitions.put(RepairStatus.REGISTERED, EnumSet.of(RepairStatus.TRIAGED));
        transitions.put(
                RepairStatus.TRIAGED,
                EnumSet.of(RepairStatus.QUEUED, RepairStatus.WAITLISTED)
        );
        transitions.put(RepairStatus.WAITLISTED, EnumSet.of(RepairStatus.QUEUED));
        transitions.put(RepairStatus.QUEUED, EnumSet.of(RepairStatus.ASSIGNED));
        transitions.put(RepairStatus.ASSIGNED, EnumSet.of(RepairStatus.IN_REPAIR));
        transitions.put(
                RepairStatus.IN_REPAIR,
                EnumSet.of(
                        RepairStatus.WAITING_FOR_PART,
                        RepairStatus.COMPLETED,
                        RepairStatus.UNREPAIRABLE,
                        RepairStatus.REFERRED
                )
        );
        transitions.put(
                RepairStatus.WAITING_FOR_PART,
                EnumSet.of(
                        RepairStatus.IN_REPAIR,
                        RepairStatus.UNREPAIRABLE,
                        RepairStatus.REFERRED
                )
        );
        transitions.put(RepairStatus.COMPLETED, EnumSet.of(RepairStatus.COLLECTED));
        transitions.put(RepairStatus.UNREPAIRABLE, EnumSet.of(RepairStatus.COLLECTED));
        transitions.put(RepairStatus.REFERRED, EnumSet.of(RepairStatus.COLLECTED));
        transitions.put(RepairStatus.COLLECTED, EnumSet.noneOf(RepairStatus.class));
        return transitions;
    }

    private static String requireText(String value, String fieldName) {
        Objects.requireNonNull(value, fieldName + " must not be null");
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return trimmed;
    }
}
