package edu.cjlu.fixtflow.repository;

import edu.cjlu.fixtflow.dao.JobRow;
import edu.cjlu.fixtflow.dao.RepairJobDao;
import edu.cjlu.fixtflow.dao.RepairSessionDao;
import edu.cjlu.fixtflow.dao.RepairerDao;
import edu.cjlu.fixtflow.dao.SqlDaoFactory;
import edu.cjlu.fixtflow.dao.VisitorDao;
import edu.cjlu.fixtflow.database.DatabaseManager;
import edu.cjlu.fixtflow.domain.AppointmentType;
import edu.cjlu.fixtflow.domain.BicycleItem;
import edu.cjlu.fixtflow.domain.ElectronicItem;
import edu.cjlu.fixtflow.domain.RepairItem;
import edu.cjlu.fixtflow.domain.RepairJob;
import edu.cjlu.fixtflow.domain.RepairSession;
import edu.cjlu.fixtflow.domain.RepairStatus;
import edu.cjlu.fixtflow.domain.Repairer;
import edu.cjlu.fixtflow.domain.TextileItem;
import edu.cjlu.fixtflow.domain.Visitor;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Transactional Derby repository facade that delegates to focused DAOs.
 */
public final class DerbyRepairRepository implements RepairRepository {

    private final DatabaseManager databaseManager;

    public DerbyRepairRepository(DatabaseManager databaseManager) {
        this.databaseManager = Objects.requireNonNull(
                databaseManager,
                "databaseManager must not be null"
        );
        databaseManager.initialize();
    }

    @Override
    public RepairSnapshot load() {
        return inTransaction(() -> {
            try {
                SqlDaoFactory factory = new SqlDaoFactory(
                        currentConnection.get()
                );
                List<Visitor> visitors = factory.visitors().findAll();
                List<Repairer> repairers = factory.repairers().findAll();
                List<RepairSession> sessions = factory.sessions().findAll();
                List<JobRow> rows = factory.jobs().findAll();
                List<RepairJob> jobs = restoreJobs(rows, visitors, repairers, sessions);
                return new RepairSnapshot(visitors, repairers, sessions, jobs);
            } catch (RuntimeException error) {
                throw error;
            }
        });
    }

    @Override
    public void save(RepairSnapshot snapshot) {
        Objects.requireNonNull(snapshot, "snapshot must not be null");
        inTransaction(() -> {
            SqlDaoFactory factory = new SqlDaoFactory(currentConnection.get());

            // Child rows are deleted first to preserve referential integrity.
            factory.jobs().replaceAll(List.of());
            factory.sessions().replaceAll(List.of());
            factory.repairers().replaceAll(List.of());
            factory.visitors().replaceAll(List.of());

            factory.visitors().replaceAll(snapshot.visitors());
            factory.repairers().replaceAll(snapshot.repairers());
            factory.sessions().replaceAll(snapshot.sessions());
            factory.jobs().replaceAll(snapshot.jobs().stream().map(this::toRow).toList());
            return null;
        });
    }

    @Override
    public Map<RepairStatus, Integer> countJobsByStatus() {
        return inTransaction(() -> new SqlDaoFactory(currentConnection.get()).jobs().countByStatus());
    }

    private final ThreadLocal<Connection> currentConnection = new ThreadLocal<>();

    private <T> T inTransaction(Supplier<T> work) {
        try (Connection connection = databaseManager.getConnection()) {
            connection.setAutoCommit(false);
            currentConnection.set(connection);
            try {
                T result = work.get();
                connection.commit();
                return result;
            } catch (RuntimeException error) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    error.addSuppressed(rollbackError);
                }
                throw error;
            } finally {
                currentConnection.remove();
            }
        } catch (SQLException error) {
            throw new IllegalStateException("Database transaction failed", error);
        }
    }

    private JobRow toRow(RepairJob job) {
        RepairItem item = job.getItem();
        return new JobRow(
                job.getJobId(),
                job.getVisitor().getVisitorId(),
                job.getSession().getSessionId(),
                item.getItemType(),
                item.getItemId(),
                item.getDescription(),
                item.getFaultDescription(),
                item.getDetailValue(),
                item.getFlagValue(),
                job.getAppointmentType(),
                job.getStatus(),
                job.getAssignedRepairer().map(Repairer::getRepairerId).orElse(null),
                job.getOutcomeNote()
        );
    }

    private static List<RepairJob> restoreJobs(
            List<JobRow> rows,
            List<Visitor> visitors,
            List<Repairer> repairers,
            List<RepairSession> sessions
    ) {
        Map<String, Visitor> visitorIndex = index(visitors, Visitor::getVisitorId);
        Map<String, Repairer> repairerIndex = index(repairers, Repairer::getRepairerId);
        Map<String, RepairSession> sessionIndex = index(
                sessions,
                RepairSession::getSessionId
        );
        List<RepairJob> jobs = new ArrayList<>();

        for (JobRow row : rows) {
            Visitor visitor = require(visitorIndex, row.visitorId(), "visitor");
            RepairSession session = require(sessionIndex, row.sessionId(), "session");
            Repairer repairer = row.repairerId() == null || row.repairerId().isBlank()
                    ? null
                    : require(repairerIndex, row.repairerId(), "repairer");
            RepairItem item = restoreItem(row);
            RepairJob job = RepairJob.restore(
                    row.jobId(),
                    visitor,
                    session,
                    item,
                    row.appointmentType(),
                    row.status(),
                    repairer,
                    row.outcomeNote()
            );
            visitor.addJobId(job.getJobId());
            restoreSessionMembership(session, job);
            jobs.add(job);
        }
        return jobs;
    }

    private static RepairItem restoreItem(JobRow row) {
        return switch (row.itemType()) {
            case "ELECTRONIC" -> new ElectronicItem(
                    row.itemId(),
                    row.description(),
                    row.faultDescription(),
                    row.extra1(),
                    row.extra2()
            );
            case "TEXTILE" -> new TextileItem(
                    row.itemId(),
                    row.description(),
                    row.faultDescription(),
                    row.extra1(),
                    row.extra2()
            );
            case "BICYCLE" -> new BicycleItem(
                    row.itemId(),
                    row.description(),
                    row.faultDescription(),
                    row.extra1(),
                    row.extra2()
            );
            default -> throw new IllegalArgumentException(
                    "Unknown item type in database: " + row.itemType()
            );
        };
    }

    private static void restoreSessionMembership(RepairSession session, RepairJob job) {
        if (job.getStatus() == RepairStatus.WAITLISTED) {
            session.addToWaitlist(job.getJobId());
        } else if (job.getStatus() != RepairStatus.REGISTERED
                && job.getStatus() != RepairStatus.TRIAGED) {
            if (!session.tryAddToQueue(job.getJobId())) {
                throw new IllegalStateException(
                        "Session " + session.getSessionId() + " is over capacity"
                );
            }
        }
    }

    private static <T> Map<String, T> index(
            List<T> items,
            java.util.function.Function<T, String> idExtractor
    ) {
        Map<String, T> index = new LinkedHashMap<>();
        for (T item : items) {
            if (index.putIfAbsent(idExtractor.apply(item), item) != null) {
                throw new IllegalStateException("Duplicate database ID");
            }
        }
        return index;
    }

    private static <T> T require(Map<String, T> index, String id, String type) {
        T value = index.get(id);
        if (value == null) {
            throw new IllegalArgumentException("Unknown " + type + " ID in database: " + id);
        }
        return value;
    }
}
