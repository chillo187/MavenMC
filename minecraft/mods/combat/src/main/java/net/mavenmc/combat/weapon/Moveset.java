package net.mavenmc.combat.weapon;

import java.util.List;
import java.util.Optional;

/**
 * The attacks a player has with the held weapon(s): one-handed/two-handed or dual wielding (Epic Fight's moveset).
 *
 * @param combo      attacks in order; tapping attack runs through them
 * @param dash       attack while sprinting (does not advance the combo)
 * @param air        attack while jumping up (does not advance the combo)
 * @param stance     animations while the weapon is held
 * @param maxTargets how many targets one hit window can hit
 * @param dual       whether both hands hold the weapon (the off hand deals the hits of its phases)
 * @param guard      guard with the use key (none: the weapon cannot guard)
 */
public record Moveset(List<WeaponAttack> combo, Optional<WeaponAttack> dash, Optional<WeaponAttack> air,
                      Optional<Stance> stance, int maxTargets, boolean dual, Optional<Guard> guard) {
    /** Kind of attack (chosen by the attacker's movement). */
    public enum Kind {
        COMBO, DASH, AIR
    }

    /** The attack of a kind, or empty if this moveset has none (then a combo attack follows). */
    public Optional<WeaponAttack> special(Kind kind) {
        return switch (kind) {
            case COMBO -> Optional.empty();
            case DASH -> dash;
            case AIR -> air;
        };
    }
}
