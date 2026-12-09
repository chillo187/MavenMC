package net.mavenmc.perspective.client.mixin;

import net.mavenmc.perspective.client.OwnCamera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Walking follows the camera, not the look of the player. Mixin justification: Fabric API has no event
 * for movement input. Priority 1500 (applied after
 * the default 1000): True Combat stops the same vector during attacks, and then the player must not turn either.
 */
@Mixin(value = KeyboardInput.class, priority = 1500)
abstract class KeyboardInputMixin extends ClientInput {
    @Inject(method = "tick", at = @At("TAIL"))
    private void truePerspective$walkWithCamera(CallbackInfo info) {
        if (OwnCamera.active()) {
            float[] turned = OwnCamera.walkingInput(Minecraft.getInstance().player, this.moveVector.x, this.moveVector.y);
            this.moveVector = new Vec2(turned[0], turned[1]);
        }
    }
}
