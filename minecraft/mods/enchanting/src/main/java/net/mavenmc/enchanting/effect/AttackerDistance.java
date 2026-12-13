package net.mavenmc.enchanting.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Set;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/**
 * Condition {@code true_enchanting:attacker_distance} (Longshot): the attacker (the shooter of an arrow) is at
 * least {@code min} and less than {@code max} blocks away from the target when it is hit.
 */
public record AttackerDistance(float min, float max) implements LootItemCondition {
    public static final MapCodec<AttackerDistance> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.floatRange(0.0f, Float.MAX_VALUE).fieldOf("min").forGetter(AttackerDistance::min),
            Codec.floatRange(0.0f, Float.MAX_VALUE).optionalFieldOf("max", Float.MAX_VALUE).forGetter(AttackerDistance::max)
    ).apply(instance, AttackerDistance::new));

    @Override
    public boolean test(LootContext context) {
        Entity target = context.getOptional(LootContextParams.THIS_ENTITY);
        Entity attacker = context.getOptional(LootContextParams.ATTACKING_ENTITY);
        return target != null && attacker != null && inRange(target.distanceTo(attacker), min, max);
    }

    public static boolean inRange(float distance, float min, float max) {
        return distance >= min && distance < max;
    }

    @Override
    public Set<ContextKey<?>> getReferencedContextParams() {
        return Set.of(LootContextParams.THIS_ENTITY, LootContextParams.ATTACKING_ENTITY);
    }

    @Override
    public MapCodec<AttackerDistance> codec() {
        return CODEC;
    }
}
