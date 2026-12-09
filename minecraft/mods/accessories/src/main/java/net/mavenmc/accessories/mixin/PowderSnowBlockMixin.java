package net.mavenmc.accessories.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.mavenmc.accessories.Ability;
import net.mavenmc.accessories.AccessoryAbilities;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.PowderSnowBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Mixin justification (Snowshoes, owner decision 2026-12-09): walk on powder snow like with leather boots. Vanilla
 * decides this only in {@code canEntityWalkOnPowderSnow} (server and client movement) and Fabric API has no hook.
 * Port of Artifacts' {@code PowderSnowBlockMixin} (MIT).
 */
@Mixin(PowderSnowBlock.class)
public abstract class PowderSnowBlockMixin {
    @ModifyReturnValue(method = "canEntityWalkOnPowderSnow", at = @At("RETURN"))
    private static boolean trueAccessories$snowshoes(boolean original, Entity entity) {
        return original || entity instanceof LivingEntity living && AccessoryAbilities.has(living, Ability.POWDER_SNOW_WALKING);
    }
}
