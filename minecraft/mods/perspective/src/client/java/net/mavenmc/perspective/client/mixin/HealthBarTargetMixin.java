package net.mavenmc.perspective.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.mavenmc.perspective.client.OwnCamera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * Optional, only with True HealthBar installed: its "looked at" mob is the one under our crosshair. Mixin
 * justification: True HealthBar looks along the player's eyes, which point elsewhere while walking in the free view;
 * it has no API for another direction. Not required ({@code require = 0}), so a changed True HealthBar cannot break
 * the game; the client game test notices it.
 */
@Pseudo
@Mixin(targets = "net.mavenmc.healthbar.client.EntityTracker", remap = false)
abstract class HealthBarTargetMixin {
    @WrapMethod(method = "pick", require = 0)
    private static int truePerspective$pickUnderCrosshair(Minecraft minecraft, Entity camera, double range, Operation<Integer> original) {
        if (!OwnCamera.active() || camera != minecraft.player) {
            return original.call(minecraft, camera, range);
        }
        return OwnCamera.lookingAtTarget(minecraft.player, () -> original.call(minecraft, camera, range));
    }
}
