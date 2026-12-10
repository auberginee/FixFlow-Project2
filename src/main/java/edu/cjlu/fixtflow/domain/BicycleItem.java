package edu.cjlu.fixtflow.domain;

/**
 * Bicycle item accepted for repair.
 */
public final class BicycleItem extends RepairItem {

    private final String bicycleType;
    private final boolean brakeIssue;

    public BicycleItem(
            String itemId,
            String description,
            String faultDescription,
            String bicycleType,
            boolean brakeIssue
    ) {
        super(itemId, description, faultDescription);
        this.bicycleType = requireText(bicycleType, "bicycleType");
        this.brakeIssue = brakeIssue;
    }

    public String getBicycleType() {
        return bicycleType;
    }

    public boolean hasBrakeIssue() {
        return brakeIssue;
    }

    @Override
    public Skill getRequiredSkill() {
        return Skill.BICYCLES;
    }

    @Override
    public boolean requiresSafetyCheck() {
        return true;
    }

    @Override
    public String getItemType() {
        return "BICYCLE";
    }

    @Override
    public String getDetailLabel() {
        return "Bicycle type";
    }

    @Override
    public String getDetailValue() {
        return bicycleType;
    }

    @Override
    public boolean getFlagValue() {
        return brakeIssue;
    }
}
