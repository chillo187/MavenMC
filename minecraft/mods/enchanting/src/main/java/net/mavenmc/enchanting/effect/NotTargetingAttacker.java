package net.mavenmc.enchanting.effect;

import com.mojang.serialization.MapCodec;
import java.util.Set;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/** Condition {@code true_enchanting:not_targeting_attacker} (Ambush): the hit mob is not after the attacker. */
public final class NotTargetingAttacker implements LootItemCondition {
    public static final NotTargetingAttacker INSTANCE = new NotTargetingAttacker();
    public static final MapCodec<NotTargetingAttacker> CODEC = MapCodec.unit(INSTANCE);

    private NotTargetingAttacker() {
    }

    @Override
    public boolean test(LootContext context) {
        return context.getOptional(LootContextParams.THIS_ENTITY) instanceof Mob mob
                && context.getOptional(LootContextParams.ATTACKING_ENTITY) != null
                && mob.getTarget() != context.getOptional(LootContextParams.ATTACKING_ENTITY);
    }

    @Override
    public Set<ContextKey<?>> getReferencedContextParams() {
        return Set.of(LootContextParams.THIS_ENTITY, LootContextParams.ATTACKING_ENTITY);
    }

    @Override
    public MapCodec<NotTargetingAttacker> codec() {
        return CODEC;
    }
}
