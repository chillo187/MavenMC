package net.mavenmc.combat.weapon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.Identifier;

/**
 * One attack (data, part of a {@link WeaponType}): an animation with the timing. Times are seconds of the
 * animation at normal speed; the attack speed of the weapon scales them.
 *
 * @param animation   player animation (PAL, {@code assets/<ns>/player_animations/})
 * @param transition  seconds the animation blends in from the previous pose
 * @param recovery    when the attack is over: movement is locked and the next attack waits until then
 * @param attackSpeed attack speed the animation is made for (default: the weapon type's); a weapon with a higher
 *                    attack speed plays it faster
 * @param speedFactor how strongly the attack speed changes the playback speed (0.5 for dash and air)
 * @param damage      damage multiplier on the vanilla attack damage
 * @param phases      hit windows (default: one window in the middle of the attack)
 * @param shape       hit area if the animation has no swing data (fallback, e.g. for data packs)
 * @param angle       half opening angle of that hit area in degrees
 * @param sound       swing sound of this attack (default: the weapon type's {@code swing_sound})
 */
public record WeaponAttack(Identifier animation, float transition, float recovery, Optional<Float> attackSpeed,
                           float speedFactor, float damage, List<AttackPhase> phases, HitShape shape, float angle,
                           Optional<Identifier> sound) {
    public static final Codec<WeaponAttack> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Identifier.CODEC.fieldOf("animation").forGetter(WeaponAttack::animation),
            Codec.floatRange(0.0F, 1.0F).optionalFieldOf("transition", 0.1F).forGetter(WeaponAttack::transition),
            Codec.floatRange(0.05F, 10.0F).optionalFieldOf("recovery", 0.5F).forGetter(WeaponAttack::recovery),
            Codec.floatRange(0.1F, 10.0F).optionalFieldOf("attack_speed").forGetter(WeaponAttack::attackSpeed),
            Codec.floatRange(0.0F, 1.0F).optionalFieldOf("speed_factor", 1.0F).forGetter(WeaponAttack::speedFactor),
            Codec.floatRange(0.0F, 10.0F).optionalFieldOf("damage", 1.0F).forGetter(WeaponAttack::damage),
            AttackPhase.CODEC.listOf(0, 8).optionalFieldOf("phases", List.of()).forGetter(WeaponAttack::phases),
            HitShape.CODEC.optionalFieldOf("shape", HitShape.HORIZONTAL).forGetter(WeaponAttack::shape),
            Codec.floatRange(1.0F, 180.0F).optionalFieldOf("angle", 60.0F).forGetter(WeaponAttack::angle),
            Identifier.CODEC.optionalFieldOf("sound").forGetter(WeaponAttack::sound)
    ).apply(instance, WeaponAttack::new));

    /** Blend-in time of the animation in ticks. */
    public int fadeTicks() {
        return Math.round(transition * 20);
    }

    /** Hit windows; without data one window around the middle of the attack. */
    public List<AttackPhase> hitPhases() {
        if (!phases.isEmpty()) {
            return phases;
        }
        return List.of(new AttackPhase(recovery * 0.4F, recovery * 0.5F, List.of(AttackPhase.Joint.TOOL_R),
                AttackPhase.Hand.MAIN, Optional.empty(), 1.0F));
    }

    /**
     * Playback speed for a weapon with this attack speed attribute ({@code getPlaySpeed}).
     *
     * @param typeAttackSpeed the weapon type's attack speed, used when the attack has none of its own
     */
    public float playSpeed(double attackSpeedAttribute, float typeAttackSpeed) {
        float corrected = Math.round((float) (attackSpeedAttribute / attackSpeed.orElse(typeAttackSpeed)) * 1000.0F) / 1000.0F;
        return Math.clamp(1.0F + (corrected - 1.0F) * speedFactor, 0.25F, 4.0F);
    }

    /** Length of the attack in ticks (until recovery) at the given playback speed. */
    public int lengthTicks(float playSpeed) {
        return Math.max(2, Math.round(recovery * 20.0F / playSpeed));
    }
}
