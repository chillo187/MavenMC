package net.mavenmc.enchanting.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Set;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/** Condition {@code true_enchanting:health_below} (Executioner): the target has less than this share of its health. */
public record HealthBelow(float fraction) implements LootItemCondition {
    public static final MapCodec<HealthBelow> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.floatRange(0.0f, 1.0f).fieldOf("fraction").forGetter(HealthBelow::fraction)).apply(instance, HealthBelow::new));

    @Override
    public boolean test(LootContext context) {
        return context.getOptional(LootContextParams.THIS_ENTITY) instanceof LivingEntity target
                && below(target.getHealth(), target.getMaxHealth(), fraction);
    }

    public static boolean below(float health, float maxHealth, float fraction) {
        return maxHealth > 0 && health < maxHealth * fraction;
    }

    @Override
    public Set<ContextKey<?>> getReferencedContextParams() {
        return Set.of(LootContextParams.THIS_ENTITY);
    }

    @Override
    public MapCodec<HealthBelow> codec() {
        return CODEC;
    }
}
