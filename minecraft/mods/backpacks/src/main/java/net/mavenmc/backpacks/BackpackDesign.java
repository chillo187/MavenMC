package net.mavenmc.backpacks;

/**
 * The looks of the backpack (rework 2.0, owner decision 2026-12-08): every design is the same backpack with the same
 * slots; designs only change the model. Each design is its own item ({@code <id>_backpack}) so models, worn render
 * and tints stay plain data; switching the design keeps all components (contents, unlocks, name). Designs are
 * unlocked per player (R4): Leather – craft a backpack; Bamboo – feed 10 different pandas
 * with bamboo (owner decision 2026-12-09); Turtle Shell – craft a turtle
 * shell; Diamond – mine 30 diamond ore; Netherite – get a netherite ingot.
 */
public enum BackpackDesign {
    LEATHER("leather", 1),
    BAMBOO("bamboo", 10),
    TURTLE_SHELL("turtle_shell", 1),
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
