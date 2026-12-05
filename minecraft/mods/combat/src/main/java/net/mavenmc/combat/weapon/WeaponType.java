package net.mavenmc.combat.weapon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;

/**
 * A weapon type (data-driven, combat system plan section 3.1): how all weapons of this type attack. Loaded from
 * {@code data/<namespace>/true_combat/weapon_type/<name>.json} and synced to clients. Items get a type through the
 * item component {@code true_combat:weapon}, the item tag {@code #<namespace>:weapon_type/<name>} or their id
 * (see {@link WeaponTypes}). Later phases add charged, dash, air and guard entries – all optional, so existing
 * files keep working.
 *
 * @param twoHanded    the off hand is ignored while this weapon is held
 * @param reach        attack reach in blocks
 * @param combo        attacks in order; tapping attack runs through them
 * @param comboWindow  ticks after an attack in which the next tap continues the combo
 * @param stance       animations while the weapon is held (optional; without it the vanilla poses stay)
 * @param attackSpeed  attack speed the animations are made for (Epic Fight's "basis attack speed"): a weapon with this
 *                     attack speed plays them at normal speed, a faster weapon faster (attack speed / this value)
 */
public record WeaponType(boolean twoHanded, float reach, List<WeaponAttack> combo, int comboWindow, Optional<Stance> stance,
                         float attackSpeed) {
    public static final Codec<WeaponType> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("two_handed", false).forGetter(WeaponType::twoHanded),
            Codec.floatRange(1.0F, 8.0F).optionalFieldOf("reach", 3.0F).forGetter(WeaponType::reach),
            WeaponAttack.CODEC.listOf(1, 8).fieldOf("combo").forGetter(WeaponType::combo),
            Codec.intRange(0, 40).optionalFieldOf("combo_window", 10).forGetter(WeaponType::comboWindow),
            Stance.CODEC.optionalFieldOf("stance").forGetter(WeaponType::stance),
            Codec.floatRange(0.1F, 10.0F).optionalFieldOf("attack_speed", 1.6F).forGetter(WeaponType::attackSpeed)
    ).apply(instance, WeaponType::new));

    /** Playback speed of the attack animations for a weapon with this attack speed attribute. */
    public float playSpeed(double attackSpeedAttribute) {
        return (float) (attackSpeedAttribute / attackSpeed);
    }
}
