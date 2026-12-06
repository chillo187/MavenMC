package net.mavenmc.accessories;

/**
 * The accessories and their bonus while worn (spec section 4). Bonuses are vanilla attributes, so tooltips, commands
 * and other mods understand them. A1 registers one accessory per kind; A2 adds the rest of the list.
 */
public enum Accessory {
    DIAMOND_RING("diamond_ring", AccessoryKind.RING, "attack_damage", 1.0, Operation.ADD_VALUE),
    GOLDEN_HEART_NECKLACE("golden_heart_necklace", AccessoryKind.NECKLACE, "max_health", 2.0, Operation.ADD_VALUE),
    GOLDEN_CIRCLET("golden_circlet", AccessoryKind.HEAD_PIECE, "luck", 1.0, Operation.ADD_VALUE),
    DIVING_GOGGLES("diving_goggles", AccessoryKind.GLASSES, "submerged_mining_speed", 1.0,
            Operation.ADD_MULTIPLIED_BASE),
    LEATHER_BELT("leather_belt", AccessoryKind.BELT, "step_height", 0.4, Operation.ADD_VALUE),
    LEATHER_GLOVES("leather_gloves", AccessoryKind.GLOVES, "attack_speed", 0.05, Operation.ADD_MULTIPLIED_TOTAL);

    /** Mirrors the vanilla attribute modifier operations, so this table stays testable without Minecraft. */
    public enum Operation {
        ADD_VALUE, ADD_MULTIPLIED_BASE, ADD_MULTIPLIED_TOTAL
    }

    private final String itemId;
    private final AccessoryKind kind;
    private final String attribute;
    private final double amount;
    private final Operation operation;

    Accessory(String itemId, AccessoryKind kind, String attribute, double amount, Operation operation) {
        this.itemId = itemId;
        this.kind = kind;
        this.attribute = attribute;
        this.amount = amount;
        this.operation = operation;
    }

    /** Item id path in the {@code true_accessories} namespace. */
    public String itemId() {
        return itemId;
    }

    public AccessoryKind kind() {
        return kind;
    }

    /** Vanilla attribute id path (namespace {@code minecraft}). */
    public String attribute() {
        return attribute;
    }

    public double amount() {
        return amount;
    }

    public Operation operation() {
        return operation;
    }
}
