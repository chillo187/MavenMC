package net.mavenmc.portals.client.mixin;

import net.mavenmc.portals.color.PortalColor;
import net.mavenmc.portals.color.PortalColors;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.PortalParticle;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Portal particles in the portal's colour (TP4b). The colour is set only while a coloured nether portal spawns its
 * own particles ({@link PortalColors#particleColor}), so no block lookup per particle is needed and ender pearls,
 * endermen and ender chests keep their purple particles. The random brightness keeps vanilla's sparkle.
 */
@Mixin(PortalParticle.class)
public abstract class PortalParticleMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void truePortals$color(ClientLevel level, double x, double y, double z, double xd, double yd, double zd,
                                   TextureAtlasSprite sprite, CallbackInfo ci) {
        PortalColor color = PortalColors.particleColor;
        if (color != null && color != PortalColor.VANILLA) {
            float brightness = level.getRandom().nextFloat() * 0.4F + 0.6F;
            ((SingleQuadParticle) (Object) this).setColor(color.red() * brightness, color.green() * brightness, color.blue() * brightness);
        }
    }
}
