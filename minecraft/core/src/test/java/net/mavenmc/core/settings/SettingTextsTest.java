package net.mavenmc.core.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SettingTextsTest {
    private enum Sort { NAME_ASCENDING }

    @Test
    void humanizesCamelCaseAndConstantNames() {
        assertEquals("Welcome message enabled", SettingTexts.humanize("welcomeMessageEnabled"));
        assertEquals("Name ascending", SettingTexts.humanize("NAME_ASCENDING"));
        assertEquals("True mods", SettingTexts.humanize("true_mods"));
        assertEquals("General", SettingTexts.humanize("general"));
    }

    @Test
    void buildsTranslationKeys() {
        assertEquals("m.config.radius", SettingTexts.labelKey("m", "radius"));
        assertEquals("m.config.radius.tooltip", SettingTexts.tooltipKey("m", "radius"));
        assertEquals("m.config.mode.name_ascending",
                SettingTexts.valueKey("m", "mode", Sort.NAME_ASCENDING));
        assertEquals("m.config.category.list", SettingTexts.categoryKey("m", "list"));
    }
}
