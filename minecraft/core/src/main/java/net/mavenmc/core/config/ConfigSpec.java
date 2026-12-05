package net.mavenmc.core.config;

import com.mojang.serialization.Codec;
import java.util.List;
import java.util.Objects;

/**
 * Describes one config file: its name, schema version, codec (including validation and defaults per field)
 * and the migrations from older schema versions.
 *
 * @param fileName      file name without extension, usually the mod id (stored as {@code <fileName>.json})
 * @param schemaVersion current schema version (starts at 1, increase when the format changes incompatibly)
 * @param codec         codec of the config values; build every field with {@link ConfigField#of}
 * @param defaults      default values, used when the file is missing or invalid
 * @param migrations    one step per older version, e.g. {@code fromVersion = 1} upgrades 1 to 2
 */
public record ConfigSpec<T>(String fileName, int schemaVersion, Codec<T> codec, T defaults, List<ConfigMigration> migrations) {
    public ConfigSpec {
        Objects.requireNonNull(fileName, "fileName");
        Objects.requireNonNull(codec, "codec");
        Objects.requireNonNull(defaults, "defaults");
        if (schemaVersion < 1) {
            throw new IllegalArgumentException("schemaVersion must be >= 1");
        }
        migrations = List.copyOf(migrations);
    }

    /** Spec without migrations (schema version 1). */
    public static <T> ConfigSpec<T> of(String fileName, Codec<T> codec, T defaults) {
        return new ConfigSpec<>(fileName, 1, codec, defaults, List.of());
    }
}
