package net.mavenmc.perspective.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.mavenmc.perspective.client.Mounts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;

/**
 * A mount goes where the keys steer it. Mixin justification: every mount reads the rider's look in its own way inside
 * this method and Fabric API has no event for it. Only for the own player on this client, never for server entities.
 */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
    @WrapMethod(method = "travelRidden")
    private void truePerspective$steer(Player rider, Vec3 input, Operation<Void> original) {
        if (rider instanceof LocalPlayer player && player == Minecraft.getInstance().player && Mounts.active(player)) {
            Mounts.travel(player, () -> original.call(rider, input));
        } else {
            original.call(rider, input);
        }
    }
}
