package edu.cjlu.fixtflow;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import edu.cjlu.fixtflow.dao.JobRow;
import edu.cjlu.fixtflow.dao.SqlDaoFactory;
import edu.cjlu.fixtflow.domain.AppointmentType;
import edu.cjlu.fixtflow.domain.BicycleItem;
import edu.cjlu.fixtflow.domain.ElectronicItem;
import edu.cjlu.fixtflow.domain.RepairItem;
import edu.cjlu.fixtflow.domain.RepairJob;
import edu.cjlu.fixtflow.domain.RepairSession;
import edu.cjlu.fixtflow.domain.RepairStatus;
import edu.cjlu.fixtflow.domain.Repairer;
import edu.cjlu.fixtflow.domain.Skill;
import edu.cjlu.fixtflow.domain.TextileItem;
import edu.cjlu.fixtflow.domain.Visitor;
import edu.cjlu.fixtflow.repository.RepairSnapshot;
import java.sql.Connection;
import java.util.EnumSet;
import java.util.List;
import org.junit.Test;

public class RepairPersistenceTest extends DerbyTestSupport {

    @Test
    public void savesAndReloadsAllItemTypesAndRelationships() {
        Visitor visitor = visitor("V-001", "An");
        RepairSession session = session("S-001", 3);
        Repairer electronics = repairer("R-001", "Zhang", Skill.ELECTRONICS, true);
        Repairer textiles = repairer("R-002", "Liu", Skill.TEXTILES, true);
        Repairer bicycles = repairer("R-003", "Chen", Skill.BICYCLES, true);

        RepairItem lamp = new ElectronicItem(
                "I-001", "Desk lamp", "No power", "220V", false
        );
        RepairItem coat = new TextileItem(
                "I-002", "Winter coat", "Torn lining", "Wool", false
        );
        RepairItem bike = new BicycleItem(
                "I-003", "Commuter bike", "Brake rubs", "City", true
        );
        List<RepairJob> jobs = List.of(
                queuedJob("J-001", visitor, session, lamp),
                queuedJob("J-002", visitor, session, coat),
                queuedJob("J-003", visitor, session, bike)
        );

        repository.save(new RepairSnapshot(
                List.of(visitor),
                List.of(electronics, textiles, bicycles),
                List.of(session),
                jobs
        ));

        var loaded = repository.load();
        assertEquals(1, loaded.visitors().size());
        assertEquals(3, loaded.repairers().size());
        assertEquals(3, loaded.jobs().size());
        assertEquals(3, loaded.sessions().get(0).getQueuedJobIds().size());
        assertEquals(3, loaded.visitors().get(0).getJobIds().size());
        assertTrue(loaded.jobs().stream().anyMatch(
                job -> job.getItem() instanceof ElectronicItem
        ));
        assertTrue(loaded.jobs().stream().anyMatch(
                job -> job.getItem() instanceof TextileItem
        ));
        assertTrue(loaded.jobs().stream().anyMatch(
                job -> job.getItem() instanceof BicycleItem
        ));
    }

    @Test
    public void daoSearchAndStatusCountsQueryTheDatabase() throws Exception {
        Visitor visitor = visitor("V-010", "Mei");
        RepairSession session = session("S-010", 4);
        RepairJob first = queuedJob(
                "J-010",
                visitor,
                session,
                new ElectronicItem("I-010", "Radio", "Static only", "220V", false)
        );
        RepairJob second = queuedJob(
                "J-011",
                visitor,
                session,
                new TextileItem("I-011", "Backpack", "Broken zip", "Nylon", true)
        );
        repository.save(new RepairSnapshot(
                List.of(visitor),
                List.of(),
                List.of(session),
                List.of(first, second)
        ));

        try (Connection connection = database.getConnection()) {
            SqlDaoFactory factory = new SqlDaoFactory(connection);
            List<JobRow> matches = factory.jobs().search("Backpack");
            assertEquals(1, matches.size());
            assertEquals("J-011", matches.get(0).jobId());
            assertEquals(
                    2,
                    factory.jobs().countByStatus().get(RepairStatus.QUEUED).intValue()
            );
            assertNotNull(factory.visitors().findById("V-010").orElse(null));
        }
    }

    @Test
    public void daoSearchFindsJobsByVisitorName() throws Exception {
        Visitor visitor = visitor("V-012", "Mei");
        RepairSession session = session("S-012", 2);
        RepairJob job = queuedJob(
                "J-012",
                visitor,
                session,
                new ElectronicItem("I-012", "Radio", "No sound", "220V", false)
        );
        repository.save(new RepairSnapshot(
                List.of(visitor),
                List.of(),
                List.of(session),
                List.of(job)
        ));

        try (Connection connection = database.getConnection()) {
            List<JobRow> matches = new SqlDaoFactory(connection).jobs().search("Mei");
            assertEquals(1, matches.size());
            assertEquals("J-012", matches.get(0).jobId());
        }
    }

