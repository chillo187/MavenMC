package net.mavenmc.portals.style;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/**
 * What the portal surface looks like (owner request 2026-12-12): the nether portal (default, can be coloured) or a
 * water, lava or end-portal look. Upright and lying portals support every surface. Only the look and the default
 * particles change: travelling, light and sounds stay the nether portal's.
 */
public enum PortalSurface implements StringRepresentable {
    NETHER(PortalParticle.PORTAL),
    WATER(PortalParticle.SPLASH),
    LAVA(PortalParticle.FLAME),
    END(PortalParticle.SMOKE);

    private final PortalParticle preset;

    PortalSurface(PortalParticle preset) {
        this.preset = preset;
    }

    /** The particles this surface shows while the particle setting is "automatic". */
    public PortalParticle preset() {
        return preset;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
