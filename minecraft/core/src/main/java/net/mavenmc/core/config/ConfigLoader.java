package net.mavenmc.core.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Loads and writes JSON config files described by a {@link ConfigSpec}.
 *
 * <p>Rules: a missing file is created with defaults; missing fields get their defaults and the file is
 * rewritten; an invalid file (broken JSON, out-of-range values, newer schema) is never overwritten - the
 * defaults are used and a clear error is logged. Older schema versions are migrated step by step.
 */
public final class ConfigLoader {
    static final String SCHEMA_VERSION_KEY = "schemaVersion";
    private static final Logger LOGGER = LoggerFactory.getLogger("true_core/config");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private ConfigLoader() {
    }

    /** Path of {@code <game dir>/config/<fileName>.json}. */
    public static Path configFile(ConfigSpec<?> spec) {
        return FabricLoader.getInstance().getConfigDir().resolve(spec.fileName() + ".json");
    }

    /** Loads {@code <game dir>/config/<fileName>.json} and logs the outcome. */
    public static <T> T loadFromConfigDir(ConfigSpec<T> spec) {
        return loadAndLog(configFile(spec), spec).value();
    }

    /** Loads the given file and logs the outcome. */
    public static <T> ConfigResult<T> loadAndLog(Path file, ConfigSpec<T> spec) {
        ConfigResult<T> result = load(file, spec);
        switch (result.status()) {
            case INVALID -> LOGGER.error("Config {} is invalid, using defaults: {}", file, result.error());
            case CREATED -> LOGGER.info("Created config {} with default values.", file);
            case UPDATED -> LOGGER.info("Updated config {} (migrated or missing values added).", file);
            case LOADED -> LOGGER.debug("Loaded config {}.", file);
        }
        return result;
    }

    /**
     * Checks a value against the spec's codec (encode, then decode again), so the same validation rules
     * apply as when reading the file.
     *
     * @return the error message, or empty if the value is valid
     */
    public static <T> Optional<String> validate(ConfigSpec<T> spec, T value) {
        DataResult<JsonElement> encoded = spec.codec().encodeStart(JsonOps.INSTANCE, value);
        if (encoded.error().isPresent()) {
            return Optional.of(encoded.error().get().message());
        }
        DataResult<T> decoded = spec.codec().parse(JsonOps.INSTANCE, encoded.result().orElseThrow());
        return decoded.error().map(DataResult.Error::message);
    }

    /**
     * Writes the value to the file (atomically where supported).
     *
     * @return {@code true} if the file was written
     */
    public static <T> boolean save(Path file, ConfigSpec<T> spec, T value) {
        return writeFile(file, spec, value);
    }

    /** Loads the given file. Never throws for invalid content; see {@link ConfigResult.Status}. */
    public static <T> ConfigResult<T> load(Path file, ConfigSpec<T> spec) {
        if (!Files.exists(file)) {
            return write(file, spec, spec.defaults(), ConfigResult.Status.CREATED);
        }

        JsonObject json;
        try {
            JsonElement parsed = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
            if (!parsed.isJsonObject()) {
                return invalid(spec, "top level must be a JSON object");
            }
            json = parsed.getAsJsonObject();
        } catch (IOException | JsonParseException e) {
            return invalid(spec, "cannot read JSON: " + e.getMessage());
        }

        int fileVersion;
        try {
            fileVersion = json.has(SCHEMA_VERSION_KEY) ? json.get(SCHEMA_VERSION_KEY).getAsInt() : 1;
        } catch (RuntimeException e) {
            return invalid(spec, "'" + SCHEMA_VERSION_KEY + "' must be a number");
        }
        if (fileVersion > spec.schemaVersion()) {
            return invalid(spec, "file has schema version " + fileVersion
                    + " but this mod version only supports " + spec.schemaVersion());
        }

        for (int version = fileVersion; version < spec.schemaVersion(); version++) {
            int from = version;
            ConfigMigration migration = spec.migrations().stream()
                    .filter(m -> m.fromVersion() == from)
                    .findFirst()
                    .orElse(null);
            if (migration == null) {
                return invalid(spec, "no migration from schema version " + from);
            }
            json = migration.step().apply(json);
        }

        JsonObject values = json.deepCopy();
        values.remove(SCHEMA_VERSION_KEY);
        DataResult<T> decoded = spec.codec().parse(JsonOps.INSTANCE, values);
        if (decoded.error().isPresent()) {
            return invalid(spec, decoded.error().get().message());
        }
        T value = decoded.result().orElseThrow();

        JsonObject normalized = encode(spec, value);
        if (fileVersion != spec.schemaVersion() || !normalized.equals(json)) {
            return write(file, spec, value, ConfigResult.Status.UPDATED);
        }
        return new ConfigResult<>(value, ConfigResult.Status.LOADED, null);
    }

    private static <T> JsonObject encode(ConfigSpec<T> spec, T value) {
        JsonElement element = spec.codec().encodeStart(JsonOps.INSTANCE, value).result()
                .orElseThrow(() -> new IllegalStateException("Cannot encode config " + spec.fileName()));
        JsonObject out = new JsonObject();
        out.addProperty(SCHEMA_VERSION_KEY, spec.schemaVersion());
        element.getAsJsonObject().entrySet().forEach(entry -> out.add(entry.getKey(), entry.getValue()));
        return out;
    }

    private static <T> ConfigResult<T> write(Path file, ConfigSpec<T> spec, T value, ConfigResult.Status status) {
        writeFile(file, spec, value);
        return new ConfigResult<>(value, status, null);
    }

    private static <T> boolean writeFile(Path file, ConfigSpec<T> spec, T value) {
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(temp, GSON.toJson(encode(spec, value)) + System.lineSeparator(), StandardCharsets.UTF_8);
            try {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            LOGGER.error("Cannot write config {}", file, e);
            return false;
        }
        return true;
    }

    private static <T> ConfigResult<T> invalid(ConfigSpec<T> spec, String reason) {
        return new ConfigResult<>(spec.defaults(), ConfigResult.Status.INVALID, reason);
    }
}
