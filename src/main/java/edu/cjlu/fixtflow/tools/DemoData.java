package edu.cjlu.fixtflow.tools;

import edu.cjlu.fixtflow.domain.AppointmentType;
import edu.cjlu.fixtflow.domain.BicycleItem;
import edu.cjlu.fixtflow.domain.ElectronicItem;
import edu.cjlu.fixtflow.domain.RepairJob;
import edu.cjlu.fixtflow.domain.RepairSession;
import edu.cjlu.fixtflow.domain.RepairStatus;
import edu.cjlu.fixtflow.domain.Repairer;
import edu.cjlu.fixtflow.domain.Skill;
import edu.cjlu.fixtflow.domain.TextileItem;
import edu.cjlu.fixtflow.domain.Visitor;
import edu.cjlu.fixtflow.service.RepairService;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;

/**
 * Creates a realistic starting data set for screenshots and manual demonstrations.
 */
public final class DemoData {

    private DemoData() {
    }

    public static void populate(RepairService service) {
        if (!service.getVisitors().isEmpty() || !service.getJobs().isEmpty()) {
            return;
        }

        Visitor an = new Visitor("V-001", "An Li", "an.li@example.com", "138-0000-1001");
        Visitor mei = new Visitor("V-002", "Mei Chen", "mei.chen@example.com", "138-0000-1002");
        Visitor peng = new Visitor("V-003", "Peng Wu", "peng.wu@example.com", "138-0000-1003");
        service.addVisitor(an);
        service.addVisitor(mei);
        service.addVisitor(peng);

        service.addRepairer(new Repairer(
                "R-001", "Zhang Wei", "zhang.wei@example.com",
                EnumSet.of(Skill.ELECTRONICS), true
        ));
        service.addRepairer(new Repairer(
                "R-002", "Liu Fang", "liu.fang@example.com",
                EnumSet.of(Skill.TEXTILES), true
        ));
        service.addRepairer(new Repairer(
                "R-003", "Chen Rui", "chen.rui@example.com",
                EnumSet.of(Skill.BICYCLES), true
        ));
        service.addRepairer(new Repairer(
                "R-004", "Sun Jie", "sun.jie@example.com",
                EnumSet.of(Skill.ELECTRONICS, Skill.BICYCLES), true
        ));

        RepairSession first = new RepairSession(
                "S-001",
                LocalDate.now().plusDays(1),
                LocalTime.of(13, 0),
                LocalTime.of(17, 0),
                "Student Centre - Workshop A",
                1
        );
        RepairSession second = new RepairSession(
                "S-002",
                LocalDate.now().plusDays(3),
                LocalTime.of(9, 0),
                LocalTime.of(13, 0),
                "Library - Ground Floor",
                3
        );
        service.createSession(first);
        service.createSession(second);

        register(service, new RepairJob(
                "J-001",
                an,
                first,
                new ElectronicItem("I-001", "Desk lamp", "Does not switch on", "220V", false),
                AppointmentType.WALK_IN
        ));
        register(service, new RepairJob(
                "J-002",
                mei,
                first,
                new TextileItem("I-002", "Winter coat", "Torn sleeve lining", "Wool", false),
                AppointmentType.BOOKED
        ));
        register(service, new RepairJob(
                "J-003",
                peng,
                second,
                new BicycleItem("I-003", "City bicycle", "Rear brake rubs", "City", true),
                AppointmentType.WALK_IN
        ));
        service.assignRepairer("J-003", "R-003");
        service.changeJobStatus("J-003", RepairStatus.IN_REPAIR);

        register(service, new RepairJob(
                "J-004",
                an,
                second,
                new ElectronicItem("I-004", "Table fan", "Bearing noise", "220V", false),
                AppointmentType.FOLLOW_UP
        ));
        service.assignRepairer("J-004", "R-004");
        service.changeJobStatus("J-004", RepairStatus.IN_REPAIR);
        service.recordOutcome("J-004", "Cleaned and lubricated the fan bearing.");
        service.changeJobStatus("J-004", RepairStatus.COMPLETED);

        register(service, new RepairJob(
                "J-005",
                mei,
                second,
                new TextileItem("I-005", "School backpack", "Main zipper has separated", "Nylon", true),
                AppointmentType.BOOKED
        ));
    }

    private static void register(RepairService service, RepairJob job) {
        service.registerRepairJob(job);
    }
}
