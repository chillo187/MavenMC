package net.mavenmc.timber.config;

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

class TimberConfigTest {
    @TempDir
    Path dir;

    @Test
    void defaultsAreValidAndReplantIsOff() {
        assertTrue(ConfigLoader.validate(TimberConfig.SPEC, TimberConfig.DEFAULTS).isEmpty());
        assertFalse(TimberConfig.DEFAULTS.replant());
        assertTrue(TimberConfig.DEFAULTS.enabled());
        assertEquals(TimberConfig.FellingMode.INSTANT, TimberConfig.DEFAULTS.fellingMode());
    }

    @Test
    void schemaOneFilesGetReplantSwitchedOff() throws IOException {
        Path file = dir.resolve("true_timber.json");
        Files.writeString(file, "{\"schemaVersion\": 1, \"fellingMode\": \"fall\", \"replant\": true}", StandardCharsets.UTF_8);

        ConfigResult<TimberConfig> result = ConfigLoader.load(file, TimberConfig.SPEC);

        assertEquals(ConfigResult.Status.UPDATED, result.status());
        assertFalse(result.value().replant());
        assertEquals(TimberConfig.FellingMode.FALL, result.value().fellingMode(), "other settings are kept");
        assertTrue(Files.readString(file).contains("\"schemaVersion\": 2"));
    }
}
