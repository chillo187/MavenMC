package net.mavenmc.portals.client.mixin;

import net.mavenmc.portals.color.PortalColor;
import net.mavenmc.portals.color.PortalColors;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Coloured portal particles of every kind (owner request 2026-12-12): while a coloured portal spawns its particles
 * ({@link PortalColors#particleColor}, client thread, only for the duration of the portal's animateTick) each new
 * particle takes the portal colour. Needed as a Mixin: Fabric API has no hook for particles once created. Particles of
 * everything else are untouched because the colour is {@code null} then.
 */
@Mixin(ParticleEngine.class)
public abstract class PortalParticleTintMixin {
    @Inject(method = "createParticle", at = @At("RETURN"))
    private void truePortals$tint(ParticleOptions options, double x, double y, double z, double xd, double yd, double zd,
                                  CallbackInfoReturnable<Particle> cir) {
        PortalColor color = PortalColors.particleColor;
        if (color != null && color != PortalColor.VANILLA && cir.getReturnValue() instanceof SingleQuadParticle particle) {
            float brightness = (float) (Math.random() * 0.4 + 0.6);
            particle.setColor(color.red() * brightness, color.green() * brightness, color.blue() * brightness);
        }
    }
}
