package edu.cjlu.fixtflow;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import edu.cjlu.fixtflow.domain.BicycleItem;
import edu.cjlu.fixtflow.domain.ElectronicItem;
import edu.cjlu.fixtflow.domain.RepairJob;
import edu.cjlu.fixtflow.domain.RepairSession;
import edu.cjlu.fixtflow.domain.RepairStatus;
import edu.cjlu.fixtflow.domain.Repairer;
import edu.cjlu.fixtflow.domain.Skill;
import edu.cjlu.fixtflow.domain.Visitor;
import edu.cjlu.fixtflow.service.RepairService;
import edu.cjlu.fixtflow.service.SkillBasedRepairerMatcher;
import org.junit.Test;

public class RepairServiceRulesTest extends DerbyTestSupport {

    @Test
    public void queuesFirstJobAndWaitlistsSecondWhenSessionIsFull() {
        RepairService service = new RepairService(repository, new SkillBasedRepairerMatcher());
        Visitor visitor = visitor("V-100", "An");
        RepairSession session = session("S-100", 1);
        service.addVisitor(visitor);
        service.createSession(session);

        RepairJob first = job("J-100", visitor, session);
        RepairJob second = job("J-101", visitor, session);
        service.registerRepairJob(first);
        service.registerRepairJob(second);

        assertEquals(RepairStatus.QUEUED, first.getStatus());
        assertEquals(RepairStatus.WAITLISTED, second.getStatus());
        assertEquals(1, session.getQueuedJobIds().size());
        assertEquals(1, session.getWaitlistedJobIds().size());
    }

    @Test
    public void skillMatchingPreventsUnsafeAssignment() {
        RepairService service = new RepairService(repository, new SkillBasedRepairerMatcher());
        Visitor visitor = visitor("V-110", "Bo");
        RepairSession session = session("S-110", 2);
        service.addVisitor(visitor);
        service.createSession(session);
        service.addRepairer(repairer("R-110", "Zhou", Skill.TEXTILES, true));
        service.addRepairer(repairer("R-111", "Lin", Skill.ELECTRONICS, false));

        RepairJob lamp = job("J-110", visitor, session);
        service.registerRepairJob(lamp);

        assertTrue(service.findEligibleRepairers("J-110").isEmpty());
    }

    @Test
    public void activeRepairerCannotBeAssignedToTwoJobs() {
        RepairService service = new RepairService(repository, new SkillBasedRepairerMatcher());
        Visitor visitor = visitor("V-120", "Ca");
        RepairSession session = session("S-120", 2);
        service.addVisitor(visitor);
        service.createSession(session);
        service.addRepairer(repairer("R-120", "Wu", Skill.ELECTRONICS, true));

        RepairJob first = job("J-120", visitor, session);
        RepairJob second = job("J-121", visitor, session);
        service.registerRepairJob(first);
        service.registerRepairJob(second);
        service.assignRepairer("J-120", "R-120");

        assertTrue(service.findEligibleRepairers("J-121").isEmpty());
        assertTrue(service.getRepairers().get(0).isAvailable());
    }

    @Test
    public void statusChangesPersistAcrossServiceRestart() {
        RepairService firstService =
                new RepairService(repository, new SkillBasedRepairerMatcher());
        Visitor visitor = visitor("V-130", "Ding");
        RepairSession session = session("S-130", 1);
        firstService.addVisitor(visitor);
        firstService.createSession(session);
        firstService.addRepairer(repairer("R-130", "Qian", Skill.ELECTRONICS, true));
        RepairJob lamp = job("J-130", visitor, session);
        firstService.registerRepairJob(lamp);
        firstService.assignRepairer("J-130", "R-130");
        firstService.changeJobStatus("J-130", RepairStatus.IN_REPAIR);
        firstService.recordOutcome("J-130", "Replaced the power switch.");
        firstService.changeJobStatus("J-130", RepairStatus.COMPLETED);

        RepairService restarted =
                new RepairService(repository, new SkillBasedRepairerMatcher());
        RepairJob reloaded = restarted.findJob("J-130").orElseThrow();

        assertEquals(RepairStatus.COMPLETED, reloaded.getStatus());
        assertEquals("R-130", reloaded.getAssignedRepairer().orElseThrow().getRepairerId());
        assertEquals("Replaced the power switch.", reloaded.getOutcomeNote());
        assertTrue(restarted.generateImpactReport().contains("Items fixed: 1"));
    }

    @Test
    public void bicycleJobExposesSafetyFlagAndRequiredSkill() {
        BicycleItem item = new BicycleItem(
                "I-200", "Road bike", "Brakes rub", "Road", true
        );
        assertEquals(Skill.BICYCLES, item.getRequiredSkill());
        assertTrue(item.requiresSafetyCheck());
        assertTrue(item.hasBrakeIssue());
    }

    @Test
    public void buildsOverviewSummaryAcrossPendingInProgressAndCompleted() {
        RepairService service = new RepairService(repository, new SkillBasedRepairerMatcher());
        Visitor visitor = visitor("V-400", "Hana");
        RepairSession session = session("S-400", 2);
        service.addVisitor(visitor);
        service.createSession(session);
        service.addRepairer(repairer("R-400", "Ming", Skill.ELECTRONICS, true));

        RepairJob job = job("J-400", visitor, session);
        service.registerRepairJob(job);
        var pendingSummary = service.getOverviewSummary();
        assertEquals(1, pendingSummary.totalVisitors());
        assertEquals(1, pendingSummary.availableRepairers());
        assertEquals(1, pendingSummary.openSessions());
        assertEquals(1, pendingSummary.pendingJobs());
        assertEquals(1, pendingSummary.totalJobs());
        assertEquals("J-400", pendingSummary.recentJobs().get(0).getJobId());

        service.assignRepairer("J-400", "R-400");
        service.changeJobStatus("J-400", RepairStatus.IN_REPAIR);
        assertEquals(1, service.getOverviewSummary().inProgressJobs());

        service.recordOutcome("J-400", "Replaced the charging port.");
        service.changeJobStatus("J-400", RepairStatus.COMPLETED);
        assertEquals(1, service.getOverviewSummary().completedJobs());
    }

    @Test
    public void reportsUnassignedJobsAndSessionsNearCapacity() {
        RepairService service = new RepairService(repository, new SkillBasedRepairerMatcher());
        Visitor visitor = visitor("V-410", "Nora");
        RepairSession session = session("S-410", 2);
        service.addVisitor(visitor);
        service.createSession(session);
        service.registerRepairJob(job("J-410", visitor, session));
        service.registerRepairJob(job("J-411", visitor, session));

        var summary = service.getOverviewSummary();
        assertEquals(2, summary.pendingJobs());
        assertEquals(2, summary.unassignedJobs());
        assertEquals(1, summary.sessionsNearCapacity());
    }

    @Test
    public void serviceSearchUsesRepositoryAndFindsVisitorId() {
        RepairService service = new RepairService(repository, new SkillBasedRepairerMatcher());
        Visitor visitor = visitor("V-500", "Iris");
        RepairSession session = session("S-500", 2);
        service.addVisitor(visitor);
        service.createSession(session);
        service.registerRepairJob(job("J-500", visitor, session));

        var matches = service.searchJobs("V-500");

        assertEquals(1, matches.size());
        assertEquals("J-500", matches.get(0).getJobId());
    }
}
