package net.mavenmc.combat.weapon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;

/**
 * One attack of a combo (data, part of a {@link WeaponType}).
 *
 * @param animation     player animation (PAL, {@code assets/<ns>/player_animations/})
 * @param duration      length of the attack as a share of the weapon's vanilla attack cooldown (1.0 = one cooldown),
 *                      so faster weapons attack faster automatically
 * @param hitAt         moment of the hit as a share of the duration (wind-up before, recovery after)
 * @param damage        damage multiplier on the vanilla attack damage
 * @param shape         hit area
 * @param angle         half opening angle of the hit area in degrees
 * @param maxTargets    how many targets one attack can hit
 * @param transition    seconds the animation blends in from the previous pose
 */
public record WeaponAttack(Identifier animation, float duration, float hitAt, float damage, HitShape shape, float angle,
                           int maxTargets, float transition) {
    public static final Codec<WeaponAttack> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Identifier.CODEC.fieldOf("animation").forGetter(WeaponAttack::animation),
            Codec.floatRange(0.2F, 4.0F).optionalFieldOf("duration", 1.0F).forGetter(WeaponAttack::duration),
            Codec.floatRange(0.0F, 1.0F).optionalFieldOf("hit_at", 0.45F).forGetter(WeaponAttack::hitAt),
            Codec.floatRange(0.0F, 10.0F).optionalFieldOf("damage", 1.0F).forGetter(WeaponAttack::damage),
            HitShape.CODEC.optionalFieldOf("shape", HitShape.HORIZONTAL).forGetter(WeaponAttack::shape),
            Codec.floatRange(1.0F, 180.0F).optionalFieldOf("angle", 60.0F).forGetter(WeaponAttack::angle),
            Codec.intRange(1, 16).optionalFieldOf("max_targets", 1).forGetter(WeaponAttack::maxTargets),
            Codec.floatRange(0.0F, 1.0F).optionalFieldOf("transition", 0.1F).forGetter(WeaponAttack::transition)
    ).apply(instance, WeaponAttack::new));

    /** Blend-in time of the animation in ticks. */
    public int fadeTicks() {
        return Math.round(transition * 20);
    }

}
