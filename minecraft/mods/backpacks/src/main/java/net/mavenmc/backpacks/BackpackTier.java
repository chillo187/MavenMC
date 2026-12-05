package net.mavenmc.backpacks;

/**
 * The five backpack tiers (owner decision 2026-12-05). Higher tier = more rows; each tier above leather is made at
 * the smithing table from the tier below plus its material, keeping the contents.
 */
public enum BackpackTier {
    LEATHER("leather", 2, null, false),
    BAMBOO("bamboo", 3, "minecraft:bamboo", false),
    TURTLE_SHELL("turtle_shell", 4, "minecraft:turtle_scute", false),
    DIAMOND("diamond", 5, "minecraft:diamond", false),
    NETHERITE("netherite", 6, "minecraft:netherite_ingot", true);

    private final String id;
    private final int rows;
    private final String upgradeMaterial;
    private final boolean fireResistant;

    BackpackTier(String id, int rows, String upgradeMaterial, boolean fireResistant) {
        this.id = id;
        this.rows = rows;
        this.upgradeMaterial = upgradeMaterial;
        this.fireResistant = fireResistant;
    }

    /** Tier id, also the item id prefix ({@code <id>_backpack}). */
    public String id() {
        return id;
    }

    /** Item id of the backpack of this tier. */
    public String itemId() {
        return id + "_backpack";
    }

    /** Rows of nine slots. */
    public int rows() {
        return rows;
    }

    /** Number of slots. */
    public int slots() {
        return rows * 9;
    }

    /** Smithing addition that turns the previous tier into this one, or {@code null} for the crafted first tier. */
    public String upgradeMaterial() {
        return upgradeMaterial;
    }

    /** Netherite: survives fire and lava like all netherite items. */
    public boolean fireResistant() {
        return fireResistant;
    }

    /** The tier this one is upgraded from, or {@code null} for leather. */
    public BackpackTier previous() {
        return ordinal() == 0 ? null : values()[ordinal() - 1];
    }
}
