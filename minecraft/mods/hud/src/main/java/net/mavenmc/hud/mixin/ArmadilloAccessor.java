package net.mavenmc.hud.mixin;

import net.minecraft.world.entity.animal.armadillo.Armadillo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Read-only: ticks until an armadillo drops its next scute, for the Inspector (Jade shows it too).
 * Why a mixin: the game keeps it in a private field with no getter (approved by the owner 2026-12-10).
 */
@Mixin(Armadillo.class)
public interface ArmadilloAccessor {
    @Accessor("scuteTime")
    int trueHud$scuteTime();
}
