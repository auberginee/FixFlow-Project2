package edu.cjlu.fixtflow.domain;

/**
 * Electronic item accepted for repair.
 */
public final class ElectronicItem extends RepairItem {

    private final String voltageClass;
    private final boolean batteryPresent;

    public ElectronicItem(
            String itemId,
            String description,
            String faultDescription,
            String voltageClass,
            boolean batteryPresent
    ) {
        super(itemId, description, faultDescription);
        this.voltageClass = requireText(voltageClass, "voltageClass");
        this.batteryPresent = batteryPresent;
    }

    public String getVoltageClass() {
        return voltageClass;
    }

    public boolean hasBattery() {
        return batteryPresent;
    }

    @Override
    public Skill getRequiredSkill() {
        return Skill.ELECTRONICS;
    }

    @Override
    public boolean requiresSafetyCheck() {
        return true;
    }

    @Override
    public String getItemType() {
        return "ELECTRONIC";
    }

    @Override
    public String getDetailLabel() {
        return "Voltage class";
    }

    @Override
    public String getDetailValue() {
        return voltageClass;
    }

    @Override
    public boolean getFlagValue() {
        return batteryPresent;
    }
}
