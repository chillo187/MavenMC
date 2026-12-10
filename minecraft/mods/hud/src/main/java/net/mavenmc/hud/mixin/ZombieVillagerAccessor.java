package net.mavenmc.hud.mixin;

import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Read-only: remaining cure time of a zombie villager for the Inspector (Jade shows it too).
 * Why a mixin: the game keeps it in a private field with no getter (approved by the owner 2026-12-10).
 */
@Mixin(ZombieVillager.class)
public interface ZombieVillagerAccessor {
    @Accessor("villagerConversionTime")
    int trueHud$conversionTime();
}
