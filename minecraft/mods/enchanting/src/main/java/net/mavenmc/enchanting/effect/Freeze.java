package net.mavenmc.enchanting.effect;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.phys.Vec3;

/**
 * Enchantment entity effect {@code true_enchanting:freeze} (Frostbite, Frostshot): adds frozen ticks like powder
 * snow does, at most up to "fully frozen". Vanilla thaws the target again by itself. Entities that cannot freeze
 * (strays, snow golems, …) are not affected.
 */
public record Freeze(LevelBasedValue duration) implements EnchantmentEntityEffect {
    public static final MapCodec<Freeze> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            LevelBasedValue.CODEC.fieldOf("duration").forGetter(Freeze::duration)).apply(instance, Freeze::new));

    @Override
    public void apply(ServerLevel level, int enchantmentLevel, EnchantedItemInUse item, Entity entity, Vec3 position) {
        if (!entity.canFreeze()) {
            return;
        }
        int added = Math.max(0, Math.round(duration.calculate(enchantmentLevel)));
        entity.setTicksFrozen(frozenTicks(entity.getTicksFrozen(), added, entity.getTicksRequiredToFreeze()));
    }

    /** The new frozen ticks: added to the current ones, never above fully frozen, never lowered. */
    public static int frozenTicks(int current, int added, int fullyFrozen) {
        return Math.max(current, Math.min(fullyFrozen, current + added));
    }

    @Override
    public MapCodec<Freeze> codec() {
        return CODEC;
    }
}
