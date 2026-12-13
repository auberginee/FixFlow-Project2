package edu.cjlu.fixtflow.repository;

import edu.cjlu.fixtflow.dao.JobRow;
import edu.cjlu.fixtflow.dao.SqlDaoFactory;
import edu.cjlu.fixtflow.database.DatabaseManager;
import edu.cjlu.fixtflow.domain.RepairJob;
import edu.cjlu.fixtflow.domain.RepairSession;
import edu.cjlu.fixtflow.domain.RepairStatus;
import edu.cjlu.fixtflow.domain.Repairer;
import edu.cjlu.fixtflow.domain.Visitor;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Derby repository facade that coordinates focused DAOs in one transaction.
 */
public final class DerbyRepairRepository implements RepairRepository {

    private final DerbyTransactionExecutor transactionExecutor;

    public DerbyRepairRepository(DatabaseManager databaseManager) {
        Objects.requireNonNull(
                databaseManager,
                "databaseManager must not be null"
        );
        databaseManager.initialize();
        this.transactionExecutor = new DerbyTransactionExecutor(databaseManager);
    }

    @Override
    public RepairSnapshot load() {
        return transactionExecutor.execute(connection -> {
            SqlDaoFactory factory = new SqlDaoFactory(connection);
            List<Visitor> visitors = factory.visitors().findAll();
            List<Repairer> repairers = factory.repairers().findAll();
            List<RepairSession> sessions = factory.sessions().findAll();
            List<JobRow> rows = factory.jobs().findAll();
            List<RepairJob> jobs = RepairJobMapper.restoreJobs(
                    rows,
                    visitors,
                    repairers,
                    sessions
            );
            return new RepairSnapshot(visitors, repairers, sessions, jobs);
        });
    }

    @Override
    public void save(RepairSnapshot snapshot) {
        Objects.requireNonNull(snapshot, "snapshot must not be null");
        transactionExecutor.execute(connection -> {
            SqlDaoFactory factory = new SqlDaoFactory(connection);
            RepairSnapshotSynchronizer.synchronize(factory, snapshot);
            return null;
        });
    }

    @Override
    public List<RepairJob> searchJobs(String criteria) {
        return transactionExecutor.execute(connection -> {
            SqlDaoFactory factory = new SqlDaoFactory(connection);
            List<JobRow> rows = factory.jobs().search(criteria);
            if (rows.isEmpty()) {
                return List.of();
            }
            List<Visitor> visitors = factory.visitors().findAll();
            List<Repairer> repairers = factory.repairers().findAll();
            List<RepairSession> sessions = factory.sessions().findAll();
            return RepairJobMapper.restoreJobs(rows, visitors, repairers, sessions);
        });
    }

    @Override
    public Map<RepairStatus, Integer> countJobsByStatus() {
        return transactionExecutor.execute(
                connection -> new SqlDaoFactory(connection).jobs().countByStatus()
        );
    }
}
