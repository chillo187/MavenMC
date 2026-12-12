package net.mavenmc.portals.style;

import java.util.Locale;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.StringRepresentable;

/**
 * The particles a portal shows (owner request 2026-12-12): {@link #AUTO} follows the surface ({@link PortalSurface#preset()}),
 * the others are vanilla particles chosen in the editor. The portal colour tints them where the particle allows it.
 */
public enum PortalParticle implements StringRepresentable {
    AUTO(null, false),
    PORTAL(ParticleTypes.PORTAL, false),
    REVERSE_PORTAL(ParticleTypes.REVERSE_PORTAL, false),
    FLAME(ParticleTypes.FLAME, true),
    SOUL_FIRE_FLAME(ParticleTypes.SOUL_FIRE_FLAME, true),
    LAVA(ParticleTypes.LAVA, false),
    SPLASH(ParticleTypes.SPLASH, false),
    DRIPPING_WATER(ParticleTypes.DRIPPING_WATER, false),
    DRIPPING_LAVA(ParticleTypes.DRIPPING_LAVA, false),
    END_ROD(ParticleTypes.END_ROD, true),
    ENCHANT(ParticleTypes.ENCHANT, false),
    HAPPY_VILLAGER(ParticleTypes.HAPPY_VILLAGER, false),
    SNOWFLAKE(ParticleTypes.SNOWFLAKE, true),
    ELECTRIC_SPARK(ParticleTypes.ELECTRIC_SPARK, true),
    GLOW(ParticleTypes.GLOW, true),
    SMOKE(ParticleTypes.SMOKE, true),
    CHERRY_LEAVES(ParticleTypes.CHERRY_LEAVES, false);

    private final SimpleParticleType type;
    /** Whether the particle flies slowly in a random direction (else it starts still and falls or floats by itself). */
    private final boolean drifts;

    PortalParticle(SimpleParticleType type, boolean drifts) {
        this.type = type;
        this.drifts = drifts;
    }

    public SimpleParticleType type() {
        return type;
    }

    public boolean drifts() {
        return drifts;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
