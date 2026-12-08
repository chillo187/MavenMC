package net.mavenmc.backpacks;

/**
 * The looks of the backpack (rework 2.0, owner decision 2026-12-08): every design is the same backpack with the same
 * slots; designs only change the model. Each design is its own item ({@code <id>_backpack}) so models, worn render
 * and tints stay plain data; switching the design keeps all components (contents, unlocks, name).
 */
public enum BackpackDesign {
    LEATHER("leather"),
    BAMBOO("bamboo"),
    TURTLE_SHELL("turtle_shell"),
    DIAMOND("diamond"),
    NETHERITE("netherite");

    private final String id;

    BackpackDesign(String id) {
        this.id = id;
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
