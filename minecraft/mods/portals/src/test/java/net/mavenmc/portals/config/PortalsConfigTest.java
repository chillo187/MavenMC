package net.mavenmc.portals.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.mavenmc.core.config.ConfigLoader;
import net.mavenmc.core.config.ConfigResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PortalsConfigTest {
    @TempDir
    Path dir;

    @Test
    void defaultsKeepVanillaExceptTheFix() {
        assertTrue(ConfigLoader.validate(PortalsConfig.SPEC, PortalsConfig.DEFAULTS).isEmpty());
        assertTrue(PortalsConfig.DEFAULTS.smartReturn(), "Smart Return is a fix and on by default");
        assertTrue(PortalsConfig.DEFAULTS.piglinSpawning(), "piglins spawn like in vanilla by default");
    }

    @Test
    void missingFileGivesDefaults() {
        ConfigResult<PortalsConfig> result = ConfigLoader.load(dir.resolve("true_portals.json"), PortalsConfig.SPEC);
        assertEquals(PortalsConfig.DEFAULTS, result.value());
    }

    @Test
    void savedValuesAreReadBack() throws IOException {
        Path file = dir.resolve("true_portals.json");
        Files.writeString(file, "{\"schemaVersion\":1,\"smartReturn\":false,\"piglinSpawning\":false}", StandardCharsets.UTF_8);
        PortalsConfig loaded = ConfigLoader.load(file, PortalsConfig.SPEC).value();
        assertFalse(loaded.smartReturn());
        assertFalse(loaded.piglinSpawning());
    }
}
