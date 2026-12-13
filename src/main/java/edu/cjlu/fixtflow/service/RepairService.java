package edu.cjlu.fixtflow.service;

import edu.cjlu.fixtflow.domain.RepairJob;
import edu.cjlu.fixtflow.domain.RepairSession;
import edu.cjlu.fixtflow.domain.RepairStatus;
import edu.cjlu.fixtflow.domain.Repairer;
import edu.cjlu.fixtflow.domain.Visitor;
import edu.cjlu.fixtflow.repository.RepairRepository;
import edu.cjlu.fixtflow.repository.RepairSnapshot;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Coordinates FixFlow use cases and owns the transaction boundary.
 */
public final class RepairService {

    private static final Set<RepairStatus> PENDING_SNAPSHOT_STATUSES = Set.of(
            RepairStatus.REGISTERED,
            RepairStatus.TRIAGED,
            RepairStatus.QUEUED,
            RepairStatus.WAITLISTED,
            RepairStatus.ASSIGNED
    );
    private static final Set<RepairStatus> IN_PROGRESS_SNAPSHOT_STATUSES = Set.of(
            RepairStatus.IN_REPAIR,
            RepairStatus.WAITING_FOR_PART
    );
    private static final Set<RepairStatus> COMPLETED_SNAPSHOT_STATUSES = Set.of(
            RepairStatus.COMPLETED,
            RepairStatus.UNREPAIRABLE,
            RepairStatus.REFERRED,
            RepairStatus.COLLECTED
    );

    private final RepairRepository repository;
    private final RepairerMatcher repairerMatcher;
    private final Map<String, Visitor> visitors = new LinkedHashMap<>();
    private final Map<String, Repairer> repairers = new LinkedHashMap<>();
    private final Map<String, RepairSession> sessions = new LinkedHashMap<>();
    private final Map<String, RepairJob> jobs = new LinkedHashMap<>();

    public RepairService(RepairRepository repository, RepairerMatcher repairerMatcher) {
        this.repository = Objects.requireNonNull(repository, "repository must not be null");
        this.repairerMatcher =
                Objects.requireNonNull(repairerMatcher, "repairerMatcher must not be null");
        reload();
    }

    public void reload() {
        RepairSnapshot snapshot = repository.load();
        visitors.clear();
        repairers.clear();
        sessions.clear();
        jobs.clear();
        addAllById(snapshot.visitors(), Visitor::getVisitorId, visitors);
        addAllById(snapshot.repairers(), Repairer::getRepairerId, repairers);
        addAllById(snapshot.sessions(), RepairSession::getSessionId, sessions);
        addAllById(snapshot.jobs(), RepairJob::getJobId, jobs);
    }

    public void addVisitor(Visitor visitor) {
        Objects.requireNonNull(visitor, "visitor must not be null");
        if (visitors.containsKey(visitor.getVisitorId())) {
            throw new IllegalArgumentException(
                    "Visitor ID already exists: " + visitor.getVisitorId()
            );
        }
        visitors.put(visitor.getVisitorId(), visitor);
        persistOrRollback();
    }

    public void addRepairer(Repairer repairer) {
        Objects.requireNonNull(repairer, "repairer must not be null");
        if (repairers.containsKey(repairer.getRepairerId())) {
            throw new IllegalArgumentException(
                    "Repairer ID already exists: " + repairer.getRepairerId()
            );
        }
        repairers.put(repairer.getRepairerId(), repairer);
        persistOrRollback();
    }

    public void setRepairerAvailability(String repairerId, boolean available) {
        requireRepairer(repairerId).setAvailable(available);
        persistOrRollback();
    }

    public void createSession(RepairSession session) {
        Objects.requireNonNull(session, "session must not be null");
        if (sessions.containsKey(session.getSessionId())) {
            throw new IllegalArgumentException(
                    "Session ID already exists: " + session.getSessionId()
            );
        }
        sessions.put(session.getSessionId(), session);
        persistOrRollback();
    }

    public void closeSession(String sessionId) {
        requireSession(sessionId).close();
        persistOrRollback();
    }

