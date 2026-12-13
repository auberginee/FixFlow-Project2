package edu.cjlu.fixtflow.repository;

import edu.cjlu.fixtflow.dao.SqlDaoFactory;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Synchronizes persisted rows with a complete repository snapshot.
 */
final class RepairSnapshotSynchronizer {

    private RepairSnapshotSynchronizer() {
    }

    static void synchronize(SqlDaoFactory factory, RepairSnapshot snapshot) {
        factory.visitors().upsertAll(snapshot.visitors());
        factory.repairers().upsertAll(snapshot.repairers());
        factory.sessions().upsertAll(snapshot.sessions());
        factory.jobs().upsertAll(
                snapshot.jobs().stream().map(RepairJobMapper::toRow).toList()
        );

        factory.jobs().deleteAllNotIn(jobIds(snapshot));
        factory.sessions().deleteAllNotIn(sessionIds(snapshot));
        factory.repairers().deleteAllNotIn(repairerIds(snapshot));
        factory.visitors().deleteAllNotIn(visitorIds(snapshot));
    }

    private static Set<String> visitorIds(RepairSnapshot snapshot) {
        return snapshot.visitors().stream()
                .map(visitor -> visitor.getVisitorId())
                .collect(Collectors.toSet());
    }

    private static Set<String> repairerIds(RepairSnapshot snapshot) {
        return snapshot.repairers().stream()
                .map(repairer -> repairer.getRepairerId())
                .collect(Collectors.toSet());
    }

    private static Set<String> sessionIds(RepairSnapshot snapshot) {
        return snapshot.sessions().stream()
                .map(session -> session.getSessionId())
                .collect(Collectors.toSet());
    }

    private static Set<String> jobIds(RepairSnapshot snapshot) {
        return snapshot.jobs().stream()
                .map(job -> job.getJobId())
                .collect(Collectors.toSet());
    }
}
