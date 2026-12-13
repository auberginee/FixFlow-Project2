package edu.cjlu.fixtflow;

import static org.junit.Assert.assertEquals;

import edu.cjlu.fixtflow.domain.RepairJob;
import edu.cjlu.fixtflow.domain.RepairSession;
import edu.cjlu.fixtflow.domain.Repairer;
import edu.cjlu.fixtflow.domain.Skill;
import edu.cjlu.fixtflow.domain.Visitor;
import edu.cjlu.fixtflow.service.RepairerMatchingContext;
import edu.cjlu.fixtflow.service.RepairService;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Test;

public class RepairerMatcherStrategyTest extends DerbyTestSupport {

    @Test
    public void injectedMatcherOwnsTheCompleteEligibilityPolicy() {
        AtomicReference<RepairerMatchingContext> received = new AtomicReference<>();
        RepairService service = new RepairService(repository, context -> {
            received.set(context);
            return context.repairers().stream()
                    .filter(repairer -> repairer.getRepairerId().equals("R-601"))
                    .toList();
        });
        Visitor visitor = visitor("V-600", "Jia");
        RepairSession session = session("S-600", 1);
        service.addVisitor(visitor);
        service.createSession(session);
        service.addRepairer(repairer("R-600", "Ming", Skill.ELECTRONICS, true));
        service.addRepairer(repairer("R-601", "Lei", Skill.TEXTILES, false));
        RepairJob job = job("J-600", visitor, session);
        service.registerRepairJob(job);

        List<Repairer> eligible = service.findEligibleRepairers(job.getJobId());
        service.assignRepairer(job.getJobId(), eligible.get(0).getRepairerId());

        assertEquals("R-601", eligible.get(0).getRepairerId());
        assertEquals("R-601", job.getAssignedRepairer().orElseThrow().getRepairerId());
        assertEquals(job.getJobId(), received.get().job().getJobId());
        assertEquals(1, received.get().jobs().size());
    }
}
