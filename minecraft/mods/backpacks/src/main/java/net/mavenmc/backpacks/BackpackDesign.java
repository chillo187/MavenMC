package net.mavenmc.backpacks;

/**
 * The looks of the backpack (rework 2.0, owner decision 2026-12-08): every design is the same backpack with the same
 * slots; designs only change the model. Each design is its own item ({@code <id>_backpack}) so models, worn render
 * and tints stay plain data; switching the design keeps all components (contents, unlocks, name). Designs are
 * unlocked per player (R4, {@link DesignUnlocks}). Ten more designs with their unlock challenges come from the Backpacked
 * mod (owner decision 2026-12-09); Bamboo and Turtle Shell use the Backpacked models too. The order is the order in
 * "Customise backpack".
 */
public enum BackpackDesign {
    LEATHER("leather", 1),
    VINTAGE("vintage", BackpackSlots.MAX),
    CARDBOARD_BOX("cardboard_box", 100),
    BAMBOO("bamboo", 10),
    SHEEP_PLUSH("sheep_plush", 10),
    HONEY_JAR("honey_jar", 1),
    TRASH_CAN("trash_can", 10),
    TURTLE_SHELL("turtle_shell", 1),
    MINI_CHEST("mini_chest", 1),
    WANDERING_BAG("wandering_bag", 1),
    PIGLIN_PACK("piglin_pack", 5),
    ROCKET("rocket", 1000),
    END_CRYSTAL("end_crystal", 1),
    DIAMOND("diamond", 30),
    NETHERITE("netherite", 1);

    private final String id;
    private final int target;

    BackpackDesign(String id, int target) {
        this.id = id;
        this.target = target;
    }

    /** Progress needed to unlock the design (see {@link DesignUnlocks}). */
    public int target() {
        return target;
    }

    /** Design id, also the item id prefix ({@code <id>_backpack}). */
    public String id() {
        return id;
    }

    /** Item id of the backpack in this design. */
    public String itemId() {
        return id + "_backpack";
    }
}
