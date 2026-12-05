package net.mavenmc.modmenu.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.mavenmc.core.config.ConfigField;
import net.mavenmc.core.config.ConfigSpec;
import net.mavenmc.core.settings.SettingsSchema;
import net.mavenmc.modmenu.catalog.ModQuery;

/**
 * Settings of True ModMenu, stored in {@code config/true_modmenu.json}.
 *
 * @param titleScreenButton  show the "Mods" button on the title screen
 * @param pauseMenuButton    show the "Mods" icon button in the pause menu
 * @param listWidthPercent   width of the mod list in percent of the screen width
 * @param defaultScope       filter selected when the mods screen opens
 * @param defaultSort        sort order selected when the mods screen opens
 * @param showLibraries      whether libraries are listed when the mods screen opens
 * @param modMenuApiSupport  open config screens of other mods via the Mod Menu API (read at startup)
 */
public record ModMenuConfig(boolean titleScreenButton, boolean pauseMenuButton, int listWidthPercent,
                            ModQuery.Scope defaultScope, ModQuery.Sort defaultSort, boolean showLibraries,
                            boolean modMenuApiSupport) {
    public static final String MOD_ID = "true_modmenu";
    public static final ModMenuConfig DEFAULTS = new ModMenuConfig(true, true, 45,
            ModQuery.Scope.ALL, ModQuery.Sort.NAME_ASCENDING, false, true);

    public static final Codec<ModMenuConfig> CODEC = RecordCodecBuilder.<ModMenuConfig>create(instance -> instance.group(
            ConfigField.of(Codec.BOOL, "titleScreenButton", DEFAULTS.titleScreenButton()).forGetter(ModMenuConfig::titleScreenButton),
            ConfigField.of(Codec.BOOL, "pauseMenuButton", DEFAULTS.pauseMenuButton()).forGetter(ModMenuConfig::pauseMenuButton),
            ConfigField.of(Codec.intRange(30, 60), "listWidthPercent", DEFAULTS.listWidthPercent()).forGetter(ModMenuConfig::listWidthPercent),
            ConfigField.of(ConfigField.enumCodec(ModQuery.Scope.class), "defaultScope", DEFAULTS.defaultScope()).forGetter(ModMenuConfig::defaultScope),
            ConfigField.of(ConfigField.enumCodec(ModQuery.Sort.class), "defaultSort", DEFAULTS.defaultSort()).forGetter(ModMenuConfig::defaultSort),
            ConfigField.of(Codec.BOOL, "showLibraries", DEFAULTS.showLibraries()).forGetter(ModMenuConfig::showLibraries),
            ConfigField.of(Codec.BOOL, "modMenuApiSupport", DEFAULTS.modMenuApiSupport()).forGetter(ModMenuConfig::modMenuApiSupport)
    ).apply(instance, ModMenuConfig::new)).validate(ModMenuConfig::checkButtons);

    /** Without any Mods button the mods screen (and these settings) could not be reached in game. */
    private static DataResult<ModMenuConfig> checkButtons(ModMenuConfig config) {
        return config.titleScreenButton() || config.pauseMenuButton()
                ? DataResult.success(config)
                : DataResult.error(() -> "at least one Mods button (title screen or pause menu) must stay on");
    }

    public static final ConfigSpec<ModMenuConfig> SPEC = ConfigSpec.of(MOD_ID, CODEC, DEFAULTS);

    public static final SettingsSchema<ModMenuConfig> SETTINGS = SettingsSchema.builder(ModMenuConfig.class)
            .category("buttons")
            .toggle("titleScreenButton", ModMenuConfig::titleScreenButton, (c, v) -> new ModMenuConfig(v, c.pauseMenuButton, c.listWidthPercent, c.defaultScope, c.defaultSort, c.showLibraries, c.modMenuApiSupport))
            .toggle("pauseMenuButton", ModMenuConfig::pauseMenuButton, (c, v) -> new ModMenuConfig(c.titleScreenButton, v, c.listWidthPercent, c.defaultScope, c.defaultSort, c.showLibraries, c.modMenuApiSupport))
            .category("list")
            .intRange("listWidthPercent", 30, 60, ModMenuConfig::listWidthPercent, (c, v) -> new ModMenuConfig(c.titleScreenButton, c.pauseMenuButton, v, c.defaultScope, c.defaultSort, c.showLibraries, c.modMenuApiSupport))
            .choice("defaultScope", ModQuery.Scope.class, ModMenuConfig::defaultScope, (c, v) -> new ModMenuConfig(c.titleScreenButton, c.pauseMenuButton, c.listWidthPercent, v, c.defaultSort, c.showLibraries, c.modMenuApiSupport))
            .choice("defaultSort", ModQuery.Sort.class, ModMenuConfig::defaultSort, (c, v) -> new ModMenuConfig(c.titleScreenButton, c.pauseMenuButton, c.listWidthPercent, c.defaultScope, v, c.showLibraries, c.modMenuApiSupport))
            .toggle("showLibraries", ModMenuConfig::showLibraries, (c, v) -> new ModMenuConfig(c.titleScreenButton, c.pauseMenuButton, c.listWidthPercent, c.defaultScope, c.defaultSort, v, c.modMenuApiSupport))
            .category("compatibility")
            .toggle("modMenuApiSupport", ModMenuConfig::modMenuApiSupport, (c, v) -> new ModMenuConfig(c.titleScreenButton, c.pauseMenuButton, c.listWidthPercent, c.defaultScope, c.defaultSort, c.showLibraries, v))
            .restartRequired()
            .build();

    /** The query the mods screen starts with. */
    public ModQuery initialQuery() {
        return new ModQuery("", defaultScope, showLibraries, defaultSort);
    }
}
