package edu.cjlu.fixtflow.service;

import edu.cjlu.fixtflow.domain.RepairJob;
import edu.cjlu.fixtflow.domain.Repairer;
import edu.cjlu.fixtflow.domain.RepairStatus;
import edu.cjlu.fixtflow.domain.Skill;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Finds available repairers who have the required skill and no active assignment.
 */
public final class SkillBasedRepairerMatcher implements RepairerMatcher {

    private static final Set<RepairStatus> ACTIVE_ASSIGNMENT_STATUSES = Set.of(
            RepairStatus.ASSIGNED,
            RepairStatus.IN_REPAIR,
            RepairStatus.WAITING_FOR_PART
    );

    @Override
    public List<Repairer> findEligible(RepairerMatchingContext context) {
        Objects.requireNonNull(context, "context must not be null");
        Skill requiredSkill = context.job().getItem().getRequiredSkill();
        Set<String> activeRepairerIds = context.jobs().stream()
                .filter(candidate -> ACTIVE_ASSIGNMENT_STATUSES.contains(candidate.getStatus()))
                .map(RepairJob::getAssignedRepairer)
                .flatMap(Optional::stream)
                .map(Repairer::getRepairerId)
                .collect(Collectors.toSet());

        return context.repairers().stream()
                .filter(Objects::nonNull)
                .filter(Repairer::isAvailable)
                .filter(repairer -> repairer.hasSkill(requiredSkill))
                .filter(repairer -> !activeRepairerIds.contains(repairer.getRepairerId()))
                .sorted(Comparator.comparing(Repairer::getName))
                .toList();
    }
}
