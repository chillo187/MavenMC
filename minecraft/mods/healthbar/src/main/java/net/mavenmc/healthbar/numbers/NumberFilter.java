package net.mavenmc.healthbar.numbers;

import net.mavenmc.healthbar.config.HealthBarConfig;

/** Which health changes get a number (owner request 2026-12-08: own hits by default, others and healing optional). */
public final class NumberFilter {
    /** Who caused a health loss, as far as the client can tell. */
    public enum Source {
        /** The own player lost health. */
        TAKEN,
        /** The own player hit it (attacking nearby, or an own arrow/trident close to it). */
        OWN,
        /** Anything else: other players, mobs, pets, fire, falling, explosions … */
        OTHER
    }

    /** Own melee hits count up to this many ticks after the attack key was pressed. */
    public static final int ATTACK_TICKS = 20;
    /** … and only for entities this close to the player (blocks; covers long weapons and sweeps). */
    public static final double ATTACK_RANGE = 8.0;
    /** An own projectile this close to the entity in this or the last tick counts as the hit (blocks). */
    public static final double PROJECTILE_RANGE = 3.0;

    private NumberFilter() {
    }

    public static boolean showsDamage(HealthBarConfig config, Source source) {
        if (!config.damageNumbers()) {
            return false;
        }
        return switch (source) {
            case TAKEN -> config.playerDamage();
            case OWN -> config.numbersOwn();
            case OTHER -> config.numbersOthers();
        };
    }

    /** Healing numbers: own player and other entities have separate switches. */
    public static boolean showsHealing(HealthBarConfig config, boolean self) {
        return config.damageNumbers() && (self ? config.healingSelf() : config.healingOthers());
    }

    /** Own melee hit: attack key pressed recently and the entity close enough. */
    public static boolean ownMelee(long ticksSinceAttack, double distance) {
        return ticksSinceAttack >= 0 && ticksSinceAttack <= ATTACK_TICKS && distance <= ATTACK_RANGE;
    }
}
