package edu.cjlu.fixtflow.domain;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * A volunteer who repairs items at the clinic.
 */
public final class Repairer {

    private final String repairerId;
    private final String name;
    private String contact;
    private final Set<Skill> skills;
    private boolean available;

    public Repairer(
            String repairerId,
            String name,
            String contact,
            Set<Skill> skills,
            boolean available
    ) {
        this.repairerId = requireText(repairerId, "repairerId");
        this.name = requireText(name, "name");
        this.contact = requireText(contact, "contact");
        Objects.requireNonNull(skills, "skills must not be null");
        if (skills.isEmpty()) {
            throw new IllegalArgumentException("A repairer must have at least one skill");
        }
        this.skills = Collections.unmodifiableSet(EnumSet.copyOf(skills));
        this.available = available;
    }

    public String getRepairerId() {
        return repairerId;
    }

    public String getName() {
        return name;
    }

    public String getContact() {
        return contact;
    }

    public Set<Skill> getSkills() {
        return skills;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public void updateContact(String contact) {
        this.contact = requireText(contact, "contact");
    }

    public boolean hasSkill(Skill skill) {
        return skill != null && skills.contains(skill);
    }

    public String describeSkills() {
        return skills.stream()
                .map(Skill::name)
                .sorted()
                .collect(Collectors.joining(", "));
    }

    private static String requireText(String value, String fieldName) {
        Objects.requireNonNull(value, fieldName + " must not be null");
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return trimmed;
    }
}
