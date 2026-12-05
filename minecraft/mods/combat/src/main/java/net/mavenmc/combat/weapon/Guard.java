package net.mavenmc.combat.weapon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;

/**
 * Guard of a weapon type (Epic Fight's guard): held with the use key, blocks melee hits from the front for stamina.
 *
 * @param animation pose while guarding (upper body; the legs keep walking)
 * @param hit       reaction to a blocked hit
 * @param breakAnimation reaction when the stamina is not enough (guard break)
 * @param breakTime seconds the player is stunned after a guard break
 */
public record Guard(Identifier animation, Identifier hit, Identifier breakAnimation, float breakTime) {
    public static final Codec<Guard> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Identifier.CODEC.fieldOf("animation").forGetter(Guard::animation),
            Identifier.CODEC.fieldOf("hit").forGetter(Guard::hit),
            Identifier.CODEC.fieldOf("break").forGetter(Guard::breakAnimation),
            Codec.floatRange(0.0F, 10.0F).optionalFieldOf("break_time", 2.0F).forGetter(Guard::breakTime)
    ).apply(instance, Guard::new));

    /** Stun after a guard break in ticks. */
    public int breakTicks() {
        return Math.round(breakTime * 20);
    }
}