    public void registerRepairJob(RepairJob job) {
        Objects.requireNonNull(job, "job must not be null");
        if (jobs.containsKey(job.getJobId())) {
            throw new IllegalArgumentException("Job ID already exists: " + job.getJobId());
        }

        Visitor visitor = requireVisitor(job.getVisitor().getVisitorId());
        RepairSession session = requireSession(job.getSession().getSessionId());
        if (!session.isOpen()) {
            throw new IllegalStateException("The selected repair session is closed");
        }

        visitor.addJobId(job.getJobId());
        job.changeStatus(RepairStatus.TRIAGED);
        if (session.tryAddToQueue(job.getJobId())) {
            job.changeStatus(RepairStatus.QUEUED);
        } else {
            session.addToWaitlist(job.getJobId());
            job.changeStatus(RepairStatus.WAITLISTED);
        }
        jobs.put(job.getJobId(), job);
        persistOrRollback();
    }

    public boolean promoteFromWaitlist(String jobId) {
        RepairJob job = requireJob(jobId);
        if (job.getStatus() != RepairStatus.WAITLISTED) {
            throw new IllegalStateException("Only waitlisted jobs can be promoted");
        }
        RepairSession session = requireSession(job.getSession().getSessionId());
        if (!session.promoteFromWaitlist(jobId)) {
            return false;
        }
        job.changeStatus(RepairStatus.QUEUED);
        persistOrRollback();
        return true;
    }

    public List<Repairer> findEligibleRepairers(String jobId) {
        RepairJob job = requireJob(jobId);
        RepairerMatchingContext context = new RepairerMatchingContext(
                job,
                List.copyOf(repairers.values()),
                List.copyOf(jobs.values())
        );
        return repairerMatcher.findEligible(context);
    }

    public void assignRepairer(String jobId, String repairerId) {
        RepairJob job = requireJob(jobId);
        Repairer repairer = requireRepairer(repairerId);
        boolean eligible = findEligibleRepairers(jobId).stream()
                .anyMatch(candidate -> candidate.getRepairerId().equals(repairerId));
        if (!eligible) {
            throw new IllegalArgumentException("Repairer is not eligible for this job");
        }
        job.assignRepairer(repairer);
        job.changeStatus(RepairStatus.ASSIGNED);
        persistOrRollback();
    }

    public void recordOutcome(String jobId, String note) {
        requireJob(jobId).recordOutcome(note);
        persistOrRollback();
    }

    public void changeJobStatus(String jobId, RepairStatus nextStatus) {
        Objects.requireNonNull(nextStatus, "nextStatus must not be null");
        if (nextStatus == RepairStatus.QUEUED || nextStatus == RepairStatus.WAITLISTED) {
            throw new IllegalArgumentException(
                    "Queue changes must use job registration or waitlist promotion"
            );
        }
        requireJob(jobId).changeStatus(nextStatus);
        persistOrRollback();
    }

    public List<RepairJob> searchJobs(String criteria) {
        return repository.searchJobs(criteria);
    }

    public String generateImpactReport() {
        Map<RepairStatus, Integer> counts = repository.countJobsByStatus();
        StringBuilder report = new StringBuilder();
        report.append("FixFlow impact report").append(System.lineSeparator());
        report.append("Total repair jobs: ").append(jobs.size()).append(System.lineSeparator());
        for (RepairStatus status : RepairStatus.values()) {
            report.append(status)
                    .append(": ")
                    .append(counts.getOrDefault(status, 0))
                    .append(System.lineSeparator());
        }
        int fixedItems = counts.getOrDefault(RepairStatus.COMPLETED, 0)
                + counts.getOrDefault(RepairStatus.COLLECTED, 0);
        report.append("Items fixed: ").append(fixedItems).append(System.lineSeparator());
        report.append("Open clinic sessions: ")
                .append(sessions.values().stream().filter(RepairSession::isOpen).count());
        return report.toString();
    }

    public Map<RepairStatus, Integer> getStatusCounts() {
        return repository.countJobsByStatus();
    }

