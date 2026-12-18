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
 * @param viewVeil       seeing through portals (client side): portals with the same frequency in the same dimension show
 *                       live what lies behind the other one, with the portal's own surface over that picture at this
 *                       strength in percent (0 = clear window); {@link #VIEW_OFF} = off, portals look and work like in
 *                       vanilla (owner decision 2026-12-13: one slider; 2026-12-18: off by default, set in the mod settings
 *                       only). Not with Sodium/Iris.
 * @param viewDistance   how far the picture behind a portal reaches, in chunks
 * @param viewResolution how sharp that picture is drawn
 * @param viewPlayers    other players are drawn in the picture
 * @param viewMobs       animals and monsters are drawn in the picture
 * @param viewEntities   everything else that is not a block is drawn in the picture (items, boats, arrows, ...)
 * @param viewEffects    particles and weather are drawn in the picture
 * @param viewStats      shows the time the picture takes at the top left (to compare settings)
 */
public record PortalsConfig(boolean smartReturn, boolean fixedLinks, boolean piglinSpawning, boolean freeShapes,
                            int maxPortalSize, boolean lyingPortals, int viewVeil, int viewDistance, ViewResolution viewResolution,
                            boolean viewPlayers, boolean viewMobs, boolean viewEntities, boolean viewEffects, boolean viewStats) {
    /** How sharp the picture behind a portal is drawn: the share of the screen's width and height. */
    public enum ViewResolution {
        LOW(0.25F),
        MID(0.5F),
        HIGH(1.0F);

        private final float scale;

        ViewResolution(float scale) {
            this.scale = scale;
        }

        public float scale() {
            return scale;
        }
    }

    /** The value of {@code viewVeil} that switches seeing through portals off. */
    public static final int VIEW_OFF = 100;
    public static final String MOD_ID = "true_portals";
    public static final PortalsConfig DEFAULTS = new PortalsConfig(true, false, true, false, 441, false, VIEW_OFF, 12, ViewResolution.HIGH,
            true, true, true, true, false);
    public static final int MAX_PORTAL_SIZE_LIMIT = 1024;
    public static final int MIN_VIEW_DISTANCE = 2;
    public static final int MAX_VIEW_DISTANCE = 12;

    public static final Codec<PortalsConfig> CODEC = RecordCodecBuilder.<PortalsConfig>create(instance -> instance.group(
            ConfigField.of(Codec.BOOL, "smartReturn", DEFAULTS.smartReturn()).forGetter(PortalsConfig::smartReturn),
            ConfigField.of(Codec.BOOL, "fixedLinks", DEFAULTS.fixedLinks()).forGetter(PortalsConfig::fixedLinks),
            ConfigField.of(Codec.BOOL, "piglinSpawning", DEFAULTS.piglinSpawning()).forGetter(PortalsConfig::piglinSpawning),
            ConfigField.of(Codec.BOOL, "freeShapes", DEFAULTS.freeShapes()).forGetter(PortalsConfig::freeShapes),
            ConfigField.of(Codec.intRange(1, MAX_PORTAL_SIZE_LIMIT), "maxPortalSize", DEFAULTS.maxPortalSize()).forGetter(PortalsConfig::maxPortalSize),
            ConfigField.of(Codec.BOOL, "lyingPortals", DEFAULTS.lyingPortals()).forGetter(PortalsConfig::lyingPortals),
            ConfigField.of(Codec.intRange(0, VIEW_OFF), "viewVeil", DEFAULTS.viewVeil()).forGetter(PortalsConfig::viewVeil),
            ConfigField.of(Codec.intRange(MIN_VIEW_DISTANCE, MAX_VIEW_DISTANCE), "viewDistance", DEFAULTS.viewDistance()).forGetter(PortalsConfig::viewDistance),
            ConfigField.of(ConfigField.enumCodec(ViewResolution.class), "viewResolution", DEFAULTS.viewResolution()).forGetter(PortalsConfig::viewResolution),
            ConfigField.of(Codec.BOOL, "viewPlayers", DEFAULTS.viewPlayers()).forGetter(PortalsConfig::viewPlayers),
            ConfigField.of(Codec.BOOL, "viewMobs", DEFAULTS.viewMobs()).forGetter(PortalsConfig::viewMobs),
            ConfigField.of(Codec.BOOL, "viewEntities", DEFAULTS.viewEntities()).forGetter(PortalsConfig::viewEntities),
            ConfigField.of(Codec.BOOL, "viewEffects", DEFAULTS.viewEffects()).forGetter(PortalsConfig::viewEffects),
            ConfigField.of(Codec.BOOL, "viewStats", DEFAULTS.viewStats()).forGetter(PortalsConfig::viewStats)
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
            .category("portal_view")
            .intRange("viewVeil", 0, VIEW_OFF, PortalsConfig::viewVeil, PortalsConfig::withViewVeil)
            .intRange("viewDistance", MIN_VIEW_DISTANCE, MAX_VIEW_DISTANCE, PortalsConfig::viewDistance, PortalsConfig::withViewDistance)
            .choice("viewResolution", ViewResolution.class, PortalsConfig::viewResolution, PortalsConfig::withViewResolution)
            .toggle("viewPlayers", PortalsConfig::viewPlayers, PortalsConfig::withViewPlayers)
            .toggle("viewMobs", PortalsConfig::viewMobs, PortalsConfig::withViewMobs)
            .toggle("viewEntities", PortalsConfig::viewEntities, PortalsConfig::withViewEntities)
            .toggle("viewEffects", PortalsConfig::viewEffects, PortalsConfig::withViewEffects)
            .toggle("viewStats", PortalsConfig::viewStats, PortalsConfig::withViewStats)
            .build();

    public PortalsConfig withSmartReturn(boolean v) {
        return new PortalsConfig(v, fixedLinks, piglinSpawning, freeShapes, maxPortalSize, lyingPortals, viewVeil,
                viewDistance, viewResolution, viewPlayers, viewMobs, viewEntities, viewEffects, viewStats);
    }

    public PortalsConfig withFixedLinks(boolean v) {
        return new PortalsConfig(smartReturn, v, piglinSpawning, freeShapes, maxPortalSize, lyingPortals, viewVeil,
                viewDistance, viewResolution, viewPlayers, viewMobs, viewEntities, viewEffects, viewStats);
    }

    public PortalsConfig withPiglinSpawning(boolean v) {
        return new PortalsConfig(smartReturn, fixedLinks, v, freeShapes, maxPortalSize, lyingPortals, viewVeil,
                viewDistance, viewResolution, viewPlayers, viewMobs, viewEntities, viewEffects, viewStats);
    }

    public PortalsConfig withFreeShapes(boolean v) {
        return new PortalsConfig(smartReturn, fixedLinks, piglinSpawning, v, maxPortalSize, lyingPortals, viewVeil,
                viewDistance, viewResolution, viewPlayers, viewMobs, viewEntities, viewEffects, viewStats);
    }

    public PortalsConfig withMaxPortalSize(int v) {
        return new PortalsConfig(smartReturn, fixedLinks, piglinSpawning, freeShapes, v, lyingPortals, viewVeil,
                viewDistance, viewResolution, viewPlayers, viewMobs, viewEntities, viewEffects, viewStats);
    }

    public PortalsConfig withLyingPortals(boolean v) {
        return new PortalsConfig(smartReturn, fixedLinks, piglinSpawning, freeShapes, maxPortalSize, v, viewVeil,
                viewDistance, viewResolution, viewPlayers, viewMobs, viewEntities, viewEffects, viewStats);
    }

    public PortalsConfig withViewVeil(int v) {
        return new PortalsConfig(smartReturn, fixedLinks, piglinSpawning, freeShapes, maxPortalSize, lyingPortals, v,
                viewDistance, viewResolution, viewPlayers, viewMobs, viewEntities, viewEffects, viewStats);
    }

    public PortalsConfig withViewDistance(int v) {
        return new PortalsConfig(smartReturn, fixedLinks, piglinSpawning, freeShapes, maxPortalSize, lyingPortals, viewVeil,
                v, viewResolution, viewPlayers, viewMobs, viewEntities, viewEffects, viewStats);
    }

    public PortalsConfig withViewResolution(ViewResolution v) {
        return new PortalsConfig(smartReturn, fixedLinks, piglinSpawning, freeShapes, maxPortalSize, lyingPortals, viewVeil,
                viewDistance, v, viewPlayers, viewMobs, viewEntities, viewEffects, viewStats);
    }

    public PortalsConfig withViewPlayers(boolean v) {
        return new PortalsConfig(smartReturn, fixedLinks, piglinSpawning, freeShapes, maxPortalSize, lyingPortals, viewVeil,
                viewDistance, viewResolution, v, viewMobs, viewEntities, viewEffects, viewStats);
    }

    public PortalsConfig withViewMobs(boolean v) {
        return new PortalsConfig(smartReturn, fixedLinks, piglinSpawning, freeShapes, maxPortalSize, lyingPortals, viewVeil,
                viewDistance, viewResolution, viewPlayers, v, viewEntities, viewEffects, viewStats);
    }

    public PortalsConfig withViewEntities(boolean v) {
        return new PortalsConfig(smartReturn, fixedLinks, piglinSpawning, freeShapes, maxPortalSize, lyingPortals, viewVeil,
                viewDistance, viewResolution, viewPlayers, viewMobs, v, viewEffects, viewStats);
    }

    public PortalsConfig withViewEffects(boolean v) {
        return new PortalsConfig(smartReturn, fixedLinks, piglinSpawning, freeShapes, maxPortalSize, lyingPortals, viewVeil,
                viewDistance, viewResolution, viewPlayers, viewMobs, viewEntities, v, viewStats);
    }

    public PortalsConfig withViewStats(boolean v) {
        return new PortalsConfig(smartReturn, fixedLinks, piglinSpawning, freeShapes, maxPortalSize, lyingPortals, viewVeil,
                viewDistance, viewResolution, viewPlayers, viewMobs, viewEntities, viewEffects, v);
    }

    /** Whether portals show the other end (and are walked through seamlessly). */
    public boolean seesThroughPortals() {
        return viewVeil < VIEW_OFF;
    }
}
