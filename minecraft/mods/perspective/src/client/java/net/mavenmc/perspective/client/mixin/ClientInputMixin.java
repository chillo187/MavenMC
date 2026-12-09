package net.mavenmc.perspective.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.mavenmc.perspective.client.OwnCamera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Which keys allow sprinting in our views. Mixin justification: vanilla reads it from the walking
 * vector, which {@link KeyboardInputMixin} turns; there is no Fabric event.
 */
@Mixin(ClientInput.class)
abstract class ClientInputMixin {
    @Shadow
    protected Vec2 moveVector;

    @ModifyReturnValue(method = "hasForwardImpulse", at = @At("RETURN"))
    private boolean truePerspective$forwardKey(boolean original) {
        if (!OwnCamera.active() || Minecraft.getInstance().player.input != (Object) this) {
            return original;
        }
        return OwnCamera.pressesForward() && this.moveVector.lengthSquared() > 0.0F;
    }
}
