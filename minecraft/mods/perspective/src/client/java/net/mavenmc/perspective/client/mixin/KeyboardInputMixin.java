package net.mavenmc.perspective.client.mixin;

import net.mavenmc.perspective.client.Ghast;
import net.mavenmc.perspective.client.Mounts;
import net.mavenmc.perspective.client.OwnCamera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Walking follows the camera, not the look of the player; on a mount A and D turn it, on a ghast
 * the sneak key sinks. Mixin justification: Fabric API has no event for movement input. Priority 1500 (applied after
 * the default 1000): True Combat stops the same vector during attacks, and then the player must not turn either.
 */
@Mixin(value = KeyboardInput.class, priority = 1500)
abstract class KeyboardInputMixin extends ClientInput {
    @Inject(method = "tick", at = @At("TAIL"))
    private void truePerspective$walkWithCamera(CallbackInfo info) {
        LocalPlayer player = Minecraft.getInstance().player;
        this.keyPresses = Ghast.keys(player, this.keyPresses);
        if (Mounts.active(player)) {
            this.moveVector = new Vec2(0.0F, Mounts.input(player, this.moveVector.x, this.moveVector.y));
        } else if (OwnCamera.active()) {
            float[] turned = OwnCamera.walkingInput(player, this.moveVector.x, this.moveVector.y);
            this.moveVector = new Vec2(turned[0], turned[1]);
        }
    }
}
