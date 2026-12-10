package edu.cjlu.fixtflow;

import edu.cjlu.fixtflow.database.DatabaseManager;
import edu.cjlu.fixtflow.domain.AppointmentType;
import edu.cjlu.fixtflow.domain.ElectronicItem;
import edu.cjlu.fixtflow.domain.RepairJob;
import edu.cjlu.fixtflow.domain.RepairSession;
import edu.cjlu.fixtflow.domain.Repairer;
import edu.cjlu.fixtflow.domain.Skill;
import edu.cjlu.fixtflow.domain.Visitor;
import edu.cjlu.fixtflow.repository.DerbyRepairRepository;
import edu.cjlu.fixtflow.repository.RepairRepository;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.UUID;
import org.junit.After;
import org.junit.Before;

/**
 * Provides an isolated in-memory Derby database for integration tests.
 */
public abstract class DerbyTestSupport {

    protected DatabaseManager database;
    protected RepairRepository repository;

    @Before
    public final void startDatabase() {
        String databaseName = "fixflow_test_" + UUID.randomUUID().toString().replace("-", "");
        database = new DatabaseManager("jdbc:derby:memory:" + databaseName + ";create=true");
        repository = new DerbyRepairRepository(database);
    }

    @After
    public final void stopDatabase() {
        database.shutdown();
    }

    protected Visitor visitor(String id, String name) {
        return new Visitor(id, name, name.toLowerCase() + "@example.com", "13800000000");
    }

    protected Repairer repairer(String id, String name, Skill skill, boolean available) {
        return new Repairer(
                id,
                name,
                name.toLowerCase() + "@example.com",
                EnumSet.of(skill),
                available
        );
    }

    protected RepairSession session(String id, int capacity) {
        return new RepairSession(
                id,
                LocalDate.of(2026, 12, 20),
                LocalTime.of(13, 0),
                LocalTime.of(17, 0),
                "Student Centre",
                capacity
        );
    }

    protected RepairJob job(String id, Visitor visitor, RepairSession session) {
        return new RepairJob(
                id,
                visitor,
                session,
                new ElectronicItem(
                        "I-" + id,
                        "Desk lamp",
                        "Does not turn on",
                        "220V",
                        false
                ),
                AppointmentType.WALK_IN
        );
    }
}
