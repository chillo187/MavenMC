package net.mavenmc.weapons;

/**
 * Handle materials of bows, longbows and crossbows (spec section 3, owner decision 2026-12-05):
 * stick &lt; bamboo &lt; blaze rod &lt; breeze rod. The stick bow and crossbow are the vanilla items.
 *
 * @param damage arrow damage multiplier
 */
public enum RangedTier {
    STICK("", 1.0F, 384, 465),
    BAMBOO("bamboo_", 1.15F, 500, 600),
    BLAZE("blaze_", 1.3F, 700, 850),
    BREEZE("breeze_", 1.5F, 1000, 1200);

    /** Base damage of vanilla arrows (AbstractArrow's default); tiers multiply it. */
    public static final double ARROW_BASE_DAMAGE = 2.0;

    private final String prefix;
    private final float damage;
    private final int bowDurability;
    private final int crossbowDurability;

    RangedTier(String prefix, float damage, int bowDurability, int crossbowDurability) {
        this.prefix = prefix;
        this.damage = damage;
        this.bowDurability = bowDurability;
        this.crossbowDurability = crossbowDurability;
    }

    /** Id prefix, e.g. {@code blaze_} ({@code blaze_bow}); empty for the stick tier. */
    public String prefix() {
        return prefix;
    }

    public float damage() {
        return damage;
    }

    public int bowDurability() {
        return bowDurability;
    }

    public int crossbowDurability() {
        return crossbowDurability;
    }
}
