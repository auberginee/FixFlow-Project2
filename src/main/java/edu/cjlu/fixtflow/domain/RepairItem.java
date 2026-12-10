package edu.cjlu.fixtflow.domain;

import java.util.Objects;

/**
 * Base type for portable items accepted by the repair clinic.
 */
public abstract class RepairItem {

    private final String itemId;
    private final String description;
    private String faultDescription;

    protected RepairItem(String itemId, String description, String faultDescription) {
        this.itemId = requireText(itemId, "itemId");
        this.description = requireText(description, "description");
        this.faultDescription = requireText(faultDescription, "faultDescription");
    }

    public String getItemId() {
        return itemId;
    }

    public String getDescription() {
        return description;
    }

    public String getFaultDescription() {
        return faultDescription;
    }

    public void updateFaultDescription(String faultDescription) {
        this.faultDescription = requireText(faultDescription, "faultDescription");
    }

    public abstract Skill getRequiredSkill();

    public abstract boolean requiresSafetyCheck();

    public abstract String getItemType();

    public abstract String getDetailLabel();

    public abstract String getDetailValue();

    public abstract boolean getFlagValue();

    public String getSummary() {
        return itemId + " - " + description + ": " + faultDescription;
    }

    protected static String requireText(String value, String fieldName) {
        Objects.requireNonNull(value, fieldName + " must not be null");
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return trimmed;
    }
}
