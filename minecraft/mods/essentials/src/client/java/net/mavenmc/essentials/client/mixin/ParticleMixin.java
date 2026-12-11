package net.mavenmc.essentials.client.mixin;

import net.mavenmc.essentials.client.beam.Motes;
import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Mixin justification: the rising motes of the loot beams glow in the dark; particles take their light from the world. */
@Mixin(Particle.class)
public abstract class ParticleMixin {
    @Inject(method = "getLightCoords", at = @At("HEAD"), cancellable = true)
    private void trueEssentials$glow(float partialTick, CallbackInfoReturnable<Integer> cir) {
        if (Motes.glows((Particle) (Object) this)) {
            cir.setReturnValue(0xF000F0);
        }
    }
}
