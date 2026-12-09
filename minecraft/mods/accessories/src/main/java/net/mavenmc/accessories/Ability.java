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
    PANIC,
    // ---- S2 (2026-12-08) ----
    /** Eating takes a third less time (eating speed 1.5, Artifacts drinking hats). */
    EATING_SPEED,
    /** Drinking takes 60 % less time (drinking speed 2.5, Artifacts drinking hats). */
    DRINKING_SPEED,
    /** The ridden mount is 40 % faster (Artifacts cowboy hat). */
    MOUNT_SPEED,
    /** 50 % chance to hurt an attacker for 2–6 damage, 2 s cooldown (Artifacts thorn pendant). */
    THORNS,
    /** Moves freely in water: no swimming, sinks, mines at full speed, no fall damage in water (charm of sinking). */
    SINKING,
    /** Fire Resistance for 30 s after taking fire damage, 60 s cooldown (Artifacts obsidian skull). */
    FIRE_RESISTANCE_AFTER_BURN,
    /** Harmful effects last at most 5 s (Artifacts antidote vessel). */
    CURE_EFFECTS,
    /** Pulls items within 5 blocks (Artifacts universal attractor, magnetism V). */
    MAGNETISM,
    /** Melee attacks set the target on fire for 8 s (Artifacts fire gauntlet). */
    FIRE_ATTACK,
    /** Creatures drop 50 % more experience (Artifacts golden hook). */
    EXPERIENCE,
    /** Mined ores drop smelted (Artifacts pickaxe heater). */
    AUTO_SMELT,
    /** Melee attacks: 30 % chance of Wither II for 8 s, 2 s cooldown (Artifacts withered bracelet). */
    WITHER_ATTACK,
    /** Creepers avoid the wearer and do not target it (Artifacts kitty slippers). */
    CREEPER_REPELLENT,
    /** Attacking phantoms are hissed at and fly off (Artifacts kitty slippers). */
    PHANTOM_REPELLENT,
    /** +1 food every 10 s while standing on grass and hungry (Artifacts rooted boots). */
    HUNGER_ON_GRASS,
    /** Stands on lava while sneaking (Artifacts strider shoes). */
    LAVA_WALKING,
    /** No damage from hot floors such as magma blocks (Artifacts strider shoes). */
    HOT_FLOOR_IMMUNITY,
    // S5 (owner decision 2026-12-09)
    /** Heals 20 % of the melee damage dealt, at most 6 health per hit (Artifacts vampiric glove, worn as fangs). */
    VAMPIRISM,
    /** +1 Fortune level when mining (Artifacts lucky scarf, worn as a clover necklace). */
    FORTUNE,
    /** Walks on powder snow without sinking (Artifacts snowshoes). */
    POWDER_SNOW_WALKING,
    /** +30 % movement speed on snow (Artifacts snowshoes). */
    SNOW_SPEED;

    public String tooltipKey() {
        return "tooltip.true_accessories.ability." + name().toLowerCase(java.util.Locale.ROOT);
    }
}
