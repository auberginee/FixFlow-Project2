package edu.cjlu.fixtflow;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import edu.cjlu.fixtflow.domain.AppointmentType;
import edu.cjlu.fixtflow.domain.ElectronicItem;
import edu.cjlu.fixtflow.domain.RepairJob;
import edu.cjlu.fixtflow.domain.RepairSession;
import edu.cjlu.fixtflow.domain.RepairStatus;
import edu.cjlu.fixtflow.domain.Visitor;
import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.Test;

public class RepairLifecycleTest {

    @Test
    public void rejectsTransitionThatSkipsRepairAssignment() {
        Visitor visitor = new Visitor("V-300", "Eve", "eve@example.com", "123");
        RepairSession session = new RepairSession(
                "S-300",
                LocalDate.of(2026, 12, 20),
                LocalTime.of(9, 0),
                LocalTime.of(12, 0),
                "Library",
                2
        );
        RepairJob job = new RepairJob(
                "J-300",
                visitor,
                session,
                new ElectronicItem("I-300", "Lamp", "No light", "220V", false),
                AppointmentType.BOOKED
        );
        job.changeStatus(RepairStatus.TRIAGED);
        job.changeStatus(RepairStatus.QUEUED);

        assertThrows(
                IllegalStateException.class,
                () -> job.changeStatus(RepairStatus.COMPLETED)
        );
        assertEquals(RepairStatus.QUEUED, job.getStatus());
    }

    @Test
    public void finalOutcomeRequiresAnOutcomeNote() {
        Visitor visitor = new Visitor("V-310", "Finn", "finn@example.com", "456");
        RepairSession session = new RepairSession(
                "S-310",
                LocalDate.of(2026, 12, 21),
                LocalTime.of(9, 0),
                LocalTime.of(12, 0),
                "Library",
                2
        );
        RepairJob job = RepairJob.restore(
                "J-310",
                visitor,
                session,
                new ElectronicItem("I-310", "Fan", "Noise", "220V", false),
                AppointmentType.WALK_IN,
                RepairStatus.IN_REPAIR,
                new edu.cjlu.fixtflow.domain.Repairer(
                        "R-310",
                        "Kai",
                        "kai@example.com",
                        java.util.EnumSet.of(edu.cjlu.fixtflow.domain.Skill.ELECTRONICS),
                        true
                ),
                ""
        );

        assertThrows(
                IllegalStateException.class,
                () -> job.changeStatus(RepairStatus.COMPLETED)
        );
    }
}
