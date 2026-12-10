package net.mavenmc.perspective.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.mavenmc.perspective.client.Ghast;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Height, speed and stopping of a ridden ghast. Mixin justification: vanilla turns the keys into its movement only here,
 * and Fabric API has no event for it. Only for the own player on this client, never for server entities.
 */
@Mixin(HappyGhast.class)
abstract class HappyGhastMixin {
    @ModifyReturnValue(method = "getRiddenInput", at = @At("RETURN"))
    private Vec3 truePerspective$fly(Vec3 vanilla, Player rider, Vec3 input) {
        return rider instanceof LocalPlayer player && player == Minecraft.getInstance().player
                ? Ghast.input(player, (HappyGhast) (Object) this, vanilla) : vanilla;
    }
}
