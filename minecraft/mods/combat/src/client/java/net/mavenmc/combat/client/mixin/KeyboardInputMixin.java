package net.mavenmc.combat.client.mixin;

import net.mavenmc.combat.client.AttackClient;
import net.mavenmc.combat.client.GuardClient;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Attacks are done from a standstill (Epic Fight): while the own attack runs, the walking input is ignored.
 * Mixin justification: Fabric API has no event for player movement input; a movement speed attribute modifier was
 * tried first but changes the field of view (zoom on every attack).
 */
@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin extends ClientInput {
    @Inject(method = "tick", at = @At("TAIL"))
    private void trueCombat$lockMovementWhileAttacking(CallbackInfo ci) {
        if (AttackClient.isMovementLocked()) {
            this.moveVector = Vec2.ZERO;
        } else if (GuardClient.isGuarding()) {
            // Epic Fight: half speed while the guard is up.
            this.moveVector = this.moveVector.scale(0.5F);
        }
    }
}