    @Test
    public void repositoryRoundTripsRepairerSkills() {
        Repairer repairer = new Repairer(
                "R-030",
                "Ming",
                "ming@example.com",
                EnumSet.of(Skill.BICYCLES, Skill.ELECTRONICS, Skill.TEXTILES),
                true
        );
        repository.save(new RepairSnapshot(
                List.of(),
                List.of(repairer),
                List.of(),
                List.of()
        ));

        Repairer loaded = repository.load().repairers().get(0);

        assertTrue(loaded.getSkills().contains(Skill.BICYCLES));
        assertTrue(loaded.getSkills().contains(Skill.ELECTRONICS));
        assertTrue(loaded.getSkills().contains(Skill.TEXTILES));
    }

    @Test
    public void repositorySaveUpdatesExistingRowsAndRemovesMissingRows() {
        Visitor original = visitor("V-040", "Original");
        Visitor renamed = new Visitor(
                "V-040",
                "Renamed",
                "renamed@example.com",
                "13900000000"
        );
        repository.save(new RepairSnapshot(
                List.of(original),
                List.of(),
                List.of(),
                List.of()
        ));

        repository.save(new RepairSnapshot(
                List.of(renamed),
                List.of(),
                List.of(),
                List.of()
        ));
        assertEquals("Renamed", repository.load().visitors().get(0).getName());

        repository.save(new RepairSnapshot(List.of(), List.of(), List.of(), List.of()));
        assertTrue(repository.load().visitors().isEmpty());
    }

    @Test
    public void repositorySaveIsAtomicWhenForeignKeyIsInvalid() {
        Visitor visitor = visitor("V-020", "Tao");
        RepairSession session = session("S-020", 2);
        RepairJob valid = queuedJob(
                "J-020",
                visitor,
                session,
                new ElectronicItem("I-020", "Fan", "Noise", "220V", false)
        );
        repository.save(new RepairSnapshot(
                List.of(visitor),
                List.of(),
                List.of(session),
                List.of(valid)
        ));

        RepairJob invalid = RepairJob.restore(
                "J-021",
                visitor,
                session,
                new ElectronicItem("I-021", "Clock", "Stops", "1.5V", true),
                AppointmentType.BOOKED,
                RepairStatus.ASSIGNED,
                repairer("R-MISSING", "Missing", Skill.ELECTRONICS, true),
                ""
        );

        assertThrows(
                RuntimeException.class,
                () -> repository.save(new RepairSnapshot(
                    List.of(visitor),
                    List.of(),
                    List.of(session),
                    List.of(valid, invalid)
                ))
        );

        assertEquals(1, repository.load().jobs().size());
    }

    @Test
    public void reloadsHistoricalQueueMembershipForClosedSessions() {
        Visitor visitor = visitor("V-050", "Lin");
        RepairSession session = session("S-050", 1);
        RepairJob queued = queuedJob(
                "J-050",
                visitor,
                session,
                new ElectronicItem("I-050", "Kettle", "No power", "220V", false)
        );
        RepairJob waitlisted = RepairJob.restore(
                "J-051",
                visitor,
                session,
                new TextileItem("I-051", "Jacket", "Broken zip", "Nylon", true),
                AppointmentType.WALK_IN,
                RepairStatus.WAITLISTED,
                null,
                ""
        );
        visitor.addJobId(waitlisted.getJobId());
        session.addToWaitlist(waitlisted.getJobId());
        session.close();

        repository.save(new RepairSnapshot(
                List.of(visitor),
                List.of(),
                List.of(session),
                List.of(queued, waitlisted)
        ));

        RepairSession loaded = repository.load().sessions().get(0);
        assertEquals(false, loaded.isOpen());
        assertTrue(loaded.getQueuedJobIds().contains("J-050"));
        assertTrue(loaded.getWaitlistedJobIds().contains("J-051"));
    }

    private static RepairJob queuedJob(
            String jobId,
            Visitor visitor,
            RepairSession session,
            RepairItem item
    ) {
        RepairJob job = RepairJob.restore(
                jobId,
                visitor,
                session,
                item,
                AppointmentType.WALK_IN,
                RepairStatus.QUEUED,
                null,
                ""
        );
        visitor.addJobId(jobId);
        session.tryAddToQueue(jobId);
        return job;
    }
}
