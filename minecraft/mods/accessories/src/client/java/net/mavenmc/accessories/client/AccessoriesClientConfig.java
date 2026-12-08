package net.mavenmc.accessories.client;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.mavenmc.core.config.ConfigField;
import net.mavenmc.core.config.ConfigSpec;
import net.mavenmc.core.settings.SettingsSchema;

/**
 * Client settings of True Accessories ({@code config/true_accessories.json}): which worn accessories are drawn on
 * players (owner decisions Q7/Q14, 2026-12-07). Only what this client sees; hiding a single slot for everyone is the
 * visibility button in the sidebar.
 *
 * @param showNecklaces          necklaces and charms on the chest
 * @param showHeadPieces         crowns, circlets and hats
 * @param headPiecesOverHelmet   head pieces stay visible over a helmet (off: hidden while a helmet is worn)
 * @param showGlasses            goggles
 * @param showGloves             gloves and claws
 * @param showShoes              shoes and flippers
 * @param showBelts              belt charms (obsidian skull, antidote vessel, universal attractor; S2)
 */
public record AccessoriesClientConfig(boolean showNecklaces, boolean showHeadPieces, boolean headPiecesOverHelmet,
                                      boolean showGlasses, boolean showGloves, boolean showShoes,
                                      boolean showBelts) {
    public static final String MOD_ID = "true_accessories";
    public static final AccessoriesClientConfig DEFAULTS = new AccessoriesClientConfig(true, true, true, true, true, true, true);

    public static final Codec<AccessoriesClientConfig> CODEC = RecordCodecBuilder.<AccessoriesClientConfig>create(i -> i.group(
            ConfigField.of(Codec.BOOL, "showNecklaces", DEFAULTS.showNecklaces()).forGetter(AccessoriesClientConfig::showNecklaces),
            ConfigField.of(Codec.BOOL, "showHeadPieces", DEFAULTS.showHeadPieces()).forGetter(AccessoriesClientConfig::showHeadPieces),
            ConfigField.of(Codec.BOOL, "headPiecesOverHelmet", DEFAULTS.headPiecesOverHelmet()).forGetter(AccessoriesClientConfig::headPiecesOverHelmet),
            ConfigField.of(Codec.BOOL, "showGlasses", DEFAULTS.showGlasses()).forGetter(AccessoriesClientConfig::showGlasses),
            ConfigField.of(Codec.BOOL, "showGloves", DEFAULTS.showGloves()).forGetter(AccessoriesClientConfig::showGloves),
            ConfigField.of(Codec.BOOL, "showShoes", DEFAULTS.showShoes()).forGetter(AccessoriesClientConfig::showShoes),
            ConfigField.of(Codec.BOOL, "showBelts", DEFAULTS.showBelts()).forGetter(AccessoriesClientConfig::showBelts)
    ).apply(i, AccessoriesClientConfig::new));

    public static final ConfigSpec<AccessoriesClientConfig> SPEC = new ConfigSpec<>(MOD_ID, 1, CODEC, DEFAULTS, List.of());

    public static final SettingsSchema<AccessoriesClientConfig> SETTINGS = SettingsSchema.builder(AccessoriesClientConfig.class)
            .category("visibility")
            .toggle("showNecklaces", AccessoriesClientConfig::showNecklaces, AccessoriesClientConfig::withShowNecklaces)
            .toggle("showHeadPieces", AccessoriesClientConfig::showHeadPieces, AccessoriesClientConfig::withShowHeadPieces)
            .toggle("headPiecesOverHelmet", AccessoriesClientConfig::headPiecesOverHelmet, AccessoriesClientConfig::withHeadPiecesOverHelmet)
            .toggle("showGlasses", AccessoriesClientConfig::showGlasses, AccessoriesClientConfig::withShowGlasses)
            .toggle("showGloves", AccessoriesClientConfig::showGloves, AccessoriesClientConfig::withShowGloves)
            .toggle("showShoes", AccessoriesClientConfig::showShoes, AccessoriesClientConfig::withShowShoes)
            .toggle("showBelts", AccessoriesClientConfig::showBelts, AccessoriesClientConfig::withShowBelts)
            .build();

    public AccessoriesClientConfig withShowNecklaces(boolean v) {
        return new AccessoriesClientConfig(v, showHeadPieces, headPiecesOverHelmet, showGlasses, showGloves, showShoes, showBelts);
    }

    public AccessoriesClientConfig withShowHeadPieces(boolean v) {
        return new AccessoriesClientConfig(showNecklaces, v, headPiecesOverHelmet, showGlasses, showGloves, showShoes, showBelts);
    }

    public AccessoriesClientConfig withHeadPiecesOverHelmet(boolean v) {
        return new AccessoriesClientConfig(showNecklaces, showHeadPieces, v, showGlasses, showGloves, showShoes, showBelts);
    }

    public AccessoriesClientConfig withShowGlasses(boolean v) {
        return new AccessoriesClientConfig(showNecklaces, showHeadPieces, headPiecesOverHelmet, v, showGloves, showShoes, showBelts);
    }

    public AccessoriesClientConfig withShowGloves(boolean v) {
        return new AccessoriesClientConfig(showNecklaces, showHeadPieces, headPiecesOverHelmet, showGlasses, v, showShoes, showBelts);
    }

    public AccessoriesClientConfig withShowShoes(boolean v) {
        return new AccessoriesClientConfig(showNecklaces, showHeadPieces, headPiecesOverHelmet, showGlasses, showGloves, v, showBelts);
    }

    public AccessoriesClientConfig withShowBelts(boolean v) {
        return new AccessoriesClientConfig(showNecklaces, showHeadPieces, headPiecesOverHelmet, showGlasses, showGloves, showShoes, v);
    }
}