    public OverviewSummary getOverviewSummary() {
        int pending = jobs.values().stream()
                .filter(job -> PENDING_SNAPSHOT_STATUSES.contains(job.getStatus()))
                .mapToInt(ignored -> 1)
                .sum();
        int inProgress = jobs.values().stream()
                .filter(job -> IN_PROGRESS_SNAPSHOT_STATUSES.contains(job.getStatus()))
                .mapToInt(ignored -> 1)
                .sum();
        int completed = jobs.values().stream()
                .filter(job -> COMPLETED_SNAPSHOT_STATUSES.contains(job.getStatus()))
                .mapToInt(ignored -> 1)
                .sum();
        int unassigned = jobs.values().stream()
                .filter(job -> job.getAssignedRepairer().isEmpty())
                .mapToInt(ignored -> 1)
                .sum();
        int nearCapacity = (int) sessions.values().stream()
                .filter(RepairSession::isOpen)
                .filter(session -> session.getQueuedJobIds().size() * 5
                        >= session.getCapacity() * 4)
                .count();
        List<RepairJob> recent = jobs.values().stream()
                .sorted((left, right) ->
                        right.getJobId().compareTo(left.getJobId()))
                .limit(6)
                .toList();

        return new OverviewSummary(
                visitors.size(),
                (int) repairers.values().stream()
                        .filter(Repairer::isAvailable)
                        .count(),
                (int) sessions.values().stream()
                        .filter(RepairSession::isOpen)
                        .count(),
                pending,
                pending,
                inProgress,
                completed,
                unassigned,
                nearCapacity,
                recent
        );
    }

    public List<Visitor> getVisitors() {
        return List.copyOf(visitors.values());
    }

    public List<Repairer> getRepairers() {
        return List.copyOf(repairers.values());
    }

    public List<RepairSession> getSessions() {
        return List.copyOf(sessions.values());
    }

    public List<RepairJob> getJobs() {
        return List.copyOf(jobs.values());
    }

    public Optional<RepairJob> findJob(String jobId) {
        return Optional.ofNullable(jobs.get(jobId));
    }

    public String nextJobId() {
        return nextId("J", jobs.keySet());
    }

    public String nextItemId() {
        return nextId(
                "I",
                jobs.values().stream().map(job -> job.getItem().getItemId()).collect(Collectors.toSet())
        );
    }

    public String nextVisitorId() {
        return nextId("V", visitors.keySet());
    }

    public String nextRepairerId() {
        return nextId("R", repairers.keySet());
    }

    public String nextSessionId() {
        return nextId("S", sessions.keySet());
    }

    private void persistOrRollback() {
        RepairSnapshot snapshot = new RepairSnapshot(
                new ArrayList<>(visitors.values()),
                new ArrayList<>(repairers.values()),
                new ArrayList<>(sessions.values()),
                new ArrayList<>(jobs.values())
        );
        try {
            repository.save(snapshot);
        } catch (RuntimeException error) {
            reload();
            throw error;
        }
    }

    private RepairJob requireJob(String jobId) {
        RepairJob job = jobs.get(jobId);
        if (job == null) {
            throw new IllegalArgumentException("Unknown job ID: " + jobId);
        }
        return job;
    }

    private Visitor requireVisitor(String visitorId) {
        Visitor visitor = visitors.get(visitorId);
        if (visitor == null) {
            throw new IllegalArgumentException("Unknown visitor ID: " + visitorId);
        }
        return visitor;
    }

    private Repairer requireRepairer(String repairerId) {
        Repairer repairer = repairers.get(repairerId);
        if (repairer == null) {
            throw new IllegalArgumentException("Unknown repairer ID: " + repairerId);
        }
        return repairer;
    }

    private RepairSession requireSession(String sessionId) {
        RepairSession session = sessions.get(sessionId);
        if (session == null) {
            throw new IllegalArgumentException("Unknown session ID: " + sessionId);
        }
        return session;
    }

    private static String nextId(String prefix, Set<String> existingIds) {
        int maximum = 0;
        for (String id : existingIds) {
            if (id.startsWith(prefix + "-")) {
                try {
                    maximum = Math.max(maximum, Integer.parseInt(id.substring(2)));
                } catch (NumberFormatException ignored) {
                    // Ignore manually entered IDs that do not match the generated format.
                }
            }
        }
        return String.format(Locale.ROOT, "%s-%03d", prefix, maximum + 1);
    }

    private static <T> void addAllById(
            List<T> items,
            Function<T, String> idExtractor,
            Map<String, T> target
    ) {
        for (T item : items) {
            String id = idExtractor.apply(item);
            if (target.putIfAbsent(id, item) != null) {
                throw new IllegalStateException("Duplicate ID loaded from repository: " + id);
            }
        }
    }
}
