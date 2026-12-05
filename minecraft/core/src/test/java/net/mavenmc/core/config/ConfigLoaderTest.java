package net.mavenmc.core.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigLoaderTest {
    record Sample(int radius, String name) {
        static final Sample DEFAULTS = new Sample(8, "default");
        static final Codec<Sample> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ConfigField.of(Codec.intRange(1, 16), "radius", DEFAULTS.radius()).forGetter(Sample::radius),
                ConfigField.of(Codec.STRING, "name", DEFAULTS.name()).forGetter(Sample::name)
        ).apply(instance, Sample::new));
    }

    private static final ConfigSpec<Sample> SPEC_V1 = ConfigSpec.of("sample", Sample.CODEC, Sample.DEFAULTS);

    @TempDir
    Path dir;

    private Path file() {
        return dir.resolve("sample.json");
    }

    private String readFile() {
        try {
            return Files.readString(file(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private void writeFile(String content) throws IOException {
        Files.writeString(file(), content, StandardCharsets.UTF_8);
    }

    @Test
    void missingFileIsCreatedWithDefaults() {
        ConfigResult<Sample> result = ConfigLoader.load(file(), SPEC_V1);

        assertEquals(ConfigResult.Status.CREATED, result.status());
        assertEquals(Sample.DEFAULTS, result.value());
        assertTrue(Files.exists(file()));
        assertTrue(readFile().contains("\"radius\": 8"), "default values must be written to the file");
        assertEquals(ConfigResult.Status.LOADED, ConfigLoader.load(file(), SPEC_V1).status());
    }

    @Test
    void validFileIsLoaded() throws IOException {
        writeFile("{\"schemaVersion\": 1, \"radius\": 12, \"name\": \"custom\"}");

        ConfigResult<Sample> result = ConfigLoader.load(file(), SPEC_V1);

        assertEquals(new Sample(12, "custom"), result.value());
        assertEquals(ConfigResult.Status.LOADED, result.status());
    }

    @Test
    void missingFieldsGetDefaultsAndFileIsUpdated() throws IOException {
        writeFile("{\"schemaVersion\": 1, \"radius\": 3}");

        ConfigResult<Sample> result = ConfigLoader.load(file(), SPEC_V1);

        assertEquals(new Sample(3, "default"), result.value());
        assertEquals(ConfigResult.Status.UPDATED, result.status());
        assertTrue(Files.readString(file()).contains("\"name\": \"default\""));
    }

    @Test
    void outOfRangeValueIsRejectedAndFileIsKept() throws IOException {
        String original = "{\"schemaVersion\": 1, \"radius\": 99}";
        writeFile(original);

        ConfigResult<Sample> result = ConfigLoader.load(file(), SPEC_V1);

        assertEquals(ConfigResult.Status.INVALID, result.status());
        assertEquals(Sample.DEFAULTS, result.value());
        assertNotNull(result.error());
        assertEquals(original, Files.readString(file()));
    }

    @Test
    void brokenJsonIsRejected() throws IOException {
        writeFile("{ this is not json");

        ConfigResult<Sample> result = ConfigLoader.load(file(), SPEC_V1);

        assertEquals(ConfigResult.Status.INVALID, result.status());
        assertEquals(Sample.DEFAULTS, result.value());
    }

    @Test
    void newerSchemaVersionIsRejected() throws IOException {
        writeFile("{\"schemaVersion\": 5, \"radius\": 2}");

        assertEquals(ConfigResult.Status.INVALID, ConfigLoader.load(file(), SPEC_V1).status());
    }

    @Test
    void olderSchemaIsMigrated() throws IOException {
        // Version 1 called the field "range"; version 2 renamed it to "radius".
        ConfigMigration renameRange = new ConfigMigration(1, (JsonObject json) -> {
            if (json.has("range")) {
                json.add("radius", json.remove("range"));
            }
            return json;
        });
        ConfigSpec<Sample> specV2 = new ConfigSpec<>("sample", 2, Sample.CODEC, Sample.DEFAULTS, List.of(renameRange));
        writeFile("{\"schemaVersion\": 1, \"range\": 5, \"name\": \"old\"}");

        ConfigResult<Sample> result = ConfigLoader.load(file(), specV2);

        assertEquals(new Sample(5, "old"), result.value());
        assertEquals(ConfigResult.Status.UPDATED, result.status());
        assertTrue(Files.readString(file()).contains("\"schemaVersion\": 2"));
    }

    @Test
    void missingMigrationIsRejected() throws IOException {
        ConfigSpec<Sample> specV3 = new ConfigSpec<>("sample", 3, Sample.CODEC, Sample.DEFAULTS, List.of());
        writeFile("{\"schemaVersion\": 1, \"radius\": 5}");

        assertEquals(ConfigResult.Status.INVALID, ConfigLoader.load(file(), specV3).status());
    }
}
