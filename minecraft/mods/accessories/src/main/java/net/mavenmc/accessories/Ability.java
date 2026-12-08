package net.mavenmc.accessories;

/**
 * Special abilities of accessories beyond attribute bonuses (owner decision 2026-12-08, ideas and default values from
 * Artifacts, MIT). The behaviour lives in {@link AccessoryAbilities} and a few mixins; the tooltip shows one line per
 * ability ({@code tooltip.true_accessories.ability.<name>}).
 */
public enum Ability {
    /** Night vision while worn (Artifacts night vision goggles). */
    NIGHT_VISION,
    /** 30 s of water breathing, refilled while the head is above water (Artifacts snorkel). */
    WATER_BREATHING,
    /** A second jump in the air (Artifacts cloud in a bottle). */
    DOUBLE_JUMP,
    /** +1 Luck of the Sea and +1 Lure when fishing (Artifacts angler's hat). */
    FISHING,
    /** Mines pickaxe blocks up to the stone tier with any tool or the hand (Artifacts digging claws). */
    DIGGING,
    /** Speed I for 8 s after taking damage, 2 s cooldown (Artifacts panic necklace). */
    PANIC;

    public String tooltipKey() {
        return "tooltip.true_accessories.ability." + name().toLowerCase(java.util.Locale.ROOT);
    }
}
