package net.mavenmc.enchanting.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.mavenmc.core.config.ConfigLoader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class EnchantingConfigTest {
    @TempDir
    Path dir;

    @Test
    void defaultsMatchTheOwnerDecisions() {
        assertEquals(DescriptionMode.ALWAYS, EnchantingConfig.DEFAULTS.bookDescriptions());
        assertEquals(DescriptionMode.SHIFT, EnchantingConfig.DEFAULTS.gearDescriptions());
        assertTrue(EnchantingConfig.DEFAULTS.shiftHint());
        assertTrue(EnchantingConfig.DEFAULTS.nameIcons() && EnchantingConfig.DEFAULTS.nameColors(), "icons and colours on by default");
    }

    @Test
    void modesDecideVisibility() {
        assertTrue(DescriptionMode.ALWAYS.shows(false));
        assertFalse(DescriptionMode.SHIFT.shows(false));
        assertTrue(DescriptionMode.SHIFT.shows(true));
        assertFalse(DescriptionMode.NEVER.shows(true));
        assertTrue(DescriptionMode.SHIFT.waitsForShift(false));
        assertFalse(DescriptionMode.ALWAYS.waitsForShift(false));
    }

    @Test
    void savedValuesLoadAgainAndMissingKeysGetDefaults() throws IOException {
        Path file = dir.resolve("true_enchanting.json");
        EnchantingConfig changed = EnchantingConfig.DEFAULTS.withGearDescriptions(DescriptionMode.ALWAYS).withShiftHint(false);
        assertTrue(ConfigLoader.save(file, EnchantingConfig.SPEC, changed));
        assertEquals(changed, ConfigLoader.loadAndLog(file, EnchantingConfig.SPEC).value());

        Files.writeString(file, "{\"bookDescriptions\": \"never\"}", StandardCharsets.UTF_8);
        EnchantingConfig loaded = ConfigLoader.loadAndLog(file, EnchantingConfig.SPEC).value();
        assertEquals(DescriptionMode.NEVER, loaded.bookDescriptions());
        assertEquals(DescriptionMode.SHIFT, loaded.gearDescriptions());

        // The removed "showMaxLevel" setting (E1 before the owner review) is dropped from old files.
        Files.writeString(file, "{\"showMaxLevel\": true, \"shiftHint\": false}", StandardCharsets.UTF_8);
        assertFalse(ConfigLoader.loadAndLog(file, EnchantingConfig.SPEC).value().shiftHint());
        assertFalse(Files.readString(file, StandardCharsets.UTF_8).contains("showMaxLevel"));
    }
}
