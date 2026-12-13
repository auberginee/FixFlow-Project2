package edu.cjlu.fixtflow.repository;

import edu.cjlu.fixtflow.dao.JobRow;
import edu.cjlu.fixtflow.domain.BicycleItem;
import edu.cjlu.fixtflow.domain.ElectronicItem;
import edu.cjlu.fixtflow.domain.RepairItem;
import edu.cjlu.fixtflow.domain.RepairJob;
import edu.cjlu.fixtflow.domain.RepairSession;
import edu.cjlu.fixtflow.domain.RepairStatus;
import edu.cjlu.fixtflow.domain.Repairer;
import edu.cjlu.fixtflow.domain.TextileItem;
import edu.cjlu.fixtflow.domain.Visitor;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Maps repair jobs between their flat database rows and domain aggregate.
 */
final class RepairJobMapper {

    private RepairJobMapper() {
    }

    static JobRow toRow(RepairJob job) {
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

    static List<RepairJob> restoreJobs(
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
            Function<T, String> idExtractor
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
