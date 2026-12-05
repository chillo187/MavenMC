package net.mavenmc.core.settings;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registry of all configs that offer the True settings screen, by mod id. Filled by
 * {@link ManagedConfig#register}; read by True ModMenu to show the "Settings" button.
 */
public final class TrueConfigs {
    private static final Map<String, ManagedConfig<?>> CONFIGS = new ConcurrentHashMap<>();

    private TrueConfigs() {
    }

    static void register(ManagedConfig<?> config) {
        ManagedConfig<?> previous = CONFIGS.putIfAbsent(config.modId(), config);
        if (previous != null) {
            throw new IllegalStateException("A config is already registered for mod " + config.modId());
        }
    }

    /** The config of a mod, if it registered one. */
    public static Optional<ManagedConfig<?>> find(String modId) {
        return Optional.ofNullable(CONFIGS.get(modId));
    }

    /** All registered configs. */
    public static List<ManagedConfig<?>> all() {
        return List.copyOf(CONFIGS.values());
    }

    /** Whether any registered config has a change that only takes effect after a restart. */
    public static boolean anyRestartRequired() {
        return CONFIGS.values().stream().anyMatch(ManagedConfig::restartRequired);
    }
}
