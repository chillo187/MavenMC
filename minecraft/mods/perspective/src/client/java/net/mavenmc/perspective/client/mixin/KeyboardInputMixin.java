package net.mavenmc.perspective.client.mixin;

import net.mavenmc.perspective.client.ShoulderCamera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Walking follows the camera, not the slightly inward look of the player. Mixin justification: Fabric API has no event
 * for movement input. True Combat stops or halves the same vector; turning it works before and after that.
 */
@Mixin(KeyboardInput.class)
abstract class KeyboardInputMixin extends ClientInput {
    @Inject(method = "tick", at = @At("TAIL"))
    private void truePerspective$walkWithCamera(CallbackInfo info) {
        if (ShoulderCamera.active()) {
            float[] turned = ShoulderCamera.walkingInput(Minecraft.getInstance().player, this.moveVector.x, this.moveVector.y);
            this.moveVector = new Vec2(turned[0], turned[1]);
        }
    }
}
