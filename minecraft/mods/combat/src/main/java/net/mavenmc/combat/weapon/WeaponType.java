package net.mavenmc.combat.weapon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.Identifier;

/**
 * A weapon type (data-driven, combat system plan section 3.1): how all weapons of this type attack. Loaded from
 * {@code data/<namespace>/true_combat/weapon_type/<name>.json} and synced to clients. Items get a type through the
 * item component {@code true_combat:weapon}, the item tag {@code #<namespace>:weapon_type/<name>} or their id
 * (see {@link WeaponTypes}). Everything but the combo is optional, so simple files keep working.
 *
 * @param twoHanded   the off hand is ignored while this weapon is held
 * @param reach       reach in blocks of the fallback hit area (animations without swing data)
 * @param combo       attacks in order; tapping attack runs through them
 * @param comboWindow ticks after an attack in which the next tap continues the combo
 * @param stance      animations while the weapon is held (optional; without it the vanilla poses stay)
 * @param attackSpeed attack speed the animations are made for ("basis attack speed"): a weapon with this
 *                    attack speed plays them at normal speed, a faster weapon faster (attack speed / this value)
 * @param maxTargets  how many targets one hit window can hit (max strikes)
 * @param collider    hit box along the weapon (collider preset)
 * @param dash        attack while sprinting
 * @param air         attack while jumping up
 * @param dual        attacks while the off hand holds a weapon of the same type
 * @param guard       guard with the use key (swords, greatswords, longswords, tachis, katanas)
 * @param sheath      where the weapon hangs in travel mode (default: at the belt)
 * @param trail       weapon trail during attacks (optional; the item skin trail)
 * @param swingSound  sound of every hit window of an attack (default {@code true_combat:weapon.swing}; attacks can
 *                    override it with {@code sound})
 * @param impact      how long hits stun and where the attack's step stops in front of the target
 */
public record WeaponType(boolean twoHanded, float reach, List<WeaponAttack> combo, int comboWindow, Optional<Stance> stance,
                         float attackSpeed, int maxTargets, Collider collider, Optional<WeaponAttack> dash,
                         Optional<WeaponAttack> air, Optional<DualWield> dual, Optional<Guard> guard, Sheath sheath,
                         Optional<Trail> trail, Identifier swingSound, Impact impact) {
    /** Default swing sound: a medium whoosh. */
    public static final Identifier DEFAULT_SWING = Identifier.fromNamespaceAndPath("true_combat", "weapon.swing");

    /** Where a sheathed weapon is shown (travel mode). */
    public enum Sheath {
        /** At the left hip, blade down (swords, daggers, katanas). */
        HIP,
        /** Diagonally on the back (greatswords, longswords, spears). */
        BACK;

        public static final Codec<Sheath> CODEC = net.mavenmc.core.config.ConfigField.enumCodec(Sheath.class);
    }

    public static final Codec<WeaponType> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("two_handed", false).forGetter(WeaponType::twoHanded),
            Codec.floatRange(1.0F, 8.0F).optionalFieldOf("reach", 3.0F).forGetter(WeaponType::reach),
            WeaponAttack.CODEC.listOf(1, 8).fieldOf("combo").forGetter(WeaponType::combo),
            Codec.intRange(0, 40).optionalFieldOf("combo_window", 10).forGetter(WeaponType::comboWindow),
            Stance.CODEC.optionalFieldOf("stance").forGetter(WeaponType::stance),
            Codec.floatRange(0.1F, 10.0F).optionalFieldOf("attack_speed", 1.6F).forGetter(WeaponType::attackSpeed),
            Codec.intRange(1, 16).optionalFieldOf("max_targets", 1).forGetter(WeaponType::maxTargets),
            Collider.CODEC.optionalFieldOf("collider", Collider.SWORD).forGetter(WeaponType::collider),
            WeaponAttack.CODEC.optionalFieldOf("dash").forGetter(WeaponType::dash),
            WeaponAttack.CODEC.optionalFieldOf("air").forGetter(WeaponType::air),
            DualWield.CODEC.optionalFieldOf("dual").forGetter(WeaponType::dual),
            Guard.CODEC.optionalFieldOf("guard").forGetter(WeaponType::guard),
            Sheath.CODEC.optionalFieldOf("sheath", Sheath.HIP).forGetter(WeaponType::sheath),
            Trail.CODEC.optionalFieldOf("trail").forGetter(WeaponType::trail),
            Identifier.CODEC.optionalFieldOf("swing_sound", DEFAULT_SWING).forGetter(WeaponType::swingSound),
            Impact.CODEC.optionalFieldOf("impact", Impact.DEFAULT).forGetter(WeaponType::impact)
    ).apply(instance, WeaponType::new));

    /** The attacks with one weapon, or with two weapons of this type if {@code dual} and the type supports it. */
    public Moveset moveset(boolean dual) {
        if (dual && this.dual.isPresent()) {
            DualWield wield = this.dual.get();
            return new Moveset(wield.combo(), wield.dash(), wield.air(), wield.stance().or(() -> stance),
                    wield.maxTargets().orElse(maxTargets), true, wield.guard());
        }
        return new Moveset(combo, dash, air, stance, maxTargets, false, guard);
    }

    /** Playback speed of an attack of this type for a weapon with this attack speed attribute. */
    public float playSpeed(WeaponAttack attack, double attackSpeedAttribute) {
        return attack.playSpeed(attackSpeedAttribute, attackSpeed);
    }
}
