package net.mavenmc.portals.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.mavenmc.core.config.ConfigField;
import net.mavenmc.core.config.ConfigSpec;
import net.mavenmc.core.settings.SettingsSchema;

/**
 * Settings of True Portals, stored in {@code config/true_portals.json}. On a dedicated server the server's file
 * applies to everyone. Every setting that changes vanilla behaviour except fixes is off by default.
 *
 * @param smartReturn    a player walking back through a nether portal comes out at the portal he came from, as long as
 *                       it still exists (otherwise vanilla search)
 * @param fixedLinks     two nether portals stay linked once something travelled between them, for everything that goes
 *                       through (TP2, off by default: vanilla portal search stays unchanged, e.g. for farms)
 * @param piglinSpawning nether portals in the overworld spawn zombified piglins like in vanilla
 * @param freeShapes     nether portals light in closed obsidian frames of any form and size up to {@code maxPortalSize} (TP3, off
 *                       by default: vanilla rectangles only)
 * @param maxPortalSize  most inside blocks of a free-shape portal
 * @param lyingPortals   nether portals also light in closed frames lying on the floor (TP3b, off by default)
 */
public record PortalsConfig(boolean smartReturn, boolean fixedLinks, boolean piglinSpawning, boolean freeShapes,
                            int maxPortalSize, boolean lyingPortals) {
    public static final String MOD_ID = "true_portals";
    public static final PortalsConfig DEFAULTS = new PortalsConfig(true, false, true, false, 441, false);
    public static final int MAX_PORTAL_SIZE_LIMIT = 1024;

    public static final Codec<PortalsConfig> CODEC = RecordCodecBuilder.<PortalsConfig>create(instance -> instance.group(
            ConfigField.of(Codec.BOOL, "smartReturn", DEFAULTS.smartReturn()).forGetter(PortalsConfig::smartReturn),
            ConfigField.of(Codec.BOOL, "fixedLinks", DEFAULTS.fixedLinks()).forGetter(PortalsConfig::fixedLinks),
            ConfigField.of(Codec.BOOL, "piglinSpawning", DEFAULTS.piglinSpawning()).forGetter(PortalsConfig::piglinSpawning),
            ConfigField.of(Codec.BOOL, "freeShapes", DEFAULTS.freeShapes()).forGetter(PortalsConfig::freeShapes),
            ConfigField.of(Codec.intRange(1, MAX_PORTAL_SIZE_LIMIT), "maxPortalSize", DEFAULTS.maxPortalSize()).forGetter(PortalsConfig::maxPortalSize),
            ConfigField.of(Codec.BOOL, "lyingPortals", DEFAULTS.lyingPortals()).forGetter(PortalsConfig::lyingPortals)
    ).apply(instance, PortalsConfig::new));

    public static final ConfigSpec<PortalsConfig> SPEC = new ConfigSpec<>(MOD_ID, 1, CODEC, DEFAULTS, List.of());

    public static final SettingsSchema<PortalsConfig> SETTINGS = SettingsSchema.builder(PortalsConfig.class)
            .category("nether_portals")
            .toggle("smartReturn", PortalsConfig::smartReturn, PortalsConfig::withSmartReturn)
            .toggle("fixedLinks", PortalsConfig::fixedLinks, PortalsConfig::withFixedLinks)
            .toggle("piglinSpawning", PortalsConfig::piglinSpawning, PortalsConfig::withPiglinSpawning)
            .category("portal_shapes")
            .toggle("freeShapes", PortalsConfig::freeShapes, PortalsConfig::withFreeShapes)
            .intRange("maxPortalSize", 1, MAX_PORTAL_SIZE_LIMIT, PortalsConfig::maxPortalSize, PortalsConfig::withMaxPortalSize)
            .toggle("lyingPortals", PortalsConfig::lyingPortals, PortalsConfig::withLyingPortals)
            .build();

    public PortalsConfig withSmartReturn(boolean v) {
        return new PortalsConfig(v, fixedLinks, piglinSpawning, freeShapes, maxPortalSize, lyingPortals);
    }

    public PortalsConfig withFixedLinks(boolean v) {
        return new PortalsConfig(smartReturn, v, piglinSpawning, freeShapes, maxPortalSize, lyingPortals);
    }

    public PortalsConfig withPiglinSpawning(boolean v) {
        return new PortalsConfig(smartReturn, fixedLinks, v, freeShapes, maxPortalSize, lyingPortals);
    }

    public PortalsConfig withFreeShapes(boolean v) {
        return new PortalsConfig(smartReturn, fixedLinks, piglinSpawning, v, maxPortalSize, lyingPortals);
    }

    public PortalsConfig withMaxPortalSize(int v) {
        return new PortalsConfig(smartReturn, fixedLinks, piglinSpawning, freeShapes, v, lyingPortals);
    }

    public PortalsConfig withLyingPortals(boolean v) {
        return new PortalsConfig(smartReturn, fixedLinks, piglinSpawning, freeShapes, maxPortalSize, v);
    }
}
