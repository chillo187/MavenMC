package net.mavenmc.combat.weapon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * How hard a weapon type hits and how close its attacks step to the target (data, part of a {@link WeaponType}).
 *
 * @param value impact of an iron weapon of this type: how long a hit stuns (see {@code attack.Stun}); vanilla
 *              items of other materials have their own values ({@code attack.Impacts})
 * @param reach extra distance at which the attack's forward step stops in front of the aimed target (0 for most
 *              weapons, 1 for greatswords and spears)
 */
public record Impact(float value, float reach) {
    public static final Impact DEFAULT = new Impact(0.5F, 0.0F);

    public static final Codec<Impact> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.floatRange(0.0F, 20.0F).optionalFieldOf("value", 0.5F).forGetter(Impact::value),
            Codec.floatRange(0.0F, 4.0F).optionalFieldOf("reach", 0.0F).forGetter(Impact::reach)
    ).apply(instance, Impact::new));
}
