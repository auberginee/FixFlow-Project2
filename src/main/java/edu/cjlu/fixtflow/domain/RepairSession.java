package edu.cjlu.fixtflow.domain;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/**
 * A scheduled repair clinic session with a fixed queue capacity.
 */
public final class RepairSession {

    private final String sessionId;
    private final LocalDate date;
    private final LocalTime startTime;
    private final LocalTime endTime;
    private final String location;
    private final int capacity;
    private boolean open = true;
    private final Set<String> queuedJobIds = new LinkedHashSet<>();
    private final Set<String> waitlistedJobIds = new LinkedHashSet<>();

    public RepairSession(
            String sessionId,
            LocalDate date,
            LocalTime startTime,
            LocalTime endTime,
            String location,
            int capacity
    ) {
        this.sessionId = requireText(sessionId, "sessionId");
        this.date = Objects.requireNonNull(date, "date must not be null");
        this.startTime = Objects.requireNonNull(startTime, "startTime must not be null");
        this.endTime = Objects.requireNonNull(endTime, "endTime must not be null");
        this.location = requireText(location, "location");
        if (!endTime.isAfter(startTime)) {
            throw new IllegalArgumentException("End time must be after start time");
        }
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be positive");
        }
        this.capacity = capacity;
    }

    public String getSessionId() {
        return sessionId;
    }

    public LocalDate getDate() {
        return date;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public String getLocation() {
        return location;
    }

    public int getCapacity() {
        return capacity;
    }

    public boolean isFull() {
        return queuedJobIds.size() >= capacity;
    }

    public boolean isOpen() {
        return open;
    }

    public void close() {
        open = false;
    }

    public Set<String> getQueuedJobIds() {
        return Collections.unmodifiableSet(queuedJobIds);
    }

    public Set<String> getWaitlistedJobIds() {
        return Collections.unmodifiableSet(waitlistedJobIds);
    }

    public int getRemainingPlaces() {
        return Math.max(0, capacity - queuedJobIds.size());
    }

    public boolean tryAddToQueue(String jobId) {
        String id = requireText(jobId, "jobId");
        ensureOpenAndNotRegistered(id);
        if (isFull()) {
            return false;
        }
        queuedJobIds.add(id);
        return true;
    }

    public void addToWaitlist(String jobId) {
        String id = requireText(jobId, "jobId");
        ensureOpenAndNotRegistered(id);
        waitlistedJobIds.add(id);
    }

    /**
     * Rebuilds persisted queue membership without applying new-booking rules.
     *
     * <p>Closed sessions still retain their historical queue for reporting and
     * display, so database restoration must be independent of the session's
     * current open state.</p>
     */
    public void restoreQueueMembership(String jobId) {
        String id = requireText(jobId, "jobId");
        ensureNotRegistered(id);
        queuedJobIds.add(id);
    }

    /**
     * Rebuilds persisted waitlist membership without applying new-booking rules.
     */
    public void restoreWaitlistMembership(String jobId) {
        String id = requireText(jobId, "jobId");
        ensureNotRegistered(id);
        waitlistedJobIds.add(id);
    }

    public boolean promoteFromWaitlist(String jobId) {
        String id = requireText(jobId, "jobId");
        if (!open) {
            throw new IllegalStateException("The repair session is closed");
        }
        if (!waitlistedJobIds.contains(id)) {
            throw new IllegalArgumentException("Job is not on this session's waitlist");
        }
        if (isFull()) {
            return false;
        }
        waitlistedJobIds.remove(id);
        queuedJobIds.add(id);
        return true;
    }

    private void ensureOpenAndNotRegistered(String jobId) {
        if (!open) {
            throw new IllegalStateException("The repair session is closed");
        }
        ensureNotRegistered(jobId);
    }

    private void ensureNotRegistered(String jobId) {
        if (queuedJobIds.contains(jobId) || waitlistedJobIds.contains(jobId)) {
            throw new IllegalArgumentException("Job is already registered in this session");
        }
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
