package net.mavenmc.portals.style;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.mavenmc.portals.link.PortalBox;

/**
 * Particles of one portal (owner request 2026-12-12): which vanilla particle ({@link PortalParticle} ordinal, AUTO =
 * the look's preset) and its own colour ({@link PortalStyles#SAME_COLOR} = like the portal, else a
 * {@link net.mavenmc.portals.color.PortalColor} ordinal). Kept as saved data, not as block state, so particle and colour
 * do not multiply the block states of the portal block.
 */
public record ParticleStyle(String dimension, PortalBox box, long anchor, int particle, int color) {
    public static final Codec<ParticleStyle> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("dimension").forGetter(ParticleStyle::dimension),
            PortalBox.CODEC.fieldOf("box").forGetter(ParticleStyle::box),
            Codec.LONG.fieldOf("anchor").forGetter(ParticleStyle::anchor),
            Codec.INT.fieldOf("particle").forGetter(ParticleStyle::particle),
            Codec.INT.fieldOf("color").forGetter(ParticleStyle::color)
    ).apply(instance, ParticleStyle::new));

    public PortalParticle particleType() {
        return PortalParticle.values()[Math.floorMod(particle, PortalParticle.values().length)];
    }
}
