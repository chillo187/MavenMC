package net.mavenmc.core.settings;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import net.mavenmc.core.config.ConfigLoader;
import net.mavenmc.core.config.ConfigResult;
import net.mavenmc.core.config.ConfigSpec;

/**
 * A config file that can be edited in game: current values, the settings schema for the True settings
 * screen, saving, change listeners and the "restart required" state.
 *
 * <p>Typical use in a mod initializer:
 * <pre>{@code
 * public static final ManagedConfig<MyConfig> CONFIG = ManagedConfig.register(MOD_ID, MyConfig.SPEC, MyConfig.SETTINGS);
 * ...
 * CONFIG.get().radius();
 * }</pre>
 *
 * <p>The current value is read from any thread (server and client); saving happens on the client thread.
 *
 * @param <T> type of the config object (an immutable record)
 */
public final class ManagedConfig<T> {
    private final String modId;
    private final ConfigSpec<T> spec;
    private final SettingsSchema<T> schema;
    private final Path file;
    private final T startupValue;
    private final List<Consumer<T>> listeners = new CopyOnWriteArrayList<>();
    private volatile T current;

    ManagedConfig(String modId, ConfigSpec<T> spec, SettingsSchema<T> schema, Path file, T value) {
        this.modId = Objects.requireNonNull(modId, "modId");
        this.spec = Objects.requireNonNull(spec, "spec");
        this.schema = Objects.requireNonNull(schema, "schema");
        this.file = Objects.requireNonNull(file, "file");
        this.startupValue = Objects.requireNonNull(value, "value");
        this.current = value;
    }

    /**
     * Loads {@code config/<fileName>.json} and registers the config for the True settings screen of
     * {@code modId}. Call once, from the mod initializer.
     */
    public static <T> ManagedConfig<T> register(String modId, ConfigSpec<T> spec, SettingsSchema<T> schema) {
        ManagedConfig<T> config = load(modId, spec, schema, ConfigLoader.configFile(spec));
        TrueConfigs.register(config);
        return config;
    }

    /** Loads the given file without registering it (used by tests and tools). */
    public static <T> ManagedConfig<T> load(String modId, ConfigSpec<T> spec, SettingsSchema<T> schema, Path file) {
        ConfigResult<T> result = ConfigLoader.loadAndLog(file, spec);
        return new ManagedConfig<>(modId, spec, schema, file, result.value());
    }

    public String modId() {
        return modId;
    }

    public ConfigSpec<T> spec() {
        return spec;
    }

    public SettingsSchema<T> schema() {
        return schema;
    }

    /** The values currently in use. */
    public T get() {
        return current;
    }

    /** The default values. */
    public T defaults() {
        return spec.defaults();
    }

    /** Checks a candidate value with the config codec. Returns the error message, or empty if valid. */
    public Optional<String> validate(T candidate) {
        return ConfigLoader.validate(spec, candidate);
    }

    /**
     * Validates, writes and applies a new value, then notifies the listeners.
     *
     * @return empty on success, otherwise the reason why nothing was changed
     */
    public Optional<String> save(T newValue) {
        Optional<String> error = validate(newValue);
        if (error.isPresent()) {
            return error;
        }
        if (!ConfigLoader.save(file, spec, newValue)) {
            return Optional.of("cannot write " + file.getFileName());
        }
        current = newValue;
        for (Consumer<T> listener : listeners) {
            listener.accept(newValue);
        }
        return Optional.empty();
    }

    /**
     * Reads the file again (e.g. after a server admin edited it) and applies it; listeners are notified.
     * An invalid file keeps the current values. Added in True Core 0.3.0.
     *
     * @return empty on success, otherwise the reason why the current values were kept
     */
    public Optional<String> reload() {
        ConfigResult<T> result = ConfigLoader.loadAndLog(file, spec);
        if (result.status() == ConfigResult.Status.INVALID) {
            return Optional.of(result.error() == null ? "invalid " + file.getFileName() : result.error());
        }
        current = result.value();
        for (Consumer<T> listener : listeners) {
            listener.accept(current);
        }
        return Optional.empty();
    }

    /** Called with the new value after every successful {@link #save} or {@link #reload}. */
    public void addListener(Consumer<T> listener) {
        listeners.add(Objects.requireNonNull(listener, "listener"));
    }

    /** Whether {@code setting} was changed since the game started and the change needs a restart. */
    public boolean restartPending(Setting<T> setting) {
        return restartPending(setting, current);
    }

    /** Like {@link #restartPending(Setting)}, but for a candidate value that is not saved yet. */
    public boolean restartPending(Setting<T> setting, T candidate) {
        return setting.requiresRestart() && setting.differs(startupValue, candidate);
    }

    /** Whether any setting that needs a restart was changed since the game started. */
    public boolean restartRequired() {
        return restartRequired(current);
    }

    /** Like {@link #restartRequired()}, but for a candidate value that is not saved yet. */
    public boolean restartRequired(T candidate) {
        return schema.settings().stream().anyMatch(s -> restartPending(s, candidate));
    }
}
