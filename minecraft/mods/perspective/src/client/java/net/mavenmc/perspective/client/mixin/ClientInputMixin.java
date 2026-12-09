package net.mavenmc.perspective.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.mavenmc.perspective.client.ShoulderCamera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Sprinting still needs the forward key in the shoulder view. Mixin justification: vanilla reads it from the walking
 * vector, which {@link KeyboardInputMixin} turns; there is no Fabric event.
 */
@Mixin(ClientInput.class)
abstract class ClientInputMixin {
    @Shadow
    protected Vec2 moveVector;

    @ModifyReturnValue(method = "hasForwardImpulse", at = @At("RETURN"))
    private boolean truePerspective$forwardKey(boolean original) {
        if (!ShoulderCamera.active() || Minecraft.getInstance().player.input != (Object) this) {
            return original;
        }
        return ShoulderCamera.pressesForward() && this.moveVector.lengthSquared() > 0.0F;
    }
}
