package net.mavenmc.combat.weapon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.resources.Identifier;

/**
 * Combat stance of a weapon type: the player animations shown while the weapon is held (Epic Fight's "living
 * motions"). Only the visuals; the server does not use it.
 *
 * @param idle  standing still
 * @param walk  walking (default: {@code idle})
 * @param run   sprinting (default: {@code walk})
 * @param sneak sneaking (default: none – the vanilla sneak pose stays)
 */
public record Stance(Identifier idle, Optional<Identifier> walk, Optional<Identifier> run, Optional<Identifier> sneak) {
    public static final Codec<Stance> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Identifier.CODEC.fieldOf("idle").forGetter(Stance::idle),
            Identifier.CODEC.optionalFieldOf("walk").forGetter(Stance::walk),
            Identifier.CODEC.optionalFieldOf("run").forGetter(Stance::run),
            Identifier.CODEC.optionalFieldOf("sneak").forGetter(Stance::sneak)
    ).apply(instance, Stance::new));

    /** How the player moves (decided on the client from the player's state). */
    public enum Motion {
        IDLE, WALK, RUN, SNEAK
    }

    /** The animation for this motion, or empty if the vanilla pose stays. */
    public Optional<Identifier> animation(Motion motion) {
        return switch (motion) {
            case IDLE -> Optional.of(idle);
            case WALK -> Optional.of(walk.orElse(idle));
            case RUN -> run.or(() -> walk).or(() -> Optional.of(idle));
            case SNEAK -> sneak;
        };
    }

}
