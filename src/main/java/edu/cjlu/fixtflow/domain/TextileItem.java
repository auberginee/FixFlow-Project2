package edu.cjlu.fixtflow.domain;

/**
 * Textile item accepted for repair.
 */
public final class TextileItem extends RepairItem {

    private final String material;
    private final boolean washable;

    public TextileItem(
            String itemId,
            String description,
            String faultDescription,
            String material,
            boolean washable
    ) {
        super(itemId, description, faultDescription);
        this.material = requireText(material, "material");
        this.washable = washable;
    }

    public String getMaterial() {
        return material;
    }

    public boolean isWashable() {
        return washable;
    }

    @Override
    public Skill getRequiredSkill() {
        return Skill.TEXTILES;
    }

    @Override
    public boolean requiresSafetyCheck() {
        return false;
    }

    @Override
    public String getItemType() {
        return "TEXTILE";
    }

    @Override
    public String getDetailLabel() {
        return "Material";
    }

    @Override
    public String getDetailValue() {
        return material;
    }

    @Override
    public boolean getFlagValue() {
        return washable;
    }
}
