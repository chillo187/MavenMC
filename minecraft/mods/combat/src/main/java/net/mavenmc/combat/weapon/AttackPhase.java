package net.mavenmc.combat.weapon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.mavenmc.core.config.ConfigField;

/**
 * Hit window of an attack (Epic Fight's attack phase). Between {@code from} and {@code to} (seconds of the animation
 * at normal speed) the colliders on the given joints hit what they touch; every target at most once per phase.
 *
 * @param joints   skeleton joints that carry the collider (weapon joints, or the torso for body attacks)
 * @param hand     whose item deals the hit (damage, enchantments, durability): main or off hand
 * @param collider hit box of this phase (default: the weapon type's)
 * @param damage   multiplier on the attack's damage for this phase (Epic Fight Extra's multi-hit attacks; default 1)
 */
public record AttackPhase(float from, float to, List<Joint> joints, Hand hand, Optional<Collider> collider, float damage) {
    public static final Codec<AttackPhase> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.floatRange(0.0F, 30.0F).fieldOf("from").forGetter(AttackPhase::from),
            Codec.floatRange(0.0F, 30.0F).fieldOf("to").forGetter(AttackPhase::to),
            Joint.CODEC.listOf(1, 4).optionalFieldOf("joints", List.of(Joint.TOOL_R)).forGetter(AttackPhase::joints),
            Hand.CODEC.optionalFieldOf("hand", Hand.MAIN).forGetter(AttackPhase::hand),
            Collider.CODEC.optionalFieldOf("collider").forGetter(AttackPhase::collider),
            Codec.floatRange(0.0F, 10.0F).optionalFieldOf("damage", 1.0F).forGetter(AttackPhase::damage)
    ).apply(instance, AttackPhase::new));

    /** Skeleton joints with recorded swing data (see {@code tools/epicfight/ef_to_pal.py}). */
    public enum Joint {
        TOOL_R, TOOL_L, TORSO, SHOULDER_R;

        public static final Codec<Joint> CODEC = ConfigField.enumCodec(Joint.class);
    }

    public enum Hand {
        MAIN, OFF;

        public static final Codec<Hand> CODEC = ConfigField.enumCodec(Hand.class);
    }
}
