package edu.cjlu.fixtflow.service;

import edu.cjlu.fixtflow.domain.RepairJob;
import edu.cjlu.fixtflow.domain.Repairer;
import edu.cjlu.fixtflow.domain.Skill;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Finds available repairers who have the repair item's required skill.
 */
public final class SkillBasedRepairerMatcher implements RepairerMatcher {

    @Override
    public List<Repairer> findEligible(RepairJob job, List<Repairer> repairers) {
        Objects.requireNonNull(job, "job must not be null");
        Objects.requireNonNull(repairers, "repairers must not be null");
        Skill requiredSkill = job.getItem().getRequiredSkill();
        return repairers.stream()
                .filter(Objects::nonNull)
                .filter(Repairer::isAvailable)
                .filter(repairer -> repairer.hasSkill(requiredSkill))
                .sorted(Comparator.comparing(Repairer::getName))
                .toList();
    }
}
